package com.sajitar.backend.adapter.in.web.controller.token;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import com.sajitar.backend.adapter.in.web.contract.token.SessionsEmailVerificationRequest;
import com.sajitar.backend.adapter.in.web.contract.token.SessionsRefreshRequest;
import com.sajitar.backend.adapter.in.web.contract.token.SessionsRequest;
import com.sajitar.backend.adapter.in.web.contract.token.SessionsResponse;
import com.sajitar.backend.adapter.in.web.contract.token.SessionsSignOutRequest;
import com.sajitar.backend.adapter.in.web.contract.token.SessionsTwoFactorRequest;
import com.sajitar.backend.adapter.in.web.contract.token.TokenApi;
import com.sajitar.backend.adapter.in.web.contract.token.TokenResponse;
import com.sajitar.backend.application.query.token.ListSessionsQuery;
import com.sajitar.backend.application.usecase.token.ListSessionsUseCase;
import com.sajitar.backend.application.usecase.token.RefreshTokenUseCase;
import com.sajitar.backend.application.usecase.token.RequestSessionsCodeUseCase;
import com.sajitar.backend.application.usecase.token.ResendVerifyEmailUseCase;
import com.sajitar.backend.application.usecase.token.SessionsTokenUseCase;
import com.sajitar.backend.application.usecase.token.SignOutTokenUseCase;
import com.sajitar.backend.domain.model.token.Session;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@RestController
public class TokenController implements TokenApi {

    private final SessionsTokenUseCase signInToken;

    private final RefreshTokenUseCase refreshToken;

    private final ResendVerifyEmailUseCase resendVerifyEmail;

    private final RequestSessionsCodeUseCase requestSignInCode;

    private final ListSessionsUseCase listSessions;

    private final SignOutTokenUseCase signOutToken;

    private final RequestOrigins origins;

    @Override
    public ResponseEntity<TokenResponse> postSessions(final SessionsRequest request, final HttpServletRequest http) {
        return ResponseEntity.ok(TokenResponse.from(
                signInToken.execute(request.toCommand(origins.address(http), origins.client(http)))));
    }

    @Override
    public ResponseEntity<Void> postSessionsEmailVerification(
            final SessionsEmailVerificationRequest request,
            final HttpServletRequest http) {
        resendVerifyEmail.execute(request.toCommand(origins.address(http)));
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<Void> postSessionsTwoFactor(
            final SessionsTwoFactorRequest request,
            final HttpServletRequest http) {
        requestSignInCode.execute(request.toCommand(origins.address(http)));
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<TokenResponse> postSessionsRefresh(
            final SessionsRefreshRequest request,
            final HttpServletRequest http) {
        return ResponseEntity.ok(TokenResponse.from(
                refreshToken.execute(request.toCommand(origins.address(http), origins.client(http)))));
    }

    @Override
    public ResponseEntity<SessionsResponse> getSessions(final Session session) {
        final var sessions = listSessions.execute(new ListSessionsQuery(session.profileId()));
        return ResponseEntity.ok(SessionsResponse.from(sessions, session.id()));
    }

    @Override
    public ResponseEntity<Void> postSessionsSignOut(
            final Session session,
            final SessionsSignOutRequest request,
            final HttpServletRequest http) {
        signOutToken.execute(request.toCommand(session.profileId(), session.id(), origins.address(http)));
        return ResponseEntity.noContent().build();
    }

}
