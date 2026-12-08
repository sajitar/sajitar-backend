package com.sajitar.backend.application.query.profile;

import java.util.UUID;

import com.sajitar.backend.domain.validation.profile.Nick;

import jakarta.validation.constraints.NotNull;

public record NickCursor(
        @Nick String lastSeenNick,
        @NotNull UUID lastSeenId) {

}
