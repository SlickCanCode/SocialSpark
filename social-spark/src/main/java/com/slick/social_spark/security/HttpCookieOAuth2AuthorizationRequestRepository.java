package com.slick.social_spark.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/**
 * Stateless OAuth2 authorization-request store backed by an AES-GCM encrypted,
 * HttpOnly cookie. Required because SecurityConfiguration uses STATELESS
 * sessions, where Spring's default HttpSession repository cannot persist OAuth
 * state/nonce across the Google redirect.
 */
@Component
public class HttpCookieOAuth2AuthorizationRequestRepository
        implements AuthorizationRequestRepository<OAuth2AuthorizationRequest> {

    private static final String COOKIE_NAME = "SS_OAUTH2_AUTH_REQ";
    private static final Duration COOKIE_TTL = Duration.ofMinutes(3);

    private final ObjectMapper mapper;
    private final TokenCipher cipher;
    private final boolean secureCookie;

    public HttpCookieOAuth2AuthorizationRequestRepository(
            ObjectMapper mapper,
            TokenCipher cipher,
            @Value("${socialspark.cookie.secure}") boolean secureCookie) {
        this.mapper = mapper;
        this.cipher = cipher;
        this.secureCookie = secureCookie;
    }

    @Override
    public OAuth2AuthorizationRequest loadAuthorizationRequest(HttpServletRequest request) {
        String raw = readCookie(request);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            String json = cipher.decrypt(raw);
            SerializedAuthorizationRequest stored = mapper.readValue(json, SerializedAuthorizationRequest.class);
            if (stored == null || stored.authorizationUri() == null || stored.clientId() == null) {
                return null;
            }
            return OAuth2AuthorizationRequest.authorizationCode()
                    .authorizationUri(stored.authorizationUri())
                    .clientId(stored.clientId())
                    .redirectUri(stored.redirectUri())
                    .scopes(stored.scopes() == null ? Set.of() : new LinkedHashSet<>(stored.scopes()))
                    .state(stored.state())
                    .additionalParameters(stored.additionalParameters() == null ? Map.of() : new LinkedHashMap<>(stored.additionalParameters()))
                    .authorizationRequestUri(stored.authorizationRequestUri())
                    .attributes(attrs -> {
                        if (stored.attributes() != null) {
                            attrs.putAll(stored.attributes());
                        }
                    })
                    .build();
        } catch (RuntimeException ex) {
            return null;
        }
    }

    @Override
    public void saveAuthorizationRequest(
            OAuth2AuthorizationRequest authorizationRequest,
            HttpServletRequest request,
            HttpServletResponse response) {
        if (authorizationRequest == null) {
            clearCookie(response);
            return;
        }
        SerializedAuthorizationRequest payload = new SerializedAuthorizationRequest(
                authorizationRequest.getAuthorizationUri(),
                authorizationRequest.getClientId(),
                authorizationRequest.getRedirectUri(),
                authorizationRequest.getScopes(),
                authorizationRequest.getState(),
                authorizationRequest.getAdditionalParameters(),
                authorizationRequest.getAuthorizationRequestUri(),
                authorizationRequest.getAttributes());
        String encrypted = cipher.encrypt(mapper.writeValueAsString(payload));
        ResponseCookie cookie = ResponseCookie.from(COOKIE_NAME, encrypted)
                .httpOnly(true)
                .secure(secureCookie)
                .path("/")
                .maxAge(COOKIE_TTL)
                .sameSite("Lax")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    @Override
    public OAuth2AuthorizationRequest removeAuthorizationRequest(
            HttpServletRequest request,
            HttpServletResponse response) {
        OAuth2AuthorizationRequest existing = loadAuthorizationRequest(request);
        clearCookie(response);
        return existing;
    }

    private String readCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (COOKIE_NAME.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private void clearCookie(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(COOKIE_NAME, "")
                .httpOnly(true)
                .secure(secureCookie)
                .path("/")
                .maxAge(0)
                .sameSite("Lax")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private record SerializedAuthorizationRequest(
            String authorizationUri,
            String clientId,
            String redirectUri,
            Set<String> scopes,
            String state,
            Map<String, Object> additionalParameters,
            String authorizationRequestUri,
            Map<String, Object> attributes) {}
}
