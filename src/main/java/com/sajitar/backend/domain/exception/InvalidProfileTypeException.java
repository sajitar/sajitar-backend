package com.sajitar.backend.domain.exception;

import java.util.List;
import java.util.Map;

import lombok.Getter;
import lombok.experimental.Accessors;

@Getter
@Accessors(fluent = true)
public final class InvalidProfileTypeException extends DomainException {

    public static final String MESSAGE_KEY = "validation.profile.type.not-found";

    private final String field;

    private final String rejectedValue;

    public InvalidProfileTypeException(final String rejectedValue) {
        this("type", rejectedValue);
    }

    public InvalidProfileTypeException(final String field, final String rejectedValue) {
        super(Map.of(field, List.of(MESSAGE_KEY)));
        this.field = field;
        this.rejectedValue = rejectedValue;
    }

}
