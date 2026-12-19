package com.sajitar.backend.application.usecase.token;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.sajitar.backend.application.Constraints;
import com.sajitar.backend.application.command.token.RefreshTokenCommand;
import com.sajitar.backend.domain.exception.EmailNotVerifiedException;
import com.sajitar.backend.domain.exception.InvalidRefreshTokenException;
import com.sajitar.backend.domain.exception.TooManyAttemptsException;
import com.sajitar.backend.domain.model.checker.Checker;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.model.token.AttemptScope;
import com.sajitar.backend.domain.model.token.Client;
import com.sajitar.backend.domain.model.token.IssuedSession;
import com.sajitar.backend.domain.model.token.Session;
import com.sajitar.backend.domain.port.checker.CheckerRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.term.TermRepository;
import com.sajitar.backend.domain.port.token.AttemptLimiter;
import com.sajitar.backend.domain.port.token.RefreshTokenDecoder;
import com.sajitar.backend.domain.port.token.RotationCommand;
import com.sajitar.backend.domain.port.token.RotationOutcome;
import com.sajitar.backend.domain.port.token.SessionStore;
import com.sajitar.backend.domain.port.token.TokenIssuer;

import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RefreshTokenUseCase {

    private final ProfileRepository profiles;

    private final TermRepository terms;

    private final CheckerRepository checkers;

    private final RefreshTokenDecoder refreshTokens;

    private final TokenIssuer tokens;

    private final SessionStore sessions;

    private final AttemptLimiter attempts;

    private final Clock clock;

    private final Validator validator;

    public IssuedSession execute(final RefreshTokenCommand command) {
        Constraints.requireValid(validator, command);
        attempts.register(AttemptScope.REFRESH, command.address())
                .ifPresent(retryAfter -> {
                    throw TooManyAttemptsException.forRefreshToken(retryAfter);
                });
        final var refreshId = refreshTokens.refreshId(command.refreshToken());
        final var claimedProfileId = refreshTokens.profileId(command.refreshToken());
        return sessions.findActiveRefresh(refreshId)
                .map(session -> rotate(refreshId, session, claimedProfileId, command.client(), command.termId()))
                .orElseGet(() -> consumed(refreshId, claimedProfileId));
    }

    private IssuedSession rotate(
            final UUID refreshId,
            final Session session,
            final Optional<UUID> claimedProfileId,
            final Client client,
            final String rawTermId) {
        requireMatchingProfile(claimedProfileId, session.profileId());
        final var profile = profiles.findById(session.profileId()).orElseThrow(InvalidRefreshTokenException::new);
        if (checkers.findByProfileIdAndType(profile.id(), Checker.Type.VERIFY_EMAIL).isPresent()) {
            throw new EmailNotVerifiedException();
        }
        final var decision = acceptTerm(profile, rawTermId);
        final var now = clock.instant();
        final var access = tokens.issueAccess(now, session.profileId());
        final var refresh = tokens.issueRefresh(now, session.bornAt(), session.profileId());
        if (refresh.isExpired()) {
            throw new InvalidRefreshTokenException();
        }
        final var command = new RotationCommand(refreshId, session, access.claims(), refresh.claims(), client);
        return switch (sessions.rotate(command)) {
            case RotationOutcome.Rotated _ -> {
                if (decision.persist()) {
                    profiles.save(profile.withTermId(decision.termId()));
                }
                yield new IssuedSession(session.id(), access, refresh);
            }
            case RotationOutcome.Replayed replayed -> reissue(replayed);
            case RotationOutcome.Invalid _ -> throw new InvalidRefreshTokenException();
        };
    }

    private TermAcceptance.Decision acceptTerm(final Profile profile, final String raw) {
        final var currentId = profile.type().includes(Profile.Type.MASTER)
                ? Optional.<UUID>empty()
                : terms.findCurrentId();
        return TermAcceptance.resolve(profile, raw, currentId, validator);
    }

    /**
     * Refresh sem registro vigente: dentro da graça reemite o mesmo par sucessor;
     * fora dela o próprio store apaga a sessão e o retry vira 401.
     */
    private IssuedSession consumed(final UUID refreshId, final Optional<UUID> claimedProfileId) {
        return switch (sessions.replay(refreshId)) {
            case RotationOutcome.Replayed replayed -> {
                requireMatchingProfile(claimedProfileId, replayed.access().profileId());
                yield reissue(replayed);
            }
            default -> throw new InvalidRefreshTokenException();
        };
    }

    private IssuedSession reissue(final RotationOutcome.Replayed replayed) {
        return new IssuedSession(
                replayed.sessionId(),
                tokens.reissue(replayed.access()),
                tokens.reissue(replayed.refresh()));
    }

    private static void requireMatchingProfile(final Optional<UUID> claimed, final UUID expected) {
        if (claimed.isEmpty() || !claimed.get().equals(expected)) {
            throw new InvalidRefreshTokenException();
        }
    }

}
