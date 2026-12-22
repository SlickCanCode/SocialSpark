package com.slick.social_spark.api.social;

import com.slick.social_spark.api.social.SocialConnectionDtos.*;
import com.slick.social_spark.model.MetaLoginType;
import com.slick.social_spark.service.MetaSocialConnectionService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseCookie;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Value;

@RestController
@RequestMapping("/api/v1/brand/social-accounts")
public class SocialConnectionController {
    private final MetaSocialConnectionService connections;
    private final boolean secureCookie;
    private final String sameSite;
    public SocialConnectionController(MetaSocialConnectionService connections,
            @Value("${socialspark.cookie.secure}") boolean secureCookie,
            @Value("${socialspark.cookie.same-site}") String sameSite) {
        this.connections = connections; this.secureCookie=secureCookie; this.sameSite=sameSite;
    }

    @GetMapping
    public List<ConnectedAccountResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return connections.list(UUID.fromString(jwt.getSubject()));
    }

    @PostMapping("/oauth/{provider}")
    public AuthorizationResponse authorize(@AuthenticationPrincipal Jwt jwt, @PathVariable String provider) {
        MetaLoginType loginType;
        try { loginType = MetaLoginType.valueOf(provider.toUpperCase(java.util.Locale.ROOT)); }
        catch (IllegalArgumentException ex) { throw new com.slick.social_spark.exception.MetaConnectionException(
                "UNSUPPORTED_PROVIDER", "Choose Facebook or Instagram.", HttpStatus.BAD_REQUEST); }
        return connections.start(UUID.fromString(jwt.getSubject()), loginType);
    }

    @GetMapping("/oauth/pending/{flowId}")
    public CandidateResponse candidates(@PathVariable UUID flowId, @CookieValue(name="SS_META_FLOW", required=false) String capability) {
        return connections.candidates(flowId, capability);
    }

    @PostMapping("/oauth/pending/{flowId}/complete")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<List<ConnectedAccountResponse>> complete(@PathVariable UUID flowId,
            @CookieValue(name="SS_META_FLOW", required=false) String capability, @RequestBody CompleteConnectionRequest request) {
        if (request.accountIds() == null || request.accountIds().isEmpty()) throw new com.slick.social_spark.exception.MetaConnectionException(
                "NO_ACCOUNTS_SELECTED", "Select at least one account to connect.", HttpStatus.BAD_REQUEST);
        if (request.accountIds().size() > 100) throw new com.slick.social_spark.exception.MetaConnectionException(
                "TOO_MANY_ACCOUNTS_SELECTED", "Select no more than 100 accounts at a time.", HttpStatus.BAD_REQUEST);
        List<ConnectedAccountResponse> saved=connections.complete(flowId, request.accountIds(), capability);
        ResponseCookie clear=ResponseCookie.from("SS_META_FLOW", "").httpOnly(true).secure(secureCookie).sameSite(sameSite)
                .path("/api/v1/brand/social-accounts/oauth/pending").maxAge(0).build();
        return ResponseEntity.status(HttpStatus.CREATED).header(HttpHeaders.SET_COOKIE, clear.toString()).body(saved);
    }
}
