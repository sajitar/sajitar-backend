package com.sajitar.backend.domain.exception;

import java.util.List;
import java.util.Map;

public final class ForbiddenNoteProfileException extends DomainException {

    public static final String MESSAGE_KEY = "validation.note.profile.forbidden";

    public ForbiddenNoteProfileException() {
        super(Map.of("profileId", List.of(MESSAGE_KEY)));
    }

}
