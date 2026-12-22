package com.slick.social_spark.service;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.slick.social_spark.api.ApiResourceNotFoundException;
import com.slick.social_spark.api.social.SocialConnectionDtos.*;
import com.slick.social_spark.exception.MetaConnectionException;
import com.slick.social_spark.model.*;
import com.slick.social_spark.repository.*;
import com.slick.social_spark.security.TokenCipher;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class MetaSocialConnectionService {
    private static final Logger log = LoggerFactory.getLogger(MetaSocialConnectionService.class);
    private static final TypeReference<List<Candidate>> CANDIDATE_LIST = new TypeReference<>() {};
    private final BrandRepository brands;
    private final SocialAccountRepository accounts;
    private final SocialAuthorizationRepository authorizations;
    private final SocialOAuthFlowRepository flows;
    private final RestClient http;
    private final ObjectMapper json;
    private final TokenCipher cipher;
    private final SecureRandom random = new SecureRandom();
    private final String appId, appSecret, apiVersion, facebookRedirectUri, instagramRedirectUri;
    private final String facebookScopes, instagramScopes, frontendUrl;
    private final Duration flowTtl;

    public MetaSocialConnectionService(BrandRepository brands, SocialAccountRepository accounts,
            SocialAuthorizationRepository authorizations, SocialOAuthFlowRepository flows, RestClient.Builder http,
            ObjectMapper json, TokenCipher cipher,
            @Value("${socialspark.meta.app-id}") String appId,
            @Value("${socialspark.meta.app-secret}") String appSecret,
            @Value("${socialspark.meta.graph-api-version}") String apiVersion,
            @Value("${socialspark.meta.facebook-redirect-uri}") String facebookRedirectUri,
            @Value("${socialspark.meta.instagram-redirect-uri}") String instagramRedirectUri,
            @Value("${socialspark.meta.facebook-scopes}") String facebookScopes,
            @Value("${socialspark.meta.instagram-scopes}") String instagramScopes,
            @Value("${socialspark.meta.flow-ttl}") Duration flowTtl,
            @Value("${socialspark.frontend-url}") String frontendUrl) {
        this.brands=brands; this.accounts=accounts; this.authorizations=authorizations; this.flows=flows;
        this.http=http.build(); this.json=json; this.cipher=cipher; this.appId=appId; this.appSecret=appSecret;
        this.apiVersion=apiVersion; this.facebookRedirectUri=facebookRedirectUri; this.instagramRedirectUri=instagramRedirectUri;
        this.facebookScopes=facebookScopes; this.instagramScopes=instagramScopes; this.flowTtl=flowTtl; this.frontendUrl=frontendUrl;
    }

    @Transactional
    public AuthorizationResponse start(UUID brandId, MetaLoginType provider) {
        requireConfigured();
        flows.deleteByExpiresAtBefore(Instant.now());
        Brand brand=brands.findById(brandId).orElseThrow(() -> new ApiResourceNotFoundException("Brand"));
        byte[] bytes=new byte[32]; random.nextBytes(bytes);
        String state=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        SocialOAuthFlow flow=new SocialOAuthFlow();
        flow.setBrand(brand); flow.setProvider(provider); flow.setStateHash(sha256(state)); flow.setExpiresAt(Instant.now().plus(flowTtl));
        flows.save(flow);
        String scopes=provider == MetaLoginType.FACEBOOK ? facebookScopes : instagramScopes;
        String endpoint=provider == MetaLoginType.FACEBOOK
                ? "https://www.facebook.com/"+apiVersion+"/dialog/oauth" : "https://www.instagram.com/oauth/authorize";
        String redirect=provider == MetaLoginType.FACEBOOK ? facebookRedirectUri : instagramRedirectUri;
        String url=UriComponentsBuilder.fromUriString(endpoint).queryParam("client_id", appId).queryParam("redirect_uri", redirect)
                .queryParam("response_type", "code").queryParam("scope", scopes).queryParam("state", state).build().encode().toUriString();
        return new AuthorizationResponse(url);
    }

    @Transactional
    public CallbackResult callback(String code, String state, String providerError) {
        if (state == null || state.length() > 256) return new CallbackResult(redirect("error", "connection_failed"), null);
        SocialOAuthFlow flow=flows.findByStateHashForUpdate(sha256(state)).orElse(null);
        if (flow == null) return new CallbackResult(redirect("error", "connection_failed"), null);
        flow.setStateHash(null); flows.saveAndFlush(flow); // one-time state; prevents callback replay
        if (flow.getExpiresAt().isBefore(Instant.now())) { flow.setCompletedAt(Instant.now()); return new CallbackResult(redirect("error", "connection_expired"), null); }
        if (providerError != null || code == null || code.isBlank()) {
            flow.setCompletedAt(Instant.now()); return new CallbackResult(redirect("error", "authorization_denied"), null);
        }
        try {
            ProviderToken token=flow.getProvider() == MetaLoginType.FACEBOOK ? facebookToken(code) : instagramToken(code);
            List<Candidate> candidates=flow.getProvider() == MetaLoginType.FACEBOOK
                    ? facebookCandidates(token.value()) : List.of(instagramCandidate(token.value()));
            flow.setAccessTokenCiphertext(cipher.encrypt(token.value())); flow.setTokenExpiresAt(token.expiresAt());
            flow.setExternalPrincipalId(token.principalId());
            flow.setGrantedScopes(token.scopes());
            flow.setCandidatesJson(json.writeValueAsString(candidates)); flows.save(flow);
            byte[] capabilityBytes=new byte[32]; random.nextBytes(capabilityBytes);
            String capability=Base64.getUrlEncoder().withoutPadding().encodeToString(capabilityBytes);
            flow.setContinuationHash(sha256(capability)); flows.save(flow);
            return new CallbackResult(redirect("flow", flow.getId().toString()), capability);
        } catch (Exception ex) {
            flow.setCompletedAt(Instant.now()); flows.save(flow);
            log.warn("Meta account authorization failed, flowId={}, provider={}, causeType={}", flow.getId(), flow.getProvider(), ex.getClass().getSimpleName());
            return new CallbackResult(redirect("error", "connection_failed"), null);
        }
    }

    @Transactional(readOnly = true)
    public CandidateResponse candidates(UUID flowId, String capability) {
        SocialOAuthFlow flow=activeFlow(flowId, capability);
        if (flow.getCandidatesJson() == null) throw failure("CONNECTION_NOT_READY", "The account connection is not ready. Please reconnect.", HttpStatus.CONFLICT);
        return new CandidateResponse(flowId, flow.getProvider().name(), flow.getExpiresAt(), readCandidates(flow.getCandidatesJson()));
    }

    @Transactional
    public List<ConnectedAccountResponse> complete(UUID flowId, List<String> selectedIds, String capability) {
        SocialOAuthFlow flow=activeFlow(flows.findByIdForUpdate(flowId).orElseThrow(() -> new ApiResourceNotFoundException("Social connection flow")), capability);
        if (flow.getCandidatesJson() == null || flow.getAccessTokenCiphertext() == null)
            throw failure("CONNECTION_NOT_READY", "The account connection is not ready. Please reconnect.", HttpStatus.CONFLICT);
        List<Candidate> choices=readCandidates(flow.getCandidatesJson());
        Map<String, Candidate> byId=new LinkedHashMap<>(); choices.forEach(c -> byId.put(c.accountId(), c));
        LinkedHashSet<String> selected=new LinkedHashSet<>(selectedIds);
        if (selected.size() != selectedIds.size() || selected.isEmpty() || !byId.keySet().containsAll(selected))
            throw failure("INVALID_ACCOUNT_SELECTION", "Select one or more accounts from the list returned for this connection.", HttpStatus.BAD_REQUEST);
        Set<String> selectedByUser=Set.copyOf(selected);
        String token=cipher.decrypt(flow.getAccessTokenCiphertext());
        Brand brand=flow.getBrand();
        List<SocialAccount> connectedAccounts=new ArrayList<>();
        SocialAuthorization grant=new SocialAuthorization(); grant.setBrand(brand); grant.setProvider(flow.getProvider());
        grant.setExternalPrincipalId(flow.getExternalPrincipalId()); grant.setAccessTokenCiphertext(flow.getAccessTokenCiphertext());
        grant.setGrantedScopes(flow.getGrantedScopes()); grant.setTokenExpiresAt(flow.getTokenExpiresAt());
        grant=authorizations.save(grant);
        if (flow.getProvider() == MetaLoginType.FACEBOOK) {
            Map<String, PageData> pages=facebookPages(token);
            Set<String> selectedPageIds=new LinkedHashSet<>();
            Set<String> selectedInstagramIds=new HashSet<>();
            for (String chosenId : selectedByUser) {
                Candidate c=byId.get(chosenId);
                if (c.platform() == SocialPlatform.FACEBOOK) selectedPageIds.add(c.accountId());
                else {
                    selectedInstagramIds.add(c.accountId());
                    if (c.parentAccountId() != null) selectedPageIds.add(c.parentAccountId());
                }
            }
            for (String pageId : selectedPageIds) {
                PageData page=pages.get(pageId);
                if (page == null) throw failure("ACCOUNT_ACCESS_CHANGED", "Meta account access changed. Reconnect and try again.", HttpStatus.CONFLICT);
                SocialAccount pageAccount=saveAccount(brand, grant, SocialPlatform.FACEBOOK, page.id(), page.name(), page.name(),
                        page.profileUrl(), "PAGE", cipher.encrypt(page.accessToken()), null);
                connectedAccounts.add(pageAccount);
                boolean pageSelected=selectedByUser.contains(pageId);
                if (page.instagram() != null && (pageSelected || selectedInstagramIds.contains(page.instagram().id())))
                    connectedAccounts.add(saveInstagram(brand, grant, page, pageAccount, page.instagram().id()));
            }
        } else {
            Candidate c=byId.get(selected.iterator().next());
            connectedAccounts.add(saveAccount(brand, grant, SocialPlatform.INSTAGRAM, c.accountId(), c.username(), c.displayName(), c.profileUrl(),
                    c.accountType(), null, null));
        }
        flow.setCompletedAt(Instant.now()); flow.setAccessTokenCiphertext(null); flow.setCandidatesJson(null); flow.setContinuationHash(null); flows.save(flow);
        for (SocialAuthorization oldGrant : authorizations.findAllByBrandId(brand.getId())) {
            if (!accounts.existsByAuthorizationId(oldGrant.getId())) authorizations.delete(oldGrant);
        }
        return connectedAccounts.stream().map(ConnectedAccountResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ConnectedAccountResponse> list(UUID brandId) {
        if (!brands.existsById(brandId)) throw new ApiResourceNotFoundException("Brand");
        return accounts.findAllByBrandIdOrderByPlatformAscDisplayNameAsc(brandId).stream().map(ConnectedAccountResponse::from).toList();
    }

    private SocialOAuthFlow activeFlow(UUID flowId, String capability) {
        SocialOAuthFlow f=flows.findById(flowId).orElseThrow(() -> new ApiResourceNotFoundException("Social connection flow"));
        return activeFlow(f, capability);
    }
    private SocialOAuthFlow activeFlow(SocialOAuthFlow f, String capability) {
        if (capability == null || capability.length() > 128)
            throw failure("CONNECTION_FLOW_UNAUTHORIZED", "This account connection is no longer available. Start again.", HttpStatus.UNAUTHORIZED);
        if (f.getCompletedAt() != null || f.getExpiresAt().isBefore(Instant.now()))
            throw failure("CONNECTION_FLOW_EXPIRED", "This connection request expired. Start again.", HttpStatus.GONE);
        if (f.getContinuationHash() == null || !MessageDigest.isEqual(f.getContinuationHash().getBytes(StandardCharsets.US_ASCII), sha256(capability).getBytes(StandardCharsets.US_ASCII)))
            throw failure("CONNECTION_FLOW_UNAUTHORIZED", "This account connection is no longer available. Start again.", HttpStatus.UNAUTHORIZED);
        return f;
    }

    private SocialAccount saveAccount(Brand brand, SocialAuthorization grant, SocialPlatform platform, String externalId,
            String username, String name, String profile, String type, String pageToken, SocialAccount parent) {
        SocialAccount a=accounts.findByBrandIdAndPlatformAndExternalAccountId(brand.getId(), platform, externalId).orElseGet(SocialAccount::new);
        a.setBrand(brand); a.setAuthorization(grant); a.setPlatform(platform); a.setExternalAccountId(externalId);
        a.setUsername(username); a.setDisplayName(name); a.setProfileUrl(profile); a.setAccountType(type);
        a.setStatus(SocialAccountStatus.CONNECTED); a.setGrantedScopes(grant.getGrantedScopes());
        a.setAccessTokenCiphertext(pageToken); a.setRefreshTokenCiphertext(null); a.setTokenExpiresAt(grant.getTokenExpiresAt()); a.setParentAccount(parent);
        return accounts.save(a);
    }

    private SocialAccount saveInstagram(Brand brand, SocialAuthorization grant, PageData page, SocialAccount parent, String expectedId) {
        InstagramData ig=page.instagram();
        if (ig == null || !ig.id().equals(expectedId)) throw failure("ACCOUNT_ACCESS_CHANGED", "The linked Instagram account changed. Reconnect and try again.", HttpStatus.CONFLICT);
        return saveAccount(brand, grant, SocialPlatform.INSTAGRAM, ig.id(), ig.username(), ig.name(), instagramProfileUrl(ig.username()), ig.accountType(), null, parent);
    }

    private ProviderToken facebookToken(String code) {
        JsonNode shortToken=graph("/oauth/access_token", Map.of("client_id", appId, "client_secret", appSecret,
                "redirect_uri", facebookRedirectUri, "code", code), false);
        shortToken=tokenObject(shortToken);
        String shortValue=required(shortToken, "access_token");
        JsonNode longToken=graph("/oauth/access_token", Map.of("grant_type", "fb_exchange_token", "client_id", appId,
                "client_secret", appSecret, "fb_exchange_token", shortValue), false);
        String value=required(longToken, "access_token");
        JsonNode me=graph("/me", Map.of("fields", "id", "access_token", value), true);
        return new ProviderToken(value, optional(me, "id"), expiry(longToken), facebookGrantedScopes(value));
    }

    private ProviderToken instagramToken(String code) {
        MultiValueMap<String, String> form=new LinkedMultiValueMap<>();
        form.add("client_id", appId); form.add("client_secret", appSecret); form.add("grant_type", "authorization_code");
        form.add("redirect_uri", instagramRedirectUri); form.add("code", code);
        JsonNode shortToken=call(() -> http.post().uri("https://api.instagram.com/oauth/access_token")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form).retrieve().body(JsonNode.class));
        shortToken=tokenObject(shortToken);
        String shortValue=required(shortToken, "access_token");
        URI exchange=UriComponentsBuilder.fromUriString("https://graph.instagram.com/access_token")
                .queryParam("grant_type", "ig_exchange_token").queryParam("client_secret", appSecret)
                .queryParam("access_token", shortValue).build().encode().toUri();
        JsonNode longToken=call(() -> http.get().uri(exchange).retrieve().body(JsonNode.class));
        String value=required(longToken, "access_token");
        JsonNode me=instagram("/me", Map.of("fields", "user_id,username,name,account_type,profile_picture_url", "access_token", value));
        String id=optional(me, "user_id"); if (id == null) id=optional(me, "id");
        return new ProviderToken(value, id, expiry(longToken), returnedScopes(shortToken));
    }

    private List<Candidate> facebookCandidates(String token) {
        List<Candidate> found=new ArrayList<>();
        for (PageData page : facebookPages(token).values()) {
            InstagramData ig=page.instagram();
            found.add(new Candidate(page.id(), SocialPlatform.FACEBOOK, null, page.name(), page.profileUrl(), "PAGE",
                    null, ig == null ? null : ig.name()));
            if (ig != null) found.add(new Candidate(ig.id(), SocialPlatform.INSTAGRAM, ig.username(), ig.name(), instagramProfileUrl(ig.username()),
                    ig.accountType(), page.id(), page.name()));
        }
        return found;
    }

    private Map<String, PageData> facebookPages(String token) {
        Map<String, PageData> pages=new LinkedHashMap<>();
        Set<String> seenCursors=new HashSet<>();
        String after=null;
        do {
            Map<String, String> params=new LinkedHashMap<>();
            params.put("fields", "id,name,access_token,instagram_business_account{id,username,name}");
            params.put("limit", "100"); params.put("access_token", token);
            if (after != null) params.put("after", after);
            JsonNode result=graph("/me/accounts", params, true);
            JsonNode rows=result.path("data");
            if (rows.isArray()) for (JsonNode row : rows) {
                String id=optional(row, "id"); if (id == null) continue;
                String name=optional(row, "name"); JsonNode igNode=row.path("instagram_business_account"); InstagramData ig=null;
                if (igNode.isObject() && optional(igNode, "id") != null)
                    ig=new InstagramData(required(igNode, "id"), optional(igNode, "username"), optional(igNode, "name"), null);
                pages.put(id, new PageData(id, name, "https://www.facebook.com/"+id, required(row, "access_token"), ig));
            }
            after=optional(result.path("paging").path("cursors"), "after");
            if (after != null && !seenCursors.add(after)) break;
        } while (after != null);
        return pages;
    }

    private Candidate instagramCandidate(String token) {
        JsonNode me=instagram("/me", Map.of("fields", "user_id,username,name,account_type,profile_picture_url", "access_token", token));
        String id=optional(me, "user_id"); if (id == null) id=required(me, "id");
        String username=optional(me, "username");
        return new Candidate(id, SocialPlatform.INSTAGRAM, username, optional(me, "name"),
                instagramProfileUrl(username), optional(me, "account_type"), null, null);
    }

    private JsonNode graph(String path, Map<String, String> params, boolean versioned) {
        String root="https://graph.facebook.com/"+(versioned ? apiVersion : "")+path;
        URI uri=UriComponentsBuilder.fromUriString(root).queryParams(multi(params)).build().encode().toUri();
        return call(() -> http.get().uri(uri).retrieve().body(JsonNode.class));
    }
    private JsonNode instagram(String path, Map<String, String> params) {
        URI uri=UriComponentsBuilder.fromUriString("https://graph.instagram.com/"+apiVersion+path)
                .queryParams(multi(params)).build().encode().toUri();
        return call(() -> http.get().uri(uri).retrieve().body(JsonNode.class));
    }
    private JsonNode tokenObject(JsonNode response) {
        if (optional(response, "access_token") != null) return response;
        JsonNode data=response.path("data");
        if (data.isArray() && data.size() == 1 && optional(data.get(0), "access_token") != null) return data.get(0);
        throw failure("META_RESPONSE_INVALID", "Meta returned an incomplete account response. Please reconnect.", HttpStatus.BAD_GATEWAY);
    }
    private String facebookGrantedScopes(String accessToken) {
        JsonNode permissions=graph("/me/permissions", Map.of("access_token", accessToken), true).path("data");
        if (!permissions.isArray()) return null;
        List<String> granted=new ArrayList<>();
        for (JsonNode permission : permissions) {
            if ("granted".equalsIgnoreCase(optional(permission, "status"))) {
                String name=optional(permission, "permission"); if (name != null) granted.add(name);
            }
        }
        return granted.isEmpty() ? null : String.join(",", granted);
    }
    private String returnedScopes(JsonNode tokenResponse) {
        JsonNode scopes=tokenResponse.path("permissions");
        if (scopes.isArray()) {
            List<String> values=new ArrayList<>(); scopes.forEach(scope -> { if (!scope.asText().isBlank()) values.add(scope.asText()); });
            return values.isEmpty() ? null : String.join(",", values);
        }
        if (scopes.isTextual() && !scopes.asText().isBlank()) return scopes.asText();
        return null;
    }
    private MultiValueMap<String, String> multi(Map<String, String> values) {
        MultiValueMap<String, String> result=new LinkedMultiValueMap<>(); values.forEach(result::add); return result;
    }
    private <T> T call(java.util.function.Supplier<T> request) {
        try { return request.get(); }
        catch (RestClientException ex) { throw new MetaConnectionException("META_PROVIDER_ERROR", "Meta could not complete account authorization. Please try again.", HttpStatus.BAD_GATEWAY, ex); }
    }
    private List<Candidate> readCandidates(String value) {
        try { return json.readValue(value, CANDIDATE_LIST); }
        catch (Exception ex) { throw new IllegalStateException("Stored Meta connection choices are invalid.", ex); }
    }
    private String required(JsonNode node, String field) {
        String value=optional(node, field);
        if (value == null) throw failure("META_RESPONSE_INVALID", "Meta returned an incomplete account response. Please reconnect.", HttpStatus.BAD_GATEWAY);
        return value;
    }
    private String optional(JsonNode node, String field) {
        JsonNode value=node.path(field); return value.isMissingNode() || value.isNull() || value.asText().isBlank() ? null : value.asText();
    }
    private String instagramProfileUrl(String username) { return username == null ? null : "https://www.instagram.com/"+username+"/"; }
    private Instant expiry(JsonNode token) { long seconds=token.path("expires_in").asLong(0); return seconds > 0 ? Instant.now().plusSeconds(seconds) : null; }
    private URI redirect(String key, String value) {
        return URI.create(UriComponentsBuilder.fromUriString(frontendUrl).path("/settings/social-accounts/connect")
                .queryParam(key, value).build().encode().toUriString());
    }
    private String sha256(String value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (Exception ex) { throw new IllegalStateException(ex); }
    }
    private void requireConfigured() {
        if (appId.isBlank() || appSecret.isBlank()) throw failure("META_NOT_CONFIGURED", "Social account connection is not configured yet.", HttpStatus.SERVICE_UNAVAILABLE);
    }
    private MetaConnectionException failure(String code, String message, HttpStatus status) { return new MetaConnectionException(code, message, status); }
    private record ProviderToken(String value, String principalId, Instant expiresAt, String scopes) {}
    private record PageData(String id, String name, String profileUrl, String accessToken, InstagramData instagram) {}
    private record InstagramData(String id, String username, String name, String accountType) {}
    public record CallbackResult(URI redirectUri, String continuationSecret) {}
}
