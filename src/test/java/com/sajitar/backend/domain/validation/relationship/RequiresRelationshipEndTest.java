package com.sajitar.backend.domain.validation.relationship;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;

@DisplayName("Anotação @RequiresRelationshipEnd")
class RequiresRelationshipEndTest {

    @Test
    @DisplayName("Valor nulo é válido")
    void nullValueIsValid() {
        assertThat(new RequiresRelationshipEnd.Validator().isValid(null, null)).isTrue();
    }

    @Test
    @DisplayName("Um id basta")
    void oneIdIsValid() {
        try (final var factory = Validation.buildDefaultValidatorFactory()) {
            assertThat(factory.getValidator().validate(new Sample(UUID.randomUUID(), null))).isEmpty();
            assertThat(factory.getValidator().validate(new Sample(null, UUID.randomUUID()))).isEmpty();
        }
    }

    @Test
    @DisplayName("Sem os dois ids aponta originId e targetId")
    void missingBothIdsFailsOnBothFields() {
        try (final var factory = Validation.buildDefaultValidatorFactory()) {
            final var thrown = catchThrowable(() -> {
                final var violations = factory.getValidator().validate(new Sample(null, null));
                if (!violations.isEmpty()) {
                    throw new ConstraintViolationException(violations);
                }
            });

            assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
            assertThat(((ConstraintViolationException) thrown).getConstraintViolations())
                    .extracting(violation -> violation.getPropertyPath().toString())
                    .containsExactlyInAnyOrder("originId", "targetId");
        }
    }

    @RequiresRelationshipEnd
    private record Sample(UUID originId, UUID targetId) implements RequiresRelationshipEnd.Ends {
    }

}
