package com.sajitar.backend.domain.exception;

import java.util.List;
import java.util.Map;

public final class ForbiddenRelationshipBlockException extends DomainException {

    public static final String MESSAGE_KEY = "validation.relationship.target.blocked";

    public ForbiddenRelationshipBlockException() {
        super(Map.of("targetId", List.of(MESSAGE_KEY)));
    }

}
