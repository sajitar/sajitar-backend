package com.sajitar.backend.domain.port.token;

import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenDecoder {

    /**
     * Devolve o {@code jti} do refresh; lança
     * {@link com.sajitar.backend.domain.exception.InvalidRefreshTokenException}
     * quando assinatura, {@code iss}, {@code aud}, {@code type} ou
     * {@code exp} não conferem. {@code sub} ausente ou malformado ainda devolve
     * o {@code jti}.
     */
    UUID refreshId(String token);

    /**
     * Devolve o {@code profileId} da claim {@code sub} quando o refresh é válido;
     * vazio quando {@code sub} não é um UUID.
     */
    Optional<UUID> profileId(String token);

}
