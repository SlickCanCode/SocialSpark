package com.slick.social_spark.config;

import java.net.URI;
import java.util.Arrays;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

@Configuration(proxyBeanMethods = false)
@Profile("!dev | prod")
class ProductionConfiguration {

    @Bean
    static BeanFactoryPostProcessor validateLaunchConfiguration(Environment environment) {
        return factory -> {
            if (environment.acceptsProfiles(Profiles.of("dev"))) {
                throw new IllegalStateException("The prod and dev profiles cannot be active together.");
            }
            if (environment.getProperty("spring.h2.console.enabled", Boolean.class, false)) {
                throw new IllegalStateException("The H2 console is available only in the dev profile.");
            }
            String databaseUrl = requireSetting(environment, "spring.datasource.url", "DATABASE_URL");
            if (!databaseUrl.startsWith("jdbc:postgresql://")) {
                throw new IllegalStateException("DATABASE_URL must be a PostgreSQL JDBC URL.");
            }
            requireSetting(environment, "spring.datasource.username", "DATABASE_USERNAME");
            requireSetting(environment, "spring.datasource.password", "DATABASE_PASSWORD");
            requireSetting(environment, "socialspark.security.jwt-secret", "SOCIALSPARK_JWT_SECRET");
            requireSetting(environment, "socialspark.security.token-encryption-key", "SOCIALSPARK_TOKEN_ENCRYPTION_KEY");

            String frontend = requireSetting(environment, "socialspark.frontend-url", "SOCIALSPARK_FRONTEND_URL");
            requireHttpsOrigin(frontend, "SOCIALSPARK_FRONTEND_URL");
            String origins = requireSetting(environment, "socialspark.cors.allowed-origins", "SOCIALSPARK_CORS_ALLOWED_ORIGINS");
            var allowedOrigins = Arrays.stream(origins.split(",", -1)).map(String::trim).toList();
            allowedOrigins.forEach(origin -> requireHttpsOrigin(origin, "SOCIALSPARK_CORS_ALLOWED_ORIGINS"));
            if (!allowedOrigins.contains(frontend)) {
                throw new IllegalStateException("SOCIALSPARK_CORS_ALLOWED_ORIGINS must include SOCIALSPARK_FRONTEND_URL.");
            }
        };
    }

    private static String requireSetting(Environment environment, String property, String variable) {
        String value = environment.getProperty(property);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(variable + " is required outside the dev profile.");
        }
        return value;
    }

    private static void requireHttpsOrigin(String value, String variable) {
        try {
            URI uri = URI.create(value);
            if ("https".equals(uri.getScheme()) && uri.getHost() != null && uri.getRawPath().isEmpty()
                    && uri.getRawQuery() == null && uri.getRawFragment() == null && uri.getRawUserInfo() == null) {
                return;
            }
        } catch (IllegalArgumentException ignored) {
            // Report the setting name without echoing its value.
        }
        throw new IllegalStateException(variable + " must contain HTTPS origins without a path, query, or fragment.");
    }
}
