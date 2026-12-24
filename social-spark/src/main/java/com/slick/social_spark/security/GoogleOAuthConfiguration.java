package com.slick.social_spark.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;

@Configuration(proxyBeanMethods = false)
class GoogleOAuthConfiguration {
    @Bean
    ClientRegistrationRepository clientRegistrationRepository(
            @Value("${spring.security.oauth2.client.registration.google.client-id:${GOOGLE_CLIENT_ID:}}") String clientId,
            @Value("${spring.security.oauth2.client.registration.google.client-secret:${GOOGLE_CLIENT_SECRET:}}") String secret,
            @Value("${spring.security.oauth2.client.registration.google.redirect-uri:}") String redirectUri) {
        if (clientId.isBlank() || secret.isBlank()) return registrationId -> null;

        var google = CommonOAuth2Provider.GOOGLE.getBuilder("google")
                .clientId(clientId.strip()).clientSecret(secret.strip());
        if (!redirectUri.isBlank()) google.redirectUri(redirectUri.strip());
        return new InMemoryClientRegistrationRepository(google.build());
    }
}
