package com.sajitar.backend.adapter.in.web.contract.note;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.sajitar.backend.domain.model.note.Note;

import io.swagger.v3.oas.annotations.media.Schema;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(name = "Note", description = "Nota visível ao perfil da sessão. Quem inclui MASTER recebe hide. Quem não inclui MASTER omite hide. edited fica presente para todo viewer que vê a linha.")
public record NoteResponse(
        @Schema(description = "Identificador único da nota", example = "019c3000-a111-7000-8000-111111111111")
        UUID id,
        @Schema(description = "Identificador do perfil associado", example = "01989bad-6161-7000-0ae9-f440b10578ec")
        UUID profileId,
        @Schema(description = "Tipo da nota", example = "PUBLIC")
        Note.Type type,
        @Schema(description = "Texto da nota", example = "Alice public one")
        String content,
        @Schema(description = "Marca da edição real", example = "false")
        boolean edited,
        @Schema(description = "Ocultação sistêmica. Presente só para quem inclui MASTER.", example = "false")
        Boolean hide) {

    public static NoteResponse from(final Note note, final boolean master) {
        return new NoteResponse(
                note.id(),
                note.profileId(),
                note.type(),
                note.content(),
                note.edited(),
                master ? note.hide() : null);
    }

}
