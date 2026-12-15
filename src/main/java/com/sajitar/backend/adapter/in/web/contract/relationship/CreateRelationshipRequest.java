package com.sajitar.backend.adapter.in.web.contract.relationship;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.sajitar.backend.adapter.in.web.PatchValueDeserializer;
import com.sajitar.backend.application.command.PatchValue;
import com.sajitar.backend.application.command.relationship.CreateRelationshipCommand;

import io.swagger.v3.oas.annotations.media.Schema;
import tools.jackson.databind.annotation.JsonDeserialize;

@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(name = "CreateRelationshipRequest", description = "Corpo da criação. Só type é aceito. Omitido, PENDING, ACCEPTED ou outro valor diferente de BLOCKED grava PENDING. BLOCKED grava BLOCKED. type nulo responde 400.")
public record CreateRelationshipRequest(
        @Schema(description = "Tipo pedido. Omitir grava PENDING. BLOCKED grava BLOCKED. null responde 400.", example = "PENDING")
        @JsonDeserialize(using = PatchValueDeserializer.class)
        PatchValue<String> type) {

    public CreateRelationshipCommand toCommand(final UUID targetId) {
        return new CreateRelationshipCommand(targetId, type);
    }

}
