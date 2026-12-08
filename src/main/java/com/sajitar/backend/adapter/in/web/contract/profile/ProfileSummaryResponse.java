package com.sajitar.backend.adapter.in.web.contract.profile;

import java.util.UUID;

import com.sajitar.backend.domain.model.profile.Profile;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "ProfileSummary", description = "Visão resumida de um perfil na lista e em GET /profiles/{id}.")
public record ProfileSummaryResponse(
        @Schema(description = "Identificador único do perfil", example = "550e8400-e29b-41d4-a716-446655440000")
        UUID id,
        @Schema(description = "Tipo do perfil", example = "READER")
        Profile.Type type,
        @Schema(description = "Nome do perfil", example = "Maria Silva")
        String name,
        @Schema(description = "Nick único do perfil", example = "maria.silva")
        String nick,
        @Schema(description = "Descrição do perfil", example = "Uma pessoa criativa e dedicada.")
        String description) {

    public static ProfileSummaryResponse from(final Profile profile) {
        return new ProfileSummaryResponse(profile.id(), profile.type(), profile.name(), profile.nick(), profile.description());
    }

}
