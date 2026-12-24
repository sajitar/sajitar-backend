package com.sajitar.backend.adapter.in.web;

import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;
import static org.springframework.http.HttpStatus.TOO_MANY_REQUESTS;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import com.sajitar.backend.domain.exception.DomainException;
import com.sajitar.backend.domain.exception.DuplicateRelationshipException;
import com.sajitar.backend.domain.exception.DuplicateTermTypeException;
import com.sajitar.backend.domain.exception.ForbiddenRelationshipBlockException;
import com.sajitar.backend.domain.exception.ForbiddenRelationshipException;
import com.sajitar.backend.domain.exception.EmailAlreadyRegisteredException;
import com.sajitar.backend.domain.exception.EmailNotVerifiedException;
import com.sajitar.backend.domain.exception.ForbiddenNoteException;
import com.sajitar.backend.domain.exception.ForbiddenSubnoteException;
import com.sajitar.backend.domain.exception.ForbiddenProfileDeletionException;
import com.sajitar.backend.domain.exception.ForbiddenProfileDetailsException;
import com.sajitar.backend.domain.exception.ForbiddenProfileTypeException;
import com.sajitar.backend.domain.exception.ForbiddenProfileUpdateException;
import com.sajitar.backend.domain.exception.ForbiddenProfileVerifiedException;
import com.sajitar.backend.domain.exception.ForbiddenTermException;
import com.sajitar.backend.domain.exception.InvalidCheckerTypeException;
import com.sajitar.backend.domain.exception.InvalidCheckerVerificationException;
import com.sajitar.backend.domain.exception.InvalidCredentialsException;
import com.sajitar.backend.domain.exception.InvalidNoteTypeException;
import com.sajitar.backend.domain.exception.InvalidRelationshipTypeException;
import com.sajitar.backend.domain.exception.InvalidProfileSearchException;
import com.sajitar.backend.domain.exception.InvalidProfileTypeException;
import com.sajitar.backend.domain.exception.NickAlreadyRegisteredException;
import com.sajitar.backend.domain.exception.InvalidRefreshTokenException;
import com.sajitar.backend.domain.exception.InvalidTermDraftException;
import com.sajitar.backend.domain.exception.InvalidTermIdException;
import com.sajitar.backend.domain.exception.InvalidTermLangException;
import com.sajitar.backend.domain.exception.InvalidTermTypeException;
import com.sajitar.backend.domain.exception.MailUnavailableException;
import com.sajitar.backend.domain.exception.NoteNotFoundException;
import com.sajitar.backend.domain.exception.SubnoteNotFoundException;
import com.sajitar.backend.domain.exception.RelationshipNotFoundException;
import com.sajitar.backend.domain.exception.ProfileNotFoundException;
import com.sajitar.backend.domain.exception.ProfileUnavailableException;
import com.sajitar.backend.domain.exception.SessionNotFoundException;
import com.sajitar.backend.domain.exception.SessionStoreUnavailableException;
import com.sajitar.backend.domain.exception.TermNotFoundException;
import com.sajitar.backend.domain.exception.TermRequiredException;
import com.sajitar.backend.domain.exception.TermTypeAbsentException;
import com.sajitar.backend.domain.exception.TooManyAttemptsException;
import com.sajitar.backend.domain.exception.TwoFactorRequiredException;
import com.sajitar.backend.domain.exception.UnverifiedRelationshipException;

import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;

@RestControllerAdvice
@RequiredArgsConstructor
public class WebExceptionHandler {

    static final String TYPE_MISMATCH_KEY = "validation.type.mismatch";

