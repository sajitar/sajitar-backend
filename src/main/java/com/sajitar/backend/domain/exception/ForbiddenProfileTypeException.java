package com.sajitar.backend.domain.exception;

import java.util.List;
import java.util.Map;

public final class ForbiddenProfileTypeException extends DomainException {

    public static final String MESSAGE_KEY = "validation.profile.type.forbidden";

    public ForbiddenProfileTypeException() {
        this("type");
    }

    public ForbiddenProfileTypeException(final String field) {
        super(Map.of(field, List.of(MESSAGE_KEY)));
    }

}
