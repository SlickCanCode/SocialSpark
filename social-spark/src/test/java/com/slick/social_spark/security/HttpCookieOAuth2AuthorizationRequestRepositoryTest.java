package com.slick.social_spark.security;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.http.Cookie;
import java.util.Base64;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import tools.jackson.databind.ObjectMapper;

class HttpCookieOAuth2AuthorizationRequestRepositoryTest {

    private final HttpCookieOAuth2AuthorizationRequestRepository repository =
            new HttpCookieOAuth2AuthorizationRequestRepository(
                    new ObjectMapper(),
                    new TokenCipher(Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes())),
                    true);

    @Test
    void roundTripsAuthorizationRequestThroughEncryptedCookie() {
        OAuth2AuthorizationRequest original = OAuth2AuthorizationRequest.authorizationCode()
                .authorizationUri("https://accounts.google.com/o/oauth2/v2/auth")
                .clientId("client-123")
                .redirectUri("http://localhost:8080/login/oauth2/code/google")
                .scopes(Set.of("openid", "profile", "email"))
                .state("state-abc")
                .additionalParameters(Map.of("nonce", "nonce-xyz"))
                .attributes(Map.of("registration_id", "google", "nonce", "nonce-xyz"))
                .build();

        MockHttpServletRequest saveReq = new MockHttpServletRequest();
        MockHttpServletResponse saveRes = new MockHttpServletResponse();
        repository.saveAuthorizationRequest(original, saveReq, saveRes);

        String setCookie = saveRes.getHeader(HttpHeaders.SET_COOKIE);
        assertThat(setCookie).contains("SS_OAUTH2_AUTH_REQ=").contains("HttpOnly").contains("SameSite=Lax");
        String cookieValue = setCookie.substring("SS_OAUTH2_AUTH_REQ=".length(), setCookie.indexOf(';'));

        MockHttpServletRequest callbackReq = new MockHttpServletRequest();
        callbackReq.setCookies(new Cookie("SS_OAUTH2_AUTH_REQ", cookieValue));
        MockHttpServletResponse callbackRes = new MockHttpServletResponse();

        OAuth2AuthorizationRequest loaded = repository.removeAuthorizationRequest(callbackReq, callbackRes);
        assertThat(loaded).isNotNull();
        assertThat(loaded.getState()).isEqualTo("state-abc");
        assertThat(loaded.getClientId()).isEqualTo("client-123");
        assertThat(loaded.getScopes()).containsExactlyInAnyOrder("openid", "profile", "email");
        assertThat(loaded.getAttributes()).containsEntry("registration_id", "google").containsEntry("nonce", "nonce-xyz");
        assertThat(callbackRes.getHeader(HttpHeaders.SET_COOKIE)).contains("Max-Age=0");
    }

    @Test
    void returnsNullWhenCookieIsTamperedOrMissing() {
        MockHttpServletRequest req = new MockHttpServletRequest();
        assertThat(repository.loadAuthorizationRequest(req)).isNull();

        req.setCookies(new Cookie("SS_OAUTH2_AUTH_REQ", "not-valid-ciphertext"));
        assertThat(repository.loadAuthorizationRequest(req)).isNull();
    }
}
