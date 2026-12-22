package com.slick.social_spark.api.auth;

import com.slick.social_spark.api.brand.BrandResponse;
import com.slick.social_spark.service.IssuedAuthSession;
import com.slick.social_spark.service.AuthService;
import com.slick.social_spark.service.BrandService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private static final String REFRESH_COOKIE_NAME="SS_REFRESH";
    private final AuthService auth;
    private final BrandService brands;
    private final boolean secureCookie;
    private final String sameSite;
    public AuthController(AuthService auth, BrandService brands,
            @Value("${socialspark.cookie.secure}") boolean secureCookie,
            @Value("${socialspark.cookie.same-site}") String sameSite) {
        this.auth=auth; this.brands=brands; this.secureCookie=secureCookie; this.sameSite=sameSite;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        IssuedAuthSession session=auth.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .header("Set-Cookie", accessCookie(session))
                .header("Set-Cookie", refreshCookie(session))
                .body(session.authentication());
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        IssuedAuthSession session=auth.login(request);
        return ResponseEntity.ok()
                .header("Set-Cookie", accessCookie(session))
                .header("Set-Cookie", refreshCookie(session))
                .body(session.authentication());
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@CookieValue(name=REFRESH_COOKIE_NAME, required=false) String refreshToken) {
        IssuedAuthSession session=auth.refresh(refreshToken);
        return ResponseEntity.ok()
                .header("Set-Cookie", accessCookie(session))
                .header("Set-Cookie", refreshCookie(session))
                .body(session.authentication());
    }

    @GetMapping("/csrf")
    public CsrfToken csrf(CsrfToken token) { return token; }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@CookieValue(name=REFRESH_COOKIE_NAME, required=false) String refreshToken) {
        auth.revokeRefreshSession(refreshToken);
        return ResponseEntity.noContent()
                .header("Set-Cookie", clearCookie("SS_JWT", "/"))
                .header("Set-Cookie", clearCookie(REFRESH_COOKIE_NAME, "/api/v1/auth"))
                .build();
    }

    @PostMapping("/sessions/revoke")
    public ResponseEntity<Void> revokeAllSessions(@AuthenticationPrincipal Jwt jwt) {
        auth.revokeAllSessions(UUID.fromString(jwt.getSubject()));
        return ResponseEntity.noContent()
                .header("Set-Cookie", clearCookie("SS_JWT", "/"))
                .header("Set-Cookie", clearCookie(REFRESH_COOKIE_NAME, "/api/v1/auth"))
                .build();
    }

    @GetMapping("/me")
    public BrandResponse me(@AuthenticationPrincipal Jwt jwt) {
        return brands.getProfile(UUID.fromString(jwt.getSubject()));
    }

    private String refreshCookie(IssuedAuthSession session) {
        long maxAge=Math.max(0, java.time.Duration.between(java.time.Instant.now(), session.refreshExpiresAt()).toSeconds());
        return ResponseCookie.from(REFRESH_COOKIE_NAME, session.refreshToken()).httpOnly(true).secure(secureCookie)
                .path("/api/v1/auth").maxAge(maxAge).sameSite(sameSite).build().toString();
    }

    private String accessCookie(IssuedAuthSession session) {
        long maxAge=Math.max(0, java.time.Duration.between(java.time.Instant.now(), session.accessExpiresAt()).toSeconds());
        return ResponseCookie.from("SS_JWT", session.accessToken()).httpOnly(true).secure(secureCookie)
                .path("/").maxAge(maxAge).sameSite(sameSite).build().toString();
    }

    private String clearCookie(String name, String path) {
        return ResponseCookie.from(name, "").httpOnly(true).secure(secureCookie).path(path)
                .maxAge(0).sameSite(sameSite).build().toString();
    }
}
