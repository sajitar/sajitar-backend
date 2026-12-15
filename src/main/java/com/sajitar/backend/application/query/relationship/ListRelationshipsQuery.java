package com.sajitar.backend.application.query.relationship;

import java.util.UUID;

import com.sajitar.backend.domain.model.relationship.Relationship;
import com.sajitar.backend.domain.port.relationship.RelationshipPageCriteria;
import com.sajitar.backend.domain.validation.Limit;
import com.sajitar.backend.domain.validation.relationship.RequiresRelationshipEnd;

import jakarta.validation.constraints.NotNull;

@RequiresRelationshipEnd
public record ListRelationshipsQuery(
        UUID originId,
        UUID targetId,
        Relationship.Type type,
        UUID cursor,
        @Limit Integer limit,
        @NotNull(message = "{validation.not-null}") Boolean reverse,
        @NotNull(message = "{validation.not-null}") UUID viewerId) implements RequiresRelationshipEnd.Ends {

    public boolean hasCursor() {
        return cursor != null;
    }

    public boolean byOrigin() {
        return originId != null;
    }

    public RelationshipPageCriteria toCriteria(final boolean master) {
        return new RelationshipPageCriteria(originId, targetId, type, cursor, limit, reverse, viewerId, master);
    }

}
