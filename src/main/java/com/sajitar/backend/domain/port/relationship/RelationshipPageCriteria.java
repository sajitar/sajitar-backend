package com.sajitar.backend.domain.port.relationship;

import java.util.UUID;

import com.sajitar.backend.domain.model.relationship.Relationship;

public record RelationshipPageCriteria(
        UUID originId,
        UUID targetId,
        Relationship.Type type,
        UUID cursor,
        int limit,
        boolean reverse,
        UUID viewerId,
        boolean master) {

    public boolean byOrigin() {
        return originId != null;
    }

    public boolean hasCursor() {
        return cursor != null;
    }

    public boolean hasTypeFilter() {
        return type != null;
    }

    public RelationshipPageCriteria withCursor(final UUID cursor, final boolean reverse) {
        return new RelationshipPageCriteria(originId, targetId, type, cursor, limit, reverse, viewerId, master);
    }

}
