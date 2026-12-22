package com.slick.social_spark.security;

import com.slick.social_spark.model.Brand;
import com.slick.social_spark.repository.BrandRepository;
import com.slick.social_spark.service.AuthService;
import com.slick.social_spark.service.BrandService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class GoogleLoginSuccessHandler implements AuthenticationSuccessHandler {
    private static final String REFRESH_COOKIE_NAME = "SS_REFRESH";
    private final BrandRepository brands;
    private final BrandService brandService;
    private final AuthService auth;
    private final String frontendUrl;
    private final Duration cookieTtl;
    private final boolean secureCookie;
    private final String sameSite;

    public GoogleLoginSuccessHandler(BrandRepository brands, BrandService brandService, AuthService auth,
            @Value("${socialspark.frontend-url}") String frontendUrl,
            @Value("${socialspark.security.oauth-cookie-ttl}") Duration cookieTtl,
            @Value("${socialspark.cookie.secure}") boolean secureCookie,
            @Value("${socialspark.cookie.same-site}") String sameSite) {
        this.brands = brands;
        this.brandService = brandService;
        this.auth = auth;
        this.frontendUrl = frontendUrl;
        this.cookieTtl = cookieTtl;
        this.secureCookie = secureCookie;
        this.sameSite = sameSite;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException, ServletException {
        OAuth2User user = (OAuth2User) authentication.getPrincipal();
        String subject = (String) user.getAttribute("sub");
        Brand brand = brands.findByGoogleSubject(subject).orElseThrow(() -> new IllegalStateException("OAuth account was not provisioned."));
        auth.recordSuccessfulLogin(brand);
        var session = auth.startSession(brand);
        Duration maxAge = Duration.between(Instant.now(), session.accessExpiresAt());
        if (maxAge.isNegative()) maxAge = Duration.ZERO;
        if (maxAge.compareTo(cookieTtl) > 0) maxAge = cookieTtl;
        ResponseCookie cookie = ResponseCookie.from("SS_JWT", session.accessToken()).httpOnly(true).secure(secureCookie).path("/")
                .maxAge(maxAge).sameSite(sameSite).build();
        response.addHeader("Set-Cookie", cookie.toString());
        Duration refreshMaxAge = Duration.between(Instant.now(), session.refreshExpiresAt());
        if (refreshMaxAge.isNegative()) refreshMaxAge = Duration.ZERO;
        ResponseCookie refreshCookie = ResponseCookie.from(REFRESH_COOKIE_NAME, session.refreshToken()).httpOnly(true).secure(secureCookie)
                .path("/api/v1/auth").maxAge(refreshMaxAge).sameSite(sameSite).build();
        response.addHeader("Set-Cookie", refreshCookie.toString());
        if (request.getSession(false) != null) request.getSession(false).invalidate();

        UriComponentsBuilder redirect = UriComponentsBuilder.fromUriString(frontendUrl).path("/auth/callback");
        if (brandService.needsOnboarding(brand.getId())) {
            redirect.queryParam("onboarding", "1");
        }
        response.sendRedirect(redirect.build().toUriString());
    }
}
