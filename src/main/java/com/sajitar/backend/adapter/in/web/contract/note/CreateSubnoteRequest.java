package com.sajitar.backend.adapter.in.web.contract.note;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.sajitar.backend.adapter.in.web.ScalarAsStringDeserializer;
import com.sajitar.backend.domain.validation.note.Content;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import tools.jackson.databind.annotation.JsonDeserialize;

@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(name = "CreateSubnoteRequest", description = "Corpo da criação. O identificador é gerado pelo servidor. Só type e content são aceitos. noteId e edited extras são ignorados.")
public record CreateSubnoteRequest(
        @Schema(description = "Tipo da subnota", example = "PUBLIC")
        @JsonDeserialize(using = ScalarAsStringDeserializer.class)
        @NotNull(message = "{validation.not-null}")
        String type,
        @Schema(description = "Texto da subnota (obrigatório, até 1000 caracteres)", example = "Uma subnota pública.")
        @Content
        String content) {

}
