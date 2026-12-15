package com.sajitar.backend.domain.exception;

import java.util.List;
import java.util.Map;

public final class ForbiddenRelationshipException extends DomainException {

    public static final String ORIGIN_KEY = "validation.relationship.origin.forbidden";

    public static final String ENDS_KEY = "validation.relationship.ends.forbidden";

    private ForbiddenRelationshipException(final Map<String, List<String>> content) {
        super(content);
    }

    public static ForbiddenRelationshipException reader() {
        return new ForbiddenRelationshipException(Map.of("originId", List.of(ORIGIN_KEY)));
    }

    public static ForbiddenRelationshipException notEndpoint() {
        return new ForbiddenRelationshipException(Map.of(
                "originId", List.of(ENDS_KEY),
                "targetId", List.of(ENDS_KEY)));
    }

}
