package com.sajitar.backend.adapter.in.web.contract.relationship;

import java.util.List;
import java.util.UUID;

import com.sajitar.backend.application.page.Page;
import com.sajitar.backend.domain.model.relationship.Relationship;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "RelationshipPage", description = "Página de vínculos com metadados de paginação por cursor.")
public record RelationshipPageResponse(
        @Schema(description = "Itens da página atual")
        List<RelationshipResponse> content,
        @Schema(description = "Quantidade de itens antes do primeiro elemento na ordenação oposta")
        long precedingElements,
        @Schema(description = "Quantidade de itens após o último elemento da página")
        long followingElements,
        @Schema(description = "Indica se a ordenação é descendente")
        boolean reverse) {

    public static RelationshipPageResponse from(
            final Page<Relationship> page, final UUID viewerId, final boolean master) {
        return new RelationshipPageResponse(
                page.content().stream()
                        .map(relationship -> RelationshipResponse.from(relationship, viewerId, master))
                        .toList(),
                page.precedingElements(),
                page.followingElements(),
                page.reverse());
    }

}
