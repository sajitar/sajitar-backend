package com.sajitar.backend.application.usecase.relationship;

import java.util.UUID;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import jakarta.validation.constraints.Null;

import lombok.experimental.UtilityClass;

@UtilityClass
final class RelationshipRejection {

    static ConstraintViolationException sameTarget(final Validator validator, final UUID targetId) {
        return rejection(validator, new SameTarget(targetId));
    }

    static ConstraintViolationException sameEnds(
            final Validator validator, final UUID originId, final UUID targetId) {
        return rejection(validator, new SameEnds(originId, targetId));
    }

    static ConstraintViolationException readerTarget(final Validator validator, final UUID targetId) {
        return rejection(validator, new ReaderTarget(targetId));
    }

    private static ConstraintViolationException rejection(final Validator validator, final Object target) {
        return new ConstraintViolationException(validator.validate(target));
    }

    private record SameTarget(
            @Null(message = "{validation.relationship.same-profile}") UUID targetId) {
    }

    private record SameEnds(
            @Null(message = "{validation.relationship.same-profile}") UUID originId,
            @Null(message = "{validation.relationship.same-profile}") UUID targetId) {
    }

    private record ReaderTarget(
            @Null(message = "{validation.relationship.target.reader}") UUID targetId) {
    }

}
