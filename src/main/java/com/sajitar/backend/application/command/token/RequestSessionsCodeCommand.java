package com.sajitar.backend.application.command.token;

import com.sajitar.backend.domain.validation.profile.Email;
import com.sajitar.backend.domain.validation.profile.Password;

public record RequestSessionsCodeCommand(
        @Email String email,
        @Password String password,
        String address) {

}
