package com.sajitar.backend.adapter.in.web.contract.relationship;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.sajitar.backend.domain.model.relationship.Relationship;

import io.swagger.v3.oas.annotations.media.Schema;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(name = "Relationship", description = "Vínculo direcionado. MASTER recebe type e hide. O extremo visível recebe type. Terceiro que vê ACCEPTED com hide falso recebe só os ids.")
public record RelationshipResponse(
        @Schema(description = "Perfil origem", example = "0198d979-b161-7000-58c8-f0adba7416cd")
        UUID originId,
        @Schema(description = "Perfil alvo", example = "0198dea0-0d61-7000-5742-4ff23951c1c6")
        UUID targetId,
        @Schema(description = "Tipo visível para MASTER e para o extremo", example = "PENDING")
        Relationship.Type type,
        @Schema(description = "Ocultação sistêmica. Presente só para MASTER.", example = "false")
        Boolean hide) {

    public static RelationshipResponse from(
            final Relationship relationship, final UUID viewerId, final boolean master) {
        if (master) {
            return new RelationshipResponse(
                    relationship.originId(), relationship.targetId(), relationship.type(), relationship.hide());
        }
        if (viewerId.equals(relationship.originId()) || viewerId.equals(relationship.targetId())) {
            return new RelationshipResponse(relationship.originId(), relationship.targetId(), relationship.type(), null);
        }
        return new RelationshipResponse(relationship.originId(), relationship.targetId(), null, null);
    }

}
