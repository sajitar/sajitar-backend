package com.sajitar.backend.domain.exception;

import java.util.List;
import java.util.Map;

public final class ForbiddenSubnoteException extends DomainException {

    public static final String MESSAGE_KEY = "validation.subnote.id.forbidden";

    public ForbiddenSubnoteException() {
        super(Map.of("id", List.of(MESSAGE_KEY)));
    }

}
