package com.slick.social_spark.security;

import com.slick.social_spark.model.Brand;
import com.slick.social_spark.repository.BrandRepository;
import java.util.Locale;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Provisions or links a Brand account on Google OAuth2 / OIDC sign-in.
 * Google uses the openid scope, so Spring Security invokes loadOidcUser;
 * loadUser is retained for non-OIDC OAuth2 compatibility.
 */
@Service
public class GoogleBrandUserService implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {
    private final BrandRepository brands;
    private final DefaultOAuth2UserService oauthDelegate = new DefaultOAuth2UserService();
    private final OidcUserService oidcDelegate = new OidcUserService();

    public GoogleBrandUserService(BrandRepository brands) {
        this.brands = brands;
    }

    @Override
    @Transactional
    public OAuth2User loadUser(OAuth2UserRequest request) throws OAuth2AuthenticationException {
        OAuth2User user = oauthDelegate.loadUser(request);
        provisionOrLinkBrand(
                user.getAttribute("email"),
                user.getAttribute("sub"),
                user.getAttribute("email_verified"),
                user.getAttribute("name"));
        return user;
    }

    @Transactional
    public OidcUser loadOidcUser(OidcUserRequest request) throws OAuth2AuthenticationException {
        OidcUser user = oidcDelegate.loadUser(request);
        provisionOrLinkBrand(
                user.getEmail(),
                user.getSubject(),
                user.getEmailVerified(),
                user.getFullName() != null ? user.getFullName() : user.getAttribute("name"));
        return user;
    }

    private void provisionOrLinkBrand(String email, String subject, Boolean verified, String displayName) {
        if (email == null || subject == null || !Boolean.TRUE.equals(verified)) {
            throw oauthFailure("Google did not provide a verified email address.");
        }
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        brands.findByGoogleSubject(subject).orElseGet(() -> {
            Brand byEmail = brands.findByEmail(normalized).orElse(null);
            if (byEmail != null) {
                if (byEmail.getGoogleSubject() != null && !byEmail.getGoogleSubject().equals(subject)) {
                    throw oauthFailure("This email is linked to another Google account.");
                }
                byEmail.setGoogleSubject(subject);
                return brands.save(byEmail);
            }
            Brand created = new Brand(displayName == null || displayName.isBlank() ? "My Brand" : displayName.trim(), null);
            created.setEmail(normalized);
            created.setGoogleSubject(subject);
            return brands.save(created);
        });
    }

    private OAuth2AuthenticationException oauthFailure(String message) {
        return new OAuth2AuthenticationException(new OAuth2Error("invalid_user_info"), message);
    }
}
