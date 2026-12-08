package com.sajitar.backend.domain.exception;

import java.util.List;
import java.util.Map;

public final class InvalidProfileSearchException extends DomainException {

    public InvalidProfileSearchException(final Map<String, List<String>> content) {
        super(content);
    }

}
