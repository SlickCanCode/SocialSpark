package com.slick.social_spark.security;

import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
public class SecurityConfiguration {
    private static final RequestMatcher SESSION_ENDPOINTS = new OrRequestMatcher(
            Arrays.stream(new String[]{"/register", "/login", "/refresh", "/logout", "/csrf", "/providers"})
                    .<RequestMatcher>map(path -> PathPatternRequestMatcher.withDefaults().matcher("/api/v1/auth" + path))
                    .toList());
    @Bean
    PasswordEncoder passwordEncoder() { return Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8(); }

    @Bean
    BearerTokenResolver bearerTokenResolver() {
        return request -> {
            if (SESSION_ENDPOINTS.matches(request)) return null;
            String header=request.getHeader(HttpHeaders.AUTHORIZATION);
            if (header!=null && header.startsWith("Bearer ")) return header.substring(7);
            if (request.getCookies()!=null) for (var cookie:request.getCookies()) if ("SS_JWT".equals(cookie.getName())) return cookie.getValue();
            return null;
        };
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(@Value("${socialspark.cors.allowed-origins}") String origins) {
        CorsConfiguration config=new CorsConfiguration();
        config.setAllowedOrigins(Arrays.stream(origins.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "X-Requested-With", "X-XSRF-TOKEN", "X-Trace-Id"));
        config.setExposedHeaders(List.of("Location"));
        config.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source=new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, BearerTokenResolver bearerTokenResolver,
            ApiSecurityHandlers handlers, GoogleBrandUserService googleUsers, GoogleLoginSuccessHandler googleSuccess,
            HttpCookieOAuth2AuthorizationRequestRepository oauth2AuthorizationRequestRepository,
            ClientRegistrationRepository registrations,
            @Value("${socialspark.cookie.secure}") boolean secureCookie,
            @Value("${socialspark.cookie.same-site}") String sameSite,
            @Value("${socialspark.frontend-url}") String frontendUrl,
            @Value("${spring.h2.console.enabled}") boolean h2ConsoleEnabled) throws Exception {
        var h2Console = PathPatternRequestMatcher.withDefaults().matcher("/h2-console/**");
        http.cors(Customizer.withDefaults())
                .csrf(csrf -> {
                    csrf.csrfTokenRepository(csrfCookieRepository(secureCookie, sameSite));
                    if (h2ConsoleEnabled) csrf.ignoringRequestMatchers(h2Console);
                })
                .headers(headers -> {
                    if (h2ConsoleEnabled) headers.frameOptions(frame -> frame.sameOrigin());
                })
                .authorizeHttpRequests(auth -> {
                    if (h2ConsoleEnabled) auth.requestMatchers(h2Console).permitAll();
                    auth.requestMatchers(SESSION_ENDPOINTS).permitAll()
                            .requestMatchers("/api/v1/brand/social-accounts/oauth/pending/**",
                            "/oauth2/meta/callback", "/oauth2/**", "/login/oauth2/**", "/error").permitAll()
                            .anyRequest().authenticated();
                })
                .exceptionHandling(errors -> errors.authenticationEntryPoint(handlers).accessDeniedHandler(handlers))
                .oauth2ResourceServer(resource -> resource.jwt(Customizer.withDefaults()).bearerTokenResolver(bearerTokenResolver))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        if (registrations.findByRegistrationId("google") != null) {
            http.oauth2Login(login -> login
                        .clientRegistrationRepository(registrations)
                        .authorizationEndpoint(endpoint -> endpoint.authorizationRequestRepository(oauth2AuthorizationRequestRepository))
                        .userInfoEndpoint(info -> info.userService(googleUsers).oidcUserService(googleUsers::loadOidcUser))
                        .successHandler(googleSuccess)
                        .failureHandler((request, response, exception) -> response.sendRedirect(frontendUrl + "/auth/callback?error=google")));
        }
        return http.build();
    }

    private CookieCsrfTokenRepository csrfCookieRepository(boolean secureCookie, String sameSite) {
        CookieCsrfTokenRepository repository=CookieCsrfTokenRepository.withHttpOnlyFalse();
        repository.setCookiePath("/");
        repository.setCookieCustomizer(cookie -> cookie.secure(secureCookie).sameSite(sameSite).path("/"));
        return repository;
    }
}
