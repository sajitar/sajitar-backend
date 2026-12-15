package com.sajitar.backend.domain.exception;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class UnverifiedRelationshipException extends DomainException {

    public static final String MESSAGE_KEY = "validation.relationship.unverified";

    private UnverifiedRelationshipException(final Map<String, List<String>> content) {
        super(content);
    }

    public static UnverifiedRelationshipException of(final boolean origin, final boolean target) {
        final var content = new LinkedHashMap<String, List<String>>();
        if (origin) {
            content.put("originId", List.of(MESSAGE_KEY));
        }
        if (target) {
            content.put("targetId", List.of(MESSAGE_KEY));
        }
        return new UnverifiedRelationshipException(content);
    }

}
