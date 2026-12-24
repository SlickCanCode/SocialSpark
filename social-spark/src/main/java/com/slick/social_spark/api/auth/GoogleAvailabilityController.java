package com.slick.social_spark.api.auth;

import com.slick.social_spark.exception.ApplicationException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class GoogleAvailabilityController {
    private final ClientRegistrationRepository registrations;

    GoogleAvailabilityController(ClientRegistrationRepository registrations) {
        this.registrations = registrations;
    }

    @GetMapping("/api/v1/auth/providers")
    ResponseEntity<Providers> providers() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new Providers(registrations.findByRegistrationId("google") != null));
    }

    // Spring Security handles both paths whenever Google login is configured.
    @GetMapping({"/oauth2/authorization/google", "/login/oauth2/code/google"})
    void unavailable() {
        throw new ApplicationException(HttpStatus.SERVICE_UNAVAILABLE, "GOOGLE_SIGN_IN_UNAVAILABLE",
                "Google sign-in is unavailable. Continue with email.");
    }

    record Providers(boolean google) {}
}