    private final MessageSource messageSource;

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, List<String>>> handle(final ConstraintViolationException exception) {
        final var allErrors = new HashMap<String, List<String>>();
        exception.getConstraintViolations().forEach(violation -> {
            final var propertyPath = violation.getPropertyPath().toString();
            final var propertyName = propertyPath.substring(propertyPath.lastIndexOf('.') + 1);
            allErrors.computeIfAbsent(propertyName, _ -> new LinkedList<>()).add(violation.getMessage());
        });
        return ResponseEntity.badRequest().body(allErrors);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, List<String>>> handle(final MethodArgumentNotValidException exception) {
        final var allErrors = new HashMap<String, List<String>>();
        exception.getBindingResult().getFieldErrors().forEach(error -> {
            allErrors.computeIfAbsent(error.getField(), _ -> new LinkedList<>())
                    .add(error.getDefaultMessage());
        });
        return ResponseEntity.badRequest().body(allErrors);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, List<String>>> handle(final MethodArgumentTypeMismatchException exception) {
        final var fullPropertyType = Optional.ofNullable(exception.getRequiredType()).map(Class::getName).orElse("unknown");
        final var propertyType = fullPropertyType.substring(fullPropertyType.lastIndexOf('.') + 1);
        final var propertyName = exception.getName();
        return ResponseEntity.badRequest()
                .body(Map.of(propertyName, List.of(translate(TYPE_MISMATCH_KEY, propertyType))));
    }

    @ExceptionHandler(DomainException.class)
    public ResponseEntity<Map<String, List<String>>> handle(final DomainException exception) {
        return switch (exception) {
            case EmailAlreadyRegisteredException conflict -> ResponseEntity.status(CONFLICT)
                    .body(translateAll(conflict.content()));
            case NickAlreadyRegisteredException conflict -> ResponseEntity.status(CONFLICT)
                    .body(translateAll(conflict.content()));
            case InvalidProfileSearchException invalid -> ResponseEntity.badRequest()
                    .body(translateAll(invalid.content()));
            case InvalidCredentialsException unauthorized -> ResponseEntity.status(UNAUTHORIZED)
                    .body(translateAll(unauthorized.content()));
            case InvalidTermIdException unauthorized -> ResponseEntity.status(UNAUTHORIZED)
                    .body(translateAll(unauthorized.content()));
            case InvalidCheckerVerificationException unauthorized -> ResponseEntity.status(UNAUTHORIZED)
                    .body(translateAll(unauthorized.content()));
            case InvalidRefreshTokenException unauthorized -> ResponseEntity.status(UNAUTHORIZED)
                    .body(translateAll(unauthorized.content()));
            case EmailNotVerifiedException unverified -> ResponseEntity.status(FORBIDDEN)
                    .body(translateAll(unverified.content()));
            case TermRequiredException required -> ResponseEntity.status(FORBIDDEN)
                    .body(translateAll(required.content()));
            case TwoFactorRequiredException required -> ResponseEntity.status(FORBIDDEN)
                    .body(translateAll(required.content()));
            case ForbiddenProfileTypeException forbidden -> ResponseEntity.status(FORBIDDEN)
                    .body(translateAll(forbidden.content()));
            case ForbiddenProfileVerifiedException forbidden -> ResponseEntity.status(FORBIDDEN)
                    .body(translateAll(forbidden.content()));
            case ForbiddenProfileDetailsException forbidden -> ResponseEntity.status(FORBIDDEN)
                    .body(translateAll(forbidden.content()));
            case ForbiddenProfileDeletionException forbidden -> ResponseEntity.status(FORBIDDEN)
                    .body(translateAll(forbidden.content()));
            case ForbiddenProfileUpdateException forbidden -> ResponseEntity.status(FORBIDDEN)
                    .body(translateAll(forbidden.content()));
            case InvalidCheckerTypeException invalid -> ResponseEntity.badRequest()
                    .body(Map.of("type", List.of(translate(InvalidCheckerTypeException.MESSAGE_KEY, invalid.rejectedValue()))));
            case InvalidProfileTypeException invalid -> ResponseEntity.badRequest()
                    .body(Map.of(invalid.field(), List.of(translate(InvalidProfileTypeException.MESSAGE_KEY, invalid.rejectedValue()))));
            case InvalidNoteTypeException invalid -> ResponseEntity.badRequest()
                    .body(Map.of("type", List.of(translate(InvalidNoteTypeException.MESSAGE_KEY, invalid.rejectedValue()))));
            case ProfileUnavailableException unavailable -> ResponseEntity.status(NOT_FOUND)
                    .body(translateAll(unavailable.content()));
            case SessionStoreUnavailableException _ -> ResponseEntity.status(SERVICE_UNAVAILABLE).build();
            case MailUnavailableException _ -> ResponseEntity.status(SERVICE_UNAVAILABLE).build();
            case TooManyAttemptsException limited -> ResponseEntity.status(TOO_MANY_REQUESTS)
                    .header(HttpHeaders.RETRY_AFTER, Long.toString(limited.retryAfterSeconds()))
                    .body(translateAll(limited.content()));
            case ProfileNotFoundException _ -> ResponseEntity.notFound().build();
            case SessionNotFoundException _ -> ResponseEntity.notFound().build();
            case NoteNotFoundException _ -> ResponseEntity.notFound().build();
            case SubnoteNotFoundException _ -> ResponseEntity.notFound().build();
            case RelationshipNotFoundException _ -> ResponseEntity.notFound().build();
            case DuplicateRelationshipException _ -> ResponseEntity.status(CONFLICT).build();
            case InvalidRelationshipTypeException invalid -> ResponseEntity.badRequest()
                    .body(Map.of(invalid.field(), List.of(translate(invalid.messageKey(), invalid.rejectedValue()))));
            case UnverifiedRelationshipException unverified -> ResponseEntity.badRequest()
                    .body(translateAll(unverified.content()));
            case ForbiddenRelationshipException forbidden -> ResponseEntity.status(FORBIDDEN)
                    .body(translateAll(forbidden.content()));
            case ForbiddenRelationshipBlockException forbidden -> ResponseEntity.status(FORBIDDEN)
                    .body(translateAll(forbidden.content()));
            case ForbiddenNoteException forbidden -> ResponseEntity.status(FORBIDDEN)
                    .body(translateAll(forbidden.content()));
            case ForbiddenSubnoteException forbidden -> ResponseEntity.status(FORBIDDEN)
                    .body(translateAll(forbidden.content()));
            case ForbiddenTermException forbidden -> ResponseEntity.status(FORBIDDEN)
                    .body(translateAll(forbidden.content()));
            case InvalidTermTypeException invalid -> ResponseEntity.badRequest()
                    .body(Map.of("type", List.of(translate(InvalidTermTypeException.MESSAGE_KEY, invalid.rejectedValue()))));
            case InvalidTermLangException invalid -> ResponseEntity.badRequest()
                    .body(Map.of("lang", List.of(translate(InvalidTermLangException.MESSAGE_KEY, invalid.rejectedValue()))));
            case TermTypeAbsentException absent -> ResponseEntity.badRequest()
                    .body(translateAll(absent.content()));
            case InvalidTermDraftException draft -> ResponseEntity.badRequest()
                    .body(translateAll(draft.content()));
            case DuplicateTermTypeException _ -> ResponseEntity.status(CONFLICT).build();
            case TermNotFoundException _ -> ResponseEntity.notFound().build();
        };
    }

    private Map<String, List<String>> translateAll(final Map<String, List<String>> content) {
        final var body = new HashMap<String, List<String>>();
        content.forEach((field, keys) -> body.put(field, keys.stream().map(this::translate).toList()));
        return body;
    }

    private String translate(final String key, final Object... args) {
        return messageSource.getMessage(key, args, LocaleContextHolder.getLocale());
    }

}
