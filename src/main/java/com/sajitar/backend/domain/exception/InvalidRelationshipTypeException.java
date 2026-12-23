package com.sajitar.backend.domain.exception;

import java.util.List;
import java.util.Map;

import lombok.Getter;
import lombok.experimental.Accessors;

@Getter
@Accessors(fluent = true)
public final class InvalidRelationshipTypeException extends DomainException {

    public static final String NOT_FOUND_KEY = "validation.relationship.type.not-found";

    public static final String REJECTED_KEY = "validation.relationship.type.rejected";

    private final String field;

    private final String messageKey;

    private final String rejectedValue;

    private InvalidRelationshipTypeException(
            final String field,
            final String messageKey,
            final String rejectedValue) {
        super(Map.of(field, List.of(messageKey)));
        this.field = field;
        this.messageKey = messageKey;
        this.rejectedValue = rejectedValue;
    }

    public static InvalidRelationshipTypeException unknown(final String rejectedValue) {
        return unknown("type", rejectedValue);
    }

    public static InvalidRelationshipTypeException unknown(final String field, final String rejectedValue) {
        return new InvalidRelationshipTypeException(field, NOT_FOUND_KEY, rejectedValue);
    }

    public static InvalidRelationshipTypeException rejected(final String rejectedValue) {
        return new InvalidRelationshipTypeException("type", REJECTED_KEY, rejectedValue);
    }

}
