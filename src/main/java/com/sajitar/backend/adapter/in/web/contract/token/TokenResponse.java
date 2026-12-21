package com.sajitar.backend.adapter.in.web.contract.token;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.sajitar.backend.domain.model.token.IssuedSession;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "TokenResponse", description = "Tokens emitidos para uma sessão. O refresh é omitido quando a sessão tem apenas access.")
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TokenResponse(
        @Schema(description = "Access token JWT")
        Access access,
        @Schema(description = "Refresh token JWT")
        Refresh refresh) {

    @Schema(name = "TokenResponseAccess", description = "Compacto JWT do access.")
    public record Access(
            @Schema(description = "Access token JWT", example = "eyJhbGciOiJIUzI1NiJ9...")
            String bearer) {
    }

    @Schema(name = "TokenResponseRefresh", description = "Compacto JWT do refresh.")
    public record Refresh(
            @Schema(description = "Refresh token JWT", example = "eyJhbGciOiJIUzI1NiJ9...")
            String bearer) {
    }

    public static TokenResponse from(final IssuedSession session) {
        final var access = new Access(session.access().value());
        if (!session.hasRefresh()) {
            return new TokenResponse(access, null);
        }
        return new TokenResponse(access, new Refresh(session.refresh().value()));
    }

}
