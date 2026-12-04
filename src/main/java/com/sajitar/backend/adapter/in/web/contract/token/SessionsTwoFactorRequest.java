package com.sajitar.backend.adapter.in.web.contract.token;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.sajitar.backend.application.command.token.RequestSessionsCodeCommand;
import com.sajitar.backend.domain.validation.profile.Email;
import com.sajitar.backend.domain.validation.profile.Password;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "SessionsTwoFactorRequest", description = "Credenciais para pedir o código de SESSIONS.")
@JsonIgnoreProperties(ignoreUnknown = true)
public record SessionsTwoFactorRequest(
        @Schema(description = "Endereço de e-mail do perfil", example = "alice@example.com")
        @Email String email,
        @Schema(description = "Senha em texto plano", example = "senhaSegura1")
        @Password String password) {

    public RequestSessionsCodeCommand toCommand(final String address) {
        return new RequestSessionsCodeCommand(email, password, address);
    }

}
