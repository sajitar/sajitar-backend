package com.sajitar.backend.adapter.in.web.contract.relationship;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.sajitar.backend.adapter.in.web.PatchValueDeserializer;
import com.sajitar.backend.application.command.PatchValue;
import com.sajitar.backend.application.command.relationship.PatchRelationshipCommand;

import io.swagger.v3.oas.annotations.media.Schema;
import tools.jackson.databind.annotation.JsonDeserialize;

@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(name = "PatchRelationshipRequest", description = "Corpo da atualização de type. A origem grava BLOCKED. O alvo grava ACCEPTED. Outro type, type nulo ou type omitido responde 400.")
public record PatchRelationshipRequest(
        @Schema(description = "Tipo pedido. A origem só grava BLOCKED. O alvo só grava ACCEPTED.", example = "ACCEPTED")
        @JsonDeserialize(using = PatchValueDeserializer.class)
        PatchValue<String> type) {

    public PatchRelationshipCommand toCommand(final UUID originId, final UUID targetId) {
        return new PatchRelationshipCommand(originId, targetId, type);
    }

}
