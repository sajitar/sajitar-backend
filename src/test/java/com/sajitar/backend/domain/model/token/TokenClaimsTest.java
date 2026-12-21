package com.sajitar.backend.domain.model.token;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("TokenClaims")
class TokenClaimsTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00.750Z");

    private static final UUID PROFILE_ID = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");

    @Test
    @DisplayName("Gera jti UUIDv7, grava o profileId e trunca os instantes para segundos inteiros")
    void createsWithTruncatedInstants() {
        final var claims = TokenClaims.create(TokenUse.ACCESS, NOW, NOW.plusSeconds(3600), PROFILE_ID);

        assertThat(claims.id().version()).isEqualTo(7);
        assertThat(claims.use()).isEqualTo(TokenUse.ACCESS);
        assertThat(claims.issuedAt()).isEqualTo(Instant.parse("2026-01-01T10:00:00Z"));
        assertThat(claims.expiresAt()).isEqualTo(Instant.parse("2026-01-01T11:00:00Z"));
        assertThat(claims.profileId()).isEqualTo(PROFILE_ID);
    }

    @Test
    @DisplayName("Validade restante é a diferença até o exp")
    void reportsRemainingSeconds() {
        final var claims = TokenClaims.create(TokenUse.REFRESH, NOW, NOW.plusSeconds(600), PROFILE_ID);

        assertThat(claims.expiresInSeconds(NOW)).isEqualTo(600L);
    }

    @Test
    @DisplayName("Validade restante nunca é negativa")
    void neverReportsNegativeRemainingSeconds() {
        final var claims = TokenClaims.create(TokenUse.REFRESH, NOW.minusSeconds(120), NOW.minusSeconds(60), PROFILE_ID);

        assertThat(claims.expiresInSeconds(NOW)).isZero();
    }

    @Test
    @DisplayName("profileId nulo não cria claims")
    void rejectsNullProfileId() {
        assertThat(catchThrowable(() -> TokenClaims.create(TokenUse.ACCESS, NOW, NOW.plusSeconds(3600), null)))
                .isInstanceOf(NullPointerException.class);
    }

}
