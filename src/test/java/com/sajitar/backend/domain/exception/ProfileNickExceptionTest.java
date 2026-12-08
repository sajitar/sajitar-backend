package com.sajitar.backend.domain.exception;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Exceções de nick do perfil")
class ProfileNickExceptionTest {

    @Test
    @DisplayName("Nick repetido usa o campo nick")
    void nickAlreadyRegisteredUsesNickField() {
        final var exception = new NickAlreadyRegisteredException();

        assertThat(exception.content()).containsOnlyKeys("nick");
        assertThat(exception.content().get("nick")).containsExactly(NickAlreadyRegisteredException.MESSAGE_KEY);
    }

    @Test
    @DisplayName("Busca inválida guarda o mapa recebido")
    void invalidSearchKeepsContent() {
        final var content = Map.of("exact", List.of("validation.exact.excluded-by-name"));

        final var exception = new InvalidProfileSearchException(content);

        assertThat(exception.content()).containsOnlyKeys("exact");
        assertThat(exception.content().get("exact")).containsExactly("validation.exact.excluded-by-name");
    }

}
