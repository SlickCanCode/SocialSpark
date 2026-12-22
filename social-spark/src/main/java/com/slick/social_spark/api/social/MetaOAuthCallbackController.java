package com.slick.social_spark.api.social;

import com.slick.social_spark.service.MetaSocialConnectionService;
import java.net.URI;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MetaOAuthCallbackController {
    private final MetaSocialConnectionService connections;
    private final boolean secureCookie;
    private final String sameSite;
    private final Duration flowTtl;
    public MetaOAuthCallbackController(MetaSocialConnectionService connections,
            @Value("${socialspark.cookie.secure}") boolean secureCookie,
            @Value("${socialspark.cookie.same-site}") String sameSite,
            @Value("${socialspark.meta.flow-ttl}") Duration flowTtl) {
        this.connections=connections; this.secureCookie=secureCookie; this.sameSite=sameSite; this.flowTtl=flowTtl;
    }

    @GetMapping("/oauth2/meta/callback")
    public ResponseEntity<Void> callback(@RequestParam(required=false) String code,
            @RequestParam(required=false) String state, @RequestParam(required=false) String error) {
        MetaSocialConnectionService.CallbackResult result=connections.callback(code, state, error);
        ResponseEntity.BodyBuilder response=ResponseEntity.status(302).header(HttpHeaders.LOCATION, result.redirectUri().toString());
        if (result.continuationSecret() != null) {
            ResponseCookie cookie=ResponseCookie.from("SS_META_FLOW", result.continuationSecret()).httpOnly(true).secure(secureCookie)
                    .sameSite(sameSite).path("/api/v1/brand/social-accounts/oauth/pending").maxAge(flowTtl).build();
            response.header(HttpHeaders.SET_COOKIE, cookie.toString());
        }
        return response.build();
    }
}
