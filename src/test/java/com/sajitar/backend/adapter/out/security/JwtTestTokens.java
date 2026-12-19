package com.sajitar.backend.adapter.out.security;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.sajitar.backend.configuration.JwtPropertiesFixture;

import lombok.experimental.UtilityClass;

/** Emite tokens arbitrários (inclusive inválidos) para exercitar os decoders. */
@UtilityClass
final class JwtTestTokens {

    static final SecretKey KEY = key(JwtPropertiesFixture.SECRET);

    static final String PROFILE_ID = "550e8400-e29b-41d4-a716-446655440000";

    static SecretKey key(final String secret) {
        return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    static JwtEncoder encoder(final SecretKey key) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }

    static String token(
            final SecretKey key,
            final String id,
            final String type,
            final String issuer,
            final List<String> audience,
            final Instant issuedAt,
            final Instant expiresAt) {
        return token(key, id, type, issuer, audience, issuedAt, expiresAt, PROFILE_ID);
    }

    static String token(
            final SecretKey key,
            final String id,
            final String type,
            final String issuer,
            final List<String> audience,
            final Instant issuedAt,
            final Instant expiresAt,
            final String subject) {
        return encode(key, id, type, null, issuer, audience, issuedAt, expiresAt, subject);
    }

    static String tokenWithLegacyUse(
            final SecretKey key,
            final String id,
            final String tokenUse,
            final String issuer,
            final List<String> audience,
            final Instant issuedAt,
            final Instant expiresAt) {
        return encode(key, id, null, tokenUse, issuer, audience, issuedAt, expiresAt, PROFILE_ID);
    }

    private static String encode(
            final SecretKey key,
            final String id,
            final String type,
            final String tokenUse,
            final String issuer,
            final List<String> audience,
            final Instant issuedAt,
            final Instant expiresAt,
            final String subject) {
        final var claims = JwtClaimsSet.builder().issuer(issuer).issuedAt(issuedAt);
        if (id != null) {
            claims.id(id);
        }
        if (audience != null) {
            claims.audience(audience);
        }
        if (expiresAt != null) {
            claims.expiresAt(expiresAt);
        }
        if (type != null) {
            claims.claim(JwtClaims.TYPE, type);
        }
        if (tokenUse != null) {
            claims.claim("token_use", tokenUse);
        }
        if (subject != null) {
            claims.subject(subject);
        }
        return encoder(key)
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims.build()))
                .getTokenValue();
    }

}
