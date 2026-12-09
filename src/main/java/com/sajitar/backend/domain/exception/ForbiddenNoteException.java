package com.sajitar.backend.domain.exception;

import java.util.List;
import java.util.Map;

public final class ForbiddenNoteException extends DomainException {

    public static final String MESSAGE_KEY = "validation.note.id.forbidden";

    public ForbiddenNoteException() {
        super(Map.of("id", List.of(MESSAGE_KEY)));
    }

}
