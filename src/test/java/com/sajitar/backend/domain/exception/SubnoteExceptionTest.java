package com.sajitar.backend.domain.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Exceções de Subnote")
class SubnoteExceptionTest {

    @Test
    @DisplayName("ausente guarda mapa vazio")
    void notFoundKeepsEmptyContent() {
        assertThat(new SubnoteNotFoundException().content()).isEmpty();
    }

    @Test
    @DisplayName("proibido aponta o id")
    void forbiddenNamesTheId() {
        assertThat(new ForbiddenSubnoteException().content()).containsOnlyKeys("id");
        assertThat(new ForbiddenSubnoteException().content().get("id"))
                .containsExactly(ForbiddenSubnoteException.MESSAGE_KEY);
    }

}
