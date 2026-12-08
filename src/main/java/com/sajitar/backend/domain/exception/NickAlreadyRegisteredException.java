package com.sajitar.backend.domain.exception;

import java.util.List;
import java.util.Map;

public final class NickAlreadyRegisteredException extends DomainException {

    public static final String MESSAGE_KEY = "validation.nick.already-registered";

    public NickAlreadyRegisteredException() {
        super(Map.of("nick", List.of(MESSAGE_KEY)));
    }

}
