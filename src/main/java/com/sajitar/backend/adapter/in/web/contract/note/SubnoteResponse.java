package com.sajitar.backend.adapter.in.web.contract.note;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.sajitar.backend.domain.model.note.Note;

import io.swagger.v3.oas.annotations.media.Schema;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(name = "Subnote", description = "Subnota visível ao perfil da sessão. Quem inclui MASTER recebe hide. Quem não inclui MASTER omite hide. edited fica presente para todo viewer que vê a linha.")
public record SubnoteResponse(
        @Schema(description = "Identificador único da subnota", example = "019c3000-a211-7000-8000-aaaaaaaaaaaa")
        UUID id,
        @Schema(description = "Identificador do perfil autor da subnota", example = "01989bad-6161-7000-0ae9-f440b10578ec")
        UUID profileId,
        @Schema(description = "Identificador da nota raiz", example = "019c3000-a111-7000-8000-111111111111")
        UUID noteId,
        @Schema(description = "Tipo da subnota", example = "PUBLIC")
        Note.Type type,
        @Schema(description = "Texto da subnota", example = "Alice subnote on public one")
        String content,
        @Schema(description = "Marca da edição real", example = "false")
        boolean edited,
        @Schema(description = "Ocultação sistêmica. Presente só para quem inclui MASTER.", example = "false")
        Boolean hide) {

    public static SubnoteResponse from(final Note note, final boolean master) {
        return new SubnoteResponse(
                note.id(),
                note.profileId(),
                note.noteId(),
                note.type(),
                note.content(),
                note.edited(),
                master ? note.hide() : null);
    }

}
