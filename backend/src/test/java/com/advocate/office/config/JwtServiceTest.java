package com.advocate.office.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.advocate.office.common.ApiException;
import com.advocate.office.common.CurrentUser;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.env.MockEnvironment;

class JwtServiceTest {

    private static final String VALID_SECRET = "0123456789abcdef0123456789abcdef-test-key";

    @Test
    void rejectsSecretsShorterThan32BytesInAllProfiles() {
        MockEnvironment env = new MockEnvironment().withProperty("dummy", "1");
        assertThatThrownBy(() -> new JwtService(null, 60, env))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("at least 32 bytes");
        assertThatThrownBy(() -> new JwtService("", 60, env))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("at least 32 bytes");
        assertThatThrownBy(() -> new JwtService("a".repeat(31), 60, env))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("at least 32 bytes");
    }

    @ParameterizedTest
    @ValueSource(strings = {"gcp", "staging", "prod", "production"})
    void rejectsPlaceholderSecretsInProductionLikeProfiles(String profile) {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles(profile);

        assertThatThrownBy(() -> new JwtService("change-me-0123456789abcdef0123456789", 60, env))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
        assertThatThrownBy(() -> new JwtService("default-secret-0123456789abcdef012345", 60, env))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
        assertThatThrownBy(() -> new JwtService(" ".repeat(40), 60, env))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
        assertThatThrownBy(() -> new JwtService("a".repeat(40), 60, env))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
        assertThatThrownBy(() -> new JwtService("my-weak-secret-0123456789abcdef0123456789", 60, env))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
        assertThatThrownBy(() -> new JwtService("my-weak-password-0123456789abcdef0123456", 60, env))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
    }

    @Test
    void acceptsValidSecretInProductionAndRoundTripsClaims() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("gcp");
        JwtService service = new JwtService(VALID_SECRET, 60, env);

        UUID userId = UUID.randomUUID();
        UUID officeId = UUID.randomUUID();
        String token = service.createToken(userId, officeId, "adv@example.test", "ADVOCATE");
        CurrentUser parsed = service.parse(token);

        assertThat(parsed.id()).isEqualTo(userId);
        assertThat(parsed.officeId()).isEqualTo(officeId);
        assertThat(parsed.email()).isEqualTo("adv@example.test");
        assertThat(parsed.role()).isEqualTo("ADVOCATE");
    }

    @Test
    void rejectsWrongSignatureTamperedExpiredAndMalformedTokens() {
        MockEnvironment env = new MockEnvironment();
        JwtService issuer = new JwtService(VALID_SECRET, 60, env);
        JwtService other = new JwtService("fedcba9876543210fedcba9876543210-other-key", 60, env);
        JwtService expiredIssuer = new JwtService(VALID_SECRET, -1, env);

        String valid = issuer.createToken(UUID.randomUUID(), UUID.randomUUID(), "u@example.test", "ADMIN");
        String expired = expiredIssuer.createToken(UUID.randomUUID(), UUID.randomUUID(), "u@example.test", "ADMIN");
        String tampered = valid.substring(0, valid.length() - 2) + (valid.endsWith("AA") ? "BB" : "AA");

        assertThatThrownBy(() -> other.parse(valid))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Invalid or expired token");
        assertThatThrownBy(() -> issuer.parse(tampered))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Invalid or expired token");
        assertThatThrownBy(() -> issuer.parse(expired))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Invalid or expired token");
        assertThatThrownBy(() -> issuer.parse("not-a-jwt"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Invalid or expired token");
        assertThat(VALID_SECRET.getBytes(StandardCharsets.UTF_8).length).isGreaterThanOrEqualTo(32);
    }
}
