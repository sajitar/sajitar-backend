package com.sajitar.backend.domain.exception;

import java.util.Map;

public final class DuplicateRelationshipException extends DomainException {

    public DuplicateRelationshipException() {
        super(Map.of());
    }

}
