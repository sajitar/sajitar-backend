package com.sajitar.backend.domain.port.token;

import java.util.Optional;
import java.util.UUID;

public interface AccessTokenDecoder {

    /**
     * Devolve o {@code jti} do access quando assinatura, {@code iss}, {@code aud},
     * {@code type} e {@code exp} conferem; vazio em qualquer outro caso.
     * {@code sub} ausente ou malformado ainda devolve o {@code jti}.
     */
    Optional<UUID> accessId(String token);

    /**
     * Devolve o {@code profileId} da claim {@code sub} quando o access é válido;
     * vazio quando {@code sub} não é um UUID.
     */
    Optional<UUID> profileId(String token);

}
