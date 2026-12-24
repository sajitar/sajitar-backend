package com.sajitar.backend.domain.exception;

import java.util.List;
import java.util.Map;

import lombok.Getter;
import lombok.experimental.Accessors;

@Getter
@Accessors(fluent = true)
public abstract sealed class DomainException extends RuntimeException
        permits EmailAlreadyRegisteredException, NickAlreadyRegisteredException,
        InvalidProfileSearchException, ProfileNotFoundException,
        ProfileUnavailableException, InvalidCheckerTypeException, InvalidProfileTypeException,
        ForbiddenProfileTypeException, ForbiddenProfileVerifiedException, ForbiddenProfileDetailsException,
        ForbiddenProfileDeletionException, ForbiddenProfileUpdateException,
        NoteNotFoundException, ForbiddenNoteException,
        SubnoteNotFoundException, ForbiddenSubnoteException,
        InvalidNoteTypeException, RelationshipNotFoundException, InvalidRelationshipTypeException,
        DuplicateRelationshipException, UnverifiedRelationshipException, ForbiddenRelationshipException,
        ForbiddenRelationshipBlockException, InvalidCredentialsException, EmailNotVerifiedException,
        InvalidCheckerVerificationException,
        InvalidRefreshTokenException, SessionNotFoundException, SessionStoreUnavailableException,
        MailUnavailableException, TooManyAttemptsException, TwoFactorRequiredException,
        TermNotFoundException, DuplicateTermTypeException, ForbiddenTermException, InvalidTermTypeException,
        TermTypeAbsentException, InvalidTermLangException, InvalidTermDraftException,
        TermRequiredException, InvalidTermIdException {

    private final Map<String, List<String>> content;

    protected DomainException(final Map<String, List<String>> content) {
        this.content = Map.copyOf(content);
    }

}
