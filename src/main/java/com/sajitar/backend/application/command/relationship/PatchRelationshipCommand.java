package com.sajitar.backend.application.command.relationship;

import java.util.UUID;

import com.sajitar.backend.application.command.PatchValue;
import com.sajitar.backend.domain.exception.InvalidRelationshipTypeException;
import com.sajitar.backend.domain.model.relationship.Relationship;

import jakarta.validation.constraints.NotNull;

public record PatchRelationshipCommand(
        @NotNull(message = "{validation.not-null}") UUID originId,
        @NotNull(message = "{validation.not-null}") UUID targetId,
        PatchValue<String> type) {

    public PatchRelationshipCommand {
        type = type == null ? PatchValue.absent() : type;
    }

    public Relationship.Type requestedType() {
        if (!type.isPresent()) {
            throw InvalidRelationshipTypeException.unknown("null");
        }
        final var raw = type.orElse(null);
        if (raw == null) {
            throw InvalidRelationshipTypeException.unknown("null");
        }
        return Relationship.Type.parse(raw);
    }

}
