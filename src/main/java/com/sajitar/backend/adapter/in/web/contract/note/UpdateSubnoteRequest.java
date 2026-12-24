package com.sajitar.backend.adapter.in.web.contract.note;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.sajitar.backend.adapter.in.web.ScalarAsStringDeserializer;
import com.sajitar.backend.application.command.note.UpdateSubnoteCommand;
import com.sajitar.backend.domain.model.note.Note;
import com.sajitar.backend.domain.validation.note.Content;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import tools.jackson.databind.annotation.JsonDeserialize;

@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(
        name = "UpdateSubnoteRequest",
        description = "Substituição de type e content. O identificador não é aceito no corpo. noteId e edited extras são ignorados.")
public record UpdateSubnoteRequest(
        @Schema(description = "Tipo da subnota", example = "PUBLIC")
        @JsonDeserialize(using = ScalarAsStringDeserializer.class)
        @NotNull(message = "{validation.not-null}")
        String type,
        @Schema(description = "Texto da subnota (obrigatório, até 1000 caracteres)", example = "Texto atualizado.")
        @Content
        String content) {

    public UpdateSubnoteCommand toCommand(final UUID id) {
        return new UpdateSubnoteCommand(id, Note.Type.parse(type), content);
    }

}
