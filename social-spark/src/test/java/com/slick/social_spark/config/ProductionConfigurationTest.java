package com.slick.social_spark.config;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.mock.env.MockEnvironment;

class ProductionConfigurationTest {
    private static final Map<String, String> SETTINGS = Map.of(
            "spring.datasource.url", "jdbc:postgresql://localhost:5432/launch",
            "spring.datasource.username", "test-user",
            "spring.datasource.password", "test-password",
            "socialspark.security.jwt-secret", "test-signing-secret",
            "socialspark.security.token-encryption-key", "test-token-key",
            "socialspark.frontend-url", "https://app.example.com",
            "socialspark.cors.allowed-origins", "https://app.example.com");

    @ParameterizedTest
    @CsvSource({
            "spring.datasource.url, DATABASE_URL",
            "spring.datasource.username, DATABASE_USERNAME",
            "spring.datasource.password, DATABASE_PASSWORD",
            "socialspark.security.jwt-secret, SOCIALSPARK_JWT_SECRET",
            "socialspark.security.token-encryption-key, SOCIALSPARK_TOKEN_ENCRYPTION_KEY",
            "socialspark.frontend-url, SOCIALSPARK_FRONTEND_URL",
            "socialspark.cors.allowed-origins, SOCIALSPARK_CORS_ALLOWED_ORIGINS"
    })
    void rejectsMissingSetting(String property, String variable) {
        MockEnvironment environment = launchEnvironment();
        environment.setProperty(property, "");
        assertThatThrownBy(() -> validate(environment))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining(variable);
    }

    @Test
    void rejectsH2AndMismatchedOrigins() {
        MockEnvironment h2 = launchEnvironment().withProperty("spring.datasource.url", "jdbc:h2:mem:test");
        assertThatThrownBy(() -> validate(h2)).hasMessageContaining("PostgreSQL");
        MockEnvironment console = launchEnvironment().withProperty("spring.h2.console.enabled", "true");
        assertThatThrownBy(() -> validate(console)).hasMessageContaining("dev profile");
        MockEnvironment cors = launchEnvironment().withProperty("socialspark.cors.allowed-origins", "https://other.example.com");
        assertThatThrownBy(() -> validate(cors)).hasMessageContaining("must include");
    }

    private static MockEnvironment launchEnvironment() {
        MockEnvironment environment = new MockEnvironment();
        SETTINGS.forEach(environment::setProperty);
        return environment;
    }

    private static void validate(MockEnvironment environment) {
        ProductionConfiguration.validateLaunchConfiguration(environment)
                .postProcessBeanFactory(new DefaultListableBeanFactory());
    }
}
