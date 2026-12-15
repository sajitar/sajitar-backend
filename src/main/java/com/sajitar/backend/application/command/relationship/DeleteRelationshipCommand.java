package com.sajitar.backend.application.command.relationship;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record DeleteRelationshipCommand(
        @NotNull(message = "{validation.not-null}") UUID originId,
        @NotNull(message = "{validation.not-null}") UUID targetId) {

}
