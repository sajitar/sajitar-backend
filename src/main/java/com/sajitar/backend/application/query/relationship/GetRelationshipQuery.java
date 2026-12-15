package com.sajitar.backend.application.query.relationship;

import java.util.UUID;

import com.sajitar.backend.domain.model.relationship.Relationship;

import jakarta.validation.constraints.NotNull;

public record GetRelationshipQuery(
        @NotNull(message = "{validation.not-null}") UUID originId,
        @NotNull(message = "{validation.not-null}") UUID targetId,
        Relationship.Type type,
        @NotNull(message = "{validation.not-null}") UUID viewerId) {

}
