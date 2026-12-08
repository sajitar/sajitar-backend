package com.sajitar.backend.adapter.in.web.contract.profile;

import java.time.LocalDate;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.sajitar.backend.domain.model.profile.Profile;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "ProfileDetails", description = "Detalhes completos de um perfil, incluindo campos sensíveis de leitura.")
public record ProfileDetailsResponse(
        @Schema(description = "Identificador único do perfil", example = "550e8400-e29b-41d4-a716-446655440000")
        UUID id,
        @Schema(description = "Tipo do perfil", example = "READER")
        Profile.Type type,
        @Schema(description = "Nome do perfil", example = "Maria Silva")
        String name,
        @Schema(description = "Nick único do perfil", example = "maria.silva")
        String nick,
        @Schema(description = "Descrição do perfil", example = "Uma pessoa criativa e dedicada.")
        String description,
        @Schema(description = "Data de nascimento", example = "1988-01-10")
        LocalDate birthday,
        @Schema(description = "Endereço de e-mail", example = "maria@example.com")
        String email,
        @Schema(description = "Quando true, o sessions por e-mail e senha exige o código de SESSIONS. MASTER não aceita false.", example = "false")
        boolean twoFactor,
        @Schema(description = "Id do termo aceito. Omitido quando o perfil ainda não aceitou um termo.", example = "019c6000-a111-7000-8000-aaaaaaaaaaaa")
        @JsonInclude(JsonInclude.Include.NON_NULL)
        UUID termId) {

    public static ProfileDetailsResponse from(final Profile profile) {
        return new ProfileDetailsResponse(
                profile.id(),
                profile.type(),
                profile.name(),
                profile.nick(),
                profile.description(),
                profile.birthday(),
                profile.email(),
                profile.twoFactor(),
                profile.termId());
    }

}
