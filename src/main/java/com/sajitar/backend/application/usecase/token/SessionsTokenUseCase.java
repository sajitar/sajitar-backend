package com.sajitar.backend.application.usecase.token;

import java.time.Clock;
import java.time.Duration;
import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sajitar.backend.application.Constraints;
import com.sajitar.backend.application.command.token.SessionsTokenCommand;
import com.sajitar.backend.configuration.ProfilePurgeProperties;
import com.sajitar.backend.domain.exception.EmailNotVerifiedException;
import com.sajitar.backend.domain.exception.InvalidCheckerVerificationException;
import com.sajitar.backend.domain.exception.InvalidCredentialsException;
import com.sajitar.backend.domain.exception.TooManyAttemptsException;
import com.sajitar.backend.domain.exception.TwoFactorRequiredException;
import com.sajitar.backend.domain.model.checker.Checker;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.model.token.AttemptScope;
import com.sajitar.backend.domain.model.token.IssuedSession;
import com.sajitar.backend.domain.model.token.Session;
import com.sajitar.backend.domain.port.PasswordHasher;
import com.sajitar.backend.domain.port.checker.CheckerRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.term.TermRepository;
import com.sajitar.backend.domain.port.token.AttemptLimiter;
import com.sajitar.backend.domain.port.token.SessionStore;
import com.sajitar.backend.domain.port.token.TokenIssuer;
import com.sajitar.backend.domain.validation.checker.Code;

import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SessionsTokenUseCase {

    private final ProfileRepository profiles;

    private final TermRepository terms;

    private final CheckerRepository checkers;

    private final PasswordHasher passwordHasher;

    private final TokenIssuer tokens;

    private final SessionStore sessions;

    private final AttemptLimiter attempts;

    private final Clock clock;

    private final ProfilePurgeProperties properties;

    private final Validator validator;

    @Transactional
    public IssuedSession execute(final SessionsTokenCommand command) {
        Constraints.requireValid(validator, command);
        requireCredentials(command.address(), command.email());
        final var profile = profiles.findByEmail(command.email()).orElse(null);
        if (profile == null || !passwordHasher.matches(command.password(), profile.password())) {
            throw new InvalidCredentialsException();
        }
        final var verifyEmail = checkers.findByProfileIdAndType(profile.id(), Checker.Type.VERIFY_EMAIL);
        if (verifyEmail.isPresent()) {
            consumeVerifyEmail(verifyEmail.get(), command.code());
        } else if (profile.requiresTwoFactor()) {
            consumeSignIn(profile.id(), command.code());
        }
        final var decision = acceptTerm(profile, command.termId());
        final var now = clock.instant();
        final var access = tokens.issueAccess(now, profile.id());
        final var opened = Session.open(profile.id(), access.id(), null);
        final var refresh = command.refresh() ? tokens.issueRefresh(now, opened.bornAt(), profile.id()) : null;
        final var session = refresh == null ? opened : opened.withRefresh(refresh.id());
        sessions.open(session, access.claims(), refresh == null ? null : refresh.claims(), command.client());
        if (decision.persist()) {
            profiles.save(profile.withTermId(decision.termId()));
        }
        return new IssuedSession(session.id(), access, refresh);
    }

    private TermAcceptance.Decision acceptTerm(final Profile profile, final String raw) {
        final var currentId = profile.type().includes(Profile.Type.MASTER)
                ? Optional.<UUID>empty()
                : terms.findCurrentId();
        return TermAcceptance.resolve(profile, raw, currentId, validator);
    }

    private void consumeVerifyEmail(final Checker checker, final String code) {
        if (code == null || code.isBlank()) {
            throw new EmailNotVerifiedException();
        }
        Code.Validation.validate(validator, code);
        if (!checker.code().equals(code)) {
            throw InvalidCheckerVerificationException.forCode();
        }
        checkers.deleteById(checker.id());
    }

    private void consumeSignIn(final UUID profileId, final String code) {
        if (code == null || code.isBlank()) {
            throw new TwoFactorRequiredException();
        }
        Code.Validation.validate(validator, code);
        final var cutoff = clock.instant().minus(Duration.ofMinutes(properties.sessionsMaxAgeMinutes()));
        final var checker = checkers.findByProfileIdAndType(profileId, Checker.Type.SESSIONS)
                .filter(current -> !current.createdBefore(cutoff));
        if (checker.isEmpty() || !checker.get().code().equals(code)) {
            throw InvalidCheckerVerificationException.forCode();
        }
        checkers.deleteById(checker.get().id());
    }

    private void requireCredentials(final String address, final String email) {
        Stream.of(
                attempts.register(AttemptScope.CREDENTIALS, address),
                attempts.register(AttemptScope.CREDENTIALS, email))
                .flatMap(Optional::stream)
                .max(Comparator.naturalOrder())
                .ifPresent(SessionsTokenUseCase::tooMany);
    }

    private static void tooMany(final Duration retryAfter) {
        throw TooManyAttemptsException.forCredentials(retryAfter);
    }

}
