package com.slick.social_spark.security;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CrossSiteCookieConfiguration {
    private final boolean secure;
    private final String sameSite;

    public CrossSiteCookieConfiguration(@Value("${socialspark.cookie.secure}") boolean secure,
            @Value("${socialspark.cookie.same-site}") String sameSite) {
        this.secure = secure;
        this.sameSite = sameSite;
    }

    @PostConstruct
    void validateCrossSiteCookies() {
        if (!secure || !"None".equalsIgnoreCase(sameSite)) {
            throw new IllegalStateException("Cross-site authentication requires SOCIALSPARK_COOKIE_SECURE=true and SOCIALSPARK_COOKIE_SAME_SITE=None.");
        }
    }
}
