package com.sajitar.backend.application.usecase.token;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.sajitar.backend.application.command.token.SessionsTokenCommand;
import com.sajitar.backend.configuration.ProfilePurgeProperties;
import com.sajitar.backend.domain.exception.EmailNotVerifiedException;
import com.sajitar.backend.domain.exception.InvalidCheckerVerificationException;
import com.sajitar.backend.domain.exception.InvalidCredentialsException;
import com.sajitar.backend.domain.exception.InvalidTermIdException;
import com.sajitar.backend.domain.exception.TermRequiredException;
import com.sajitar.backend.domain.exception.TooManyAttemptsException;
import com.sajitar.backend.domain.exception.TwoFactorRequiredException;
import com.sajitar.backend.domain.model.checker.Checker;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.model.token.AttemptScope;
import com.sajitar.backend.domain.model.token.Session;
import com.sajitar.backend.domain.port.PasswordHasher;
import com.sajitar.backend.domain.port.checker.CheckerRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.term.TermRepository;
import com.sajitar.backend.domain.port.token.AttemptLimiter;
import com.sajitar.backend.domain.port.token.SessionStore;
import com.sajitar.backend.domain.port.token.TokenIssuer;
import com.sajitar.backend.domain.validation.Limit;
import com.sajitar.backend.domain.validation.profile.Birthday;

import jakarta.validation.ConstraintViolationException;

@ExtendWith(MockitoExtension.class)
@DisplayName("SessionsTokenUseCase")
class SessionsTokenUseCaseTest {

    @Mock
    private ProfileRepository profiles;

    @Mock
    private TermRepository terms;

    @Mock
    private CheckerRepository checkers;

    @Mock
    private PasswordHasher passwordHasher;

    @Mock
    private TokenIssuer tokens;

    @Mock
    private SessionStore sessions;

    @Mock
    private AttemptLimiter attempts;

    private SessionsTokenUseCase useCase;

    @BeforeAll
    static void configureValidation() {
        Birthday.BirthdayValidator.configure(18);
        Limit.LimitValidator.configure(100);
    }

    @BeforeEach
    void setUp() {
        useCase = new SessionsTokenUseCase(
                profiles,
                terms,
                checkers,
                passwordHasher,
                tokens,
                sessions,
                attempts,
                TokenUseCaseFixture.CLOCK,
                new ProfilePurgeProperties(30, 30, 30, 30, 30, "UTC"),
                TokenUseCaseFixture.VALIDATOR);
    }

    @Test
    @DisplayName("Sem refresh no corpo, abre sessão só com access")
    void opensSessionWithAccessOnly() {
        final var command = command(false);
        final var profile = TokenUseCaseFixture.persistedProfile();
        final var access = TokenUseCaseFixture.access();
        credentialsAccepted(profile);
        when(tokens.issueAccess(TokenUseCaseFixture.NOW, TokenUseCaseFixture.PROFILE_ID)).thenReturn(access);

        final var issued = useCase.execute(command);

        assertThat(issued.access()).isEqualTo(access);
        assertThat(issued.hasRefresh()).isFalse();
        final var session = capturedSession();
        assertThat(session.id()).isEqualTo(issued.sessionId());
        assertThat(session.profileId()).isEqualTo(profile.id());
        assertThat(session.accessId()).isEqualTo(access.id());
        assertThat(session.refreshId()).isNull();
        verify(sessions).open(session, access.claims(), null, TokenUseCaseFixture.CLIENT);
        verify(tokens, never()).issueRefresh(any(), any(), any());
    }

    @Test
    @DisplayName("Com refresh no corpo, emite o par na mesma sessão")
    void opensSessionWithPair() {
        final var command = command(true);
        final var profile = TokenUseCaseFixture.persistedProfile();
        final var access = TokenUseCaseFixture.access();
        final var refresh = TokenUseCaseFixture.refresh();
        credentialsAccepted(profile);
        when(tokens.issueAccess(TokenUseCaseFixture.NOW, TokenUseCaseFixture.PROFILE_ID)).thenReturn(access);
        when(tokens.issueRefresh(eq(TokenUseCaseFixture.NOW), any(), eq(TokenUseCaseFixture.PROFILE_ID))).thenReturn(refresh);

        final var issued = useCase.execute(command);

        assertThat(issued.hasRefresh()).isTrue();
        assertThat(issued.refresh()).isEqualTo(refresh);
        final var session = capturedSession();
        assertThat(session.refreshId()).isEqualTo(refresh.id());
        verify(sessions).open(session, access.claims(), refresh.claims(), TokenUseCaseFixture.CLIENT);
        verify(tokens).issueRefresh(TokenUseCaseFixture.NOW, session.bornAt(), TokenUseCaseFixture.PROFILE_ID);
    }

    @Test
    @DisplayName("Perfil com VERIFY_EMAIL não abre sessão")
    void refusesUnverifiedEmail() {
        final var command = command(true);
        final var profile = TokenUseCaseFixture.persistedProfile();
        when(profiles.findByEmail(command.email())).thenReturn(Optional.of(profile));
        when(passwordHasher.matches(command.password(), profile.password())).thenReturn(true);
        when(checkers.findByProfileIdAndType(profile.id(), Checker.Type.VERIFY_EMAIL))
                .thenReturn(Optional.of(TokenUseCaseFixture.verifyEmailChecker()));

        final var thrown = catchThrowable(() -> useCase.execute(command));

        assertThat(thrown).isInstanceOf(EmailNotVerifiedException.class);
        assertThat(((EmailNotVerifiedException) thrown).content().get("email"))
                .containsExactly(EmailNotVerifiedException.MESSAGE_KEY);
        verify(sessions, never()).open(any(), any(), any(), any());
        verify(tokens, never()).issueAccess(any(), any());
        verify(checkers, never()).deleteById(any());
    }

    @ParameterizedTest
    @ValueSource(strings = { "", "   " })
    @DisplayName("VERIFY_EMAIL com código em branco não abre sessão")
    void refusesUnverifiedEmailWhenCodeIsBlank(final String code) {
        final var command = command(TokenUseCaseFixture.EMAIL, TokenUseCaseFixture.PASSWORD, true, code);
        final var profile = TokenUseCaseFixture.persistedProfile();
        when(profiles.findByEmail(command.email())).thenReturn(Optional.of(profile));
        when(passwordHasher.matches(command.password(), profile.password())).thenReturn(true);
        when(checkers.findByProfileIdAndType(profile.id(), Checker.Type.VERIFY_EMAIL))
                .thenReturn(Optional.of(TokenUseCaseFixture.verifyEmailChecker()));

        final var thrown = catchThrowable(() -> useCase.execute(command));

        assertThat(thrown).isInstanceOf(EmailNotVerifiedException.class);
        verify(sessions, never()).open(any(), any(), any(), any());
        verify(checkers, never()).deleteById(any());
    }

    @Test
    @DisplayName("VERIFY_EMAIL com código mal formado: 400 e não exclui")
    void refusesMalformedVerifyEmailCode() {
        final var command = command(TokenUseCaseFixture.EMAIL, TokenUseCaseFixture.PASSWORD, false, "12a45");
        final var profile = TokenUseCaseFixture.persistedProfile();
        when(profiles.findByEmail(command.email())).thenReturn(Optional.of(profile));
        when(passwordHasher.matches(command.password(), profile.password())).thenReturn(true);
        when(checkers.findByProfileIdAndType(profile.id(), Checker.Type.VERIFY_EMAIL))
                .thenReturn(Optional.of(TokenUseCaseFixture.verifyEmailChecker()));

        final var thrown = catchThrowable(() -> useCase.execute(command));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        verify(sessions, never()).open(any(), any(), any(), any());
        verify(checkers, never()).deleteById(any());
    }

    @Test
    @DisplayName("VERIFY_EMAIL com código divergente: 401 e não grava")
    void refusesWrongVerifyEmailCode() {
        final var checker = TokenUseCaseFixture.verifyEmailChecker();
        final var command = command(TokenUseCaseFixture.EMAIL, TokenUseCaseFixture.PASSWORD, false, "000000");
        final var profile = TokenUseCaseFixture.persistedProfile();
        when(profiles.findByEmail(command.email())).thenReturn(Optional.of(profile));
        when(passwordHasher.matches(command.password(), profile.password())).thenReturn(true);
        when(checkers.findByProfileIdAndType(profile.id(), Checker.Type.VERIFY_EMAIL))
                .thenReturn(Optional.of(checker));

        final var thrown = catchThrowable(() -> useCase.execute(command));

        assertThat(thrown).isInstanceOf(InvalidCheckerVerificationException.class);
        assertThat(((InvalidCheckerVerificationException) thrown).content()).containsKey("code");
        verify(sessions, never()).open(any(), any(), any(), any());
        verify(checkers, never()).deleteById(any());
        verify(checkers, never()).save(any());
    }

    @Test
    @DisplayName("VERIFY_EMAIL com código correto exclui o checker e abre sessão")
    void verifiesEmailAndOpensSessionWhenCodeMatches() {
        final var checker = TokenUseCaseFixture.verifyEmailChecker();
        final var command = command(TokenUseCaseFixture.EMAIL, TokenUseCaseFixture.PASSWORD, false, checker.code());
        final var profile = TokenUseCaseFixture.persistedProfile();
        final var access = TokenUseCaseFixture.access();
        when(profiles.findByEmail(command.email())).thenReturn(Optional.of(profile));
        when(passwordHasher.matches(command.password(), profile.password())).thenReturn(true);
        when(checkers.findByProfileIdAndType(profile.id(), Checker.Type.VERIFY_EMAIL)).thenReturn(Optional.of(checker));
        when(tokens.issueAccess(TokenUseCaseFixture.NOW, TokenUseCaseFixture.PROFILE_ID)).thenReturn(access);

        final var issued = useCase.execute(command);

        assertThat(issued.access()).isEqualTo(access);
        verify(checkers).deleteById(checker.id());
        verify(sessions).open(any(), any(), any(), any());
    }

    @Test
    @DisplayName("Perfil já verificado ignora o código enviado")
    void ignoresCodeWhenAlreadyVerified() {
        final var command = command(TokenUseCaseFixture.EMAIL, TokenUseCaseFixture.PASSWORD, false, "000000");
        final var profile = TokenUseCaseFixture.persistedProfile();
        final var access = TokenUseCaseFixture.access();
        credentialsAccepted(profile);
        when(tokens.issueAccess(TokenUseCaseFixture.NOW, TokenUseCaseFixture.PROFILE_ID)).thenReturn(access);

        final var issued = useCase.execute(command);

        assertThat(issued.access()).isEqualTo(access);
        verify(checkers, never()).deleteById(any());
        verify(sessions).open(any(), any(), any(), any());
    }

    @Test
    @DisplayName("E-mail inexistente não revela nada além de credenciais inválidas")
    void refusesUnknownEmail() {
        final var command = command(false);
        when(profiles.findByEmail(command.email())).thenReturn(Optional.empty());

        final var thrown = catchThrowable(() -> useCase.execute(command));

        assertThat(thrown).isInstanceOf(InvalidCredentialsException.class);
        assertThat(((InvalidCredentialsException) thrown).content().get("credentials"))
                .containsExactly(InvalidCredentialsException.MESSAGE_KEY);
        verify(passwordHasher, never()).matches(any(), any());
        verify(sessions, never()).open(any(), any(), any(), any());
    }

    @Test
    @DisplayName("Senha incorreta não abre sessão")
    void refusesWrongPassword() {
        final var command = command(false);
        final var profile = TokenUseCaseFixture.persistedProfile();
        when(profiles.findByEmail(command.email())).thenReturn(Optional.of(profile));
        when(passwordHasher.matches(command.password(), profile.password())).thenReturn(false);

        final var thrown = catchThrowable(() -> useCase.execute(command));

        assertThat(thrown).isInstanceOf(InvalidCredentialsException.class);
        verify(checkers, never()).findByProfileIdAndType(any(), any());
        verify(sessions, never()).open(any(), any(), any(), any());
    }

    @Test
    @DisplayName("Limite por endereço barra antes do repositório")
    void refusesWhenAddressLimitIsExceeded() {
        when(attempts.register(AttemptScope.CREDENTIALS, TokenUseCaseFixture.ADDRESS))
                .thenReturn(Optional.of(Duration.ofSeconds(12)));
        when(attempts.register(AttemptScope.CREDENTIALS, TokenUseCaseFixture.EMAIL)).thenReturn(Optional.empty());

        final var thrown = catchThrowable(() -> useCase.execute(command(false)));

        assertThat(thrown).isInstanceOf(TooManyAttemptsException.class);
        assertThat(((TooManyAttemptsException) thrown).retryAfterSeconds()).isEqualTo(12L);
        verify(profiles, never()).findByEmail(any());
        verify(sessions, never()).open(any(), any(), any(), any());
    }

    @Test
    @DisplayName("Limite por e-mail barra antes do repositório mesmo se o endereço ainda cabe")
    void refusesWhenEmailLimitIsExceeded() {
        when(attempts.register(AttemptScope.CREDENTIALS, TokenUseCaseFixture.ADDRESS)).thenReturn(Optional.empty());
        when(attempts.register(AttemptScope.CREDENTIALS, TokenUseCaseFixture.EMAIL))
                .thenReturn(Optional.of(Duration.ofMillis(1500)));

        final var thrown = catchThrowable(() -> useCase.execute(command(false)));

        assertThat(thrown).isInstanceOf(TooManyAttemptsException.class);
        assertThat(((TooManyAttemptsException) thrown).retryAfterSeconds()).isEqualTo(2L);
        verify(profiles, never()).findByEmail(any());
    }

    @Test
    @DisplayName("Quando endereço e e-mail estouram, a espera é a maior das duas")
    void usesLongerWaitWhenBothLimitsAreExceeded() {
        when(attempts.register(AttemptScope.CREDENTIALS, TokenUseCaseFixture.ADDRESS))
                .thenReturn(Optional.of(Duration.ofSeconds(3)));
        when(attempts.register(AttemptScope.CREDENTIALS, TokenUseCaseFixture.EMAIL))
                .thenReturn(Optional.of(Duration.ofSeconds(9)));

        final var thrown = catchThrowable(() -> useCase.execute(command(false)));

        assertThat(thrown).isInstanceOf(TooManyAttemptsException.class);
        assertThat(((TooManyAttemptsException) thrown).retryAfterSeconds()).isEqualTo(9L);
        verify(profiles, never()).findByEmail(any());
    }

    @ParameterizedTest
    @ValueSource(strings = { "not-an-email", "User@Example.com" })
    @DisplayName("E-mail inválido barra antes de consultar o repositório")
    void validatesEmailBeforePorts(final String email) {
        final var command = command(email, TokenUseCaseFixture.PASSWORD, true);

        final var thrown = catchThrowable(() -> useCase.execute(command));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        verify(profiles, never()).findByEmail(any());
        verify(attempts, never()).register(any(), any());
        verify(tokens, never()).issueAccess(any(), any());
        verify(sessions, never()).open(any(), any(), any(), any());
    }

    @Test
    @DisplayName("Senha curta barra antes de consultar o repositório")
    void validatesPasswordBeforePorts() {
        final var command = command(TokenUseCaseFixture.EMAIL, "1234567", false);

        final var thrown = catchThrowable(() -> useCase.execute(command));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        final var violation = ((ConstraintViolationException) thrown).getConstraintViolations().iterator().next();
        assertThat(violation.getPropertyPath()).hasToString("password");
        verify(profiles, never()).findByEmail(any());
        verify(attempts, never()).register(any(), any());
        verify(sessions, never()).open(any(), any(), any(), any());
    }

    @Test
    @DisplayName("MASTER sem código de SESSIONS não abre sessão")
    void refusesMasterWithoutSignInCode() {
        final var command = command(false);
        final var profile = TokenUseCaseFixture.persistedProfile().withType(Profile.Type.MASTER).withTwoFactor(true);
        when(profiles.findByEmail(command.email())).thenReturn(Optional.of(profile));
        when(passwordHasher.matches(command.password(), profile.password())).thenReturn(true);
        when(checkers.findByProfileIdAndType(profile.id(), Checker.Type.VERIFY_EMAIL)).thenReturn(Optional.empty());

        final var thrown = catchThrowable(() -> useCase.execute(command));

        assertThat(thrown).isInstanceOf(TwoFactorRequiredException.class);
        assertThat(((TwoFactorRequiredException) thrown).content().get("email"))
                .containsExactly(TwoFactorRequiredException.MESSAGE_KEY);
        verify(sessions, never()).open(any(), any(), any(), any());
        verify(tokens, never()).issueAccess(any(), any());
    }

    @Test
    @DisplayName("twoFactor com código em branco não abre sessão")
    void refusesTwoFactorWhenCodeIsBlank() {
        final var command = command(TokenUseCaseFixture.EMAIL, TokenUseCaseFixture.PASSWORD, false, "   ");
        final var profile = TokenUseCaseFixture.persistedProfile().withTwoFactor(true);
        when(profiles.findByEmail(command.email())).thenReturn(Optional.of(profile));
        when(passwordHasher.matches(command.password(), profile.password())).thenReturn(true);
        when(checkers.findByProfileIdAndType(profile.id(), Checker.Type.VERIFY_EMAIL)).thenReturn(Optional.empty());

        final var thrown = catchThrowable(() -> useCase.execute(command));

        assertThat(thrown).isInstanceOf(TwoFactorRequiredException.class);
        verify(sessions, never()).open(any(), any(), any(), any());
        verify(checkers, never()).deleteById(any());
    }

    @Test
    @DisplayName("SESSIONS com código mal formado: 400 e não exclui")
    void refusesMalformedSignInCode() {
        final var command = command(TokenUseCaseFixture.EMAIL, TokenUseCaseFixture.PASSWORD, false, "12a45");
        final var profile = TokenUseCaseFixture.persistedProfile().withTwoFactor(true);
        when(profiles.findByEmail(command.email())).thenReturn(Optional.of(profile));
        when(passwordHasher.matches(command.password(), profile.password())).thenReturn(true);
        when(checkers.findByProfileIdAndType(profile.id(), Checker.Type.VERIFY_EMAIL)).thenReturn(Optional.empty());

        final var thrown = catchThrowable(() -> useCase.execute(command));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        verify(sessions, never()).open(any(), any(), any(), any());
        verify(checkers, never()).deleteById(any());
    }

    @Test
    @DisplayName("SESSIONS ausente com código bem formado: 401")
    void refusesWhenSignInCheckerIsMissing() {
        final var command = command(TokenUseCaseFixture.EMAIL, TokenUseCaseFixture.PASSWORD, false, "654321");
        final var profile = TokenUseCaseFixture.persistedProfile().withTwoFactor(true);
        when(profiles.findByEmail(command.email())).thenReturn(Optional.of(profile));
        when(passwordHasher.matches(command.password(), profile.password())).thenReturn(true);
        when(checkers.findByProfileIdAndType(profile.id(), Checker.Type.VERIFY_EMAIL)).thenReturn(Optional.empty());
        when(checkers.findByProfileIdAndType(profile.id(), Checker.Type.SESSIONS)).thenReturn(Optional.empty());

        final var thrown = catchThrowable(() -> useCase.execute(command));

        assertThat(thrown).isInstanceOf(InvalidCheckerVerificationException.class);
        verify(sessions, never()).open(any(), any(), any(), any());
        verify(checkers, never()).deleteById(any());
    }

    @Test
    @DisplayName("SESSIONS com código divergente: 401 e não grava")
    void refusesWrongSignInCode() {
        final var checker = TokenUseCaseFixture.signInChecker();
        final var command = command(TokenUseCaseFixture.EMAIL, TokenUseCaseFixture.PASSWORD, false, "000000");
        final var profile = TokenUseCaseFixture.persistedProfile().withTwoFactor(true);
        when(profiles.findByEmail(command.email())).thenReturn(Optional.of(profile));
        when(passwordHasher.matches(command.password(), profile.password())).thenReturn(true);
        when(checkers.findByProfileIdAndType(profile.id(), Checker.Type.VERIFY_EMAIL)).thenReturn(Optional.empty());
        when(checkers.findByProfileIdAndType(profile.id(), Checker.Type.SESSIONS)).thenReturn(Optional.of(checker));

        final var thrown = catchThrowable(() -> useCase.execute(command));

        assertThat(thrown).isInstanceOf(InvalidCheckerVerificationException.class);
        verify(sessions, never()).open(any(), any(), any(), any());
        verify(checkers, never()).deleteById(any());
        verify(checkers, never()).save(any());
    }

    @Test
    @DisplayName("SESSIONS com código correto exclui o checker e abre sessão")
    void consumesSignInAndOpensSessionWhenCodeMatches() {
        final var checker = TokenUseCaseFixture.signInChecker();
        final var command = command(TokenUseCaseFixture.EMAIL, TokenUseCaseFixture.PASSWORD, false, checker.code());
        final var profile = TokenUseCaseFixture.persistedProfile().withTwoFactor(true);
        final var access = TokenUseCaseFixture.access();
        when(profiles.findByEmail(command.email())).thenReturn(Optional.of(profile));
        when(passwordHasher.matches(command.password(), profile.password())).thenReturn(true);
        when(checkers.findByProfileIdAndType(profile.id(), Checker.Type.VERIFY_EMAIL)).thenReturn(Optional.empty());
        when(checkers.findByProfileIdAndType(profile.id(), Checker.Type.SESSIONS)).thenReturn(Optional.of(checker));
        when(tokens.issueAccess(TokenUseCaseFixture.NOW, TokenUseCaseFixture.PROFILE_ID)).thenReturn(access);

        final var issued = useCase.execute(command);

        assertThat(issued.access()).isEqualTo(access);
        verify(checkers).deleteById(checker.id());
        verify(sessions).open(any(), any(), any(), any());
    }

    @Test
    @DisplayName("SESSIONS vencido com código correto: 401 e não exclui")
    void expiredSignInDoesNotOpenSession() {
        final var expired = new Checker(
                Checker.uuidV7At(TokenUseCaseFixture.NOW.minus(Duration.ofMinutes(31))),
                TokenUseCaseFixture.PROFILE_ID,
                Checker.Type.SESSIONS,
                "654321",
                null);
        final var command = command(TokenUseCaseFixture.EMAIL, TokenUseCaseFixture.PASSWORD, false, expired.code());
        final var profile = TokenUseCaseFixture.persistedProfile().withTwoFactor(true);
        credentialsAccepted(profile);
        when(checkers.findByProfileIdAndType(profile.id(), Checker.Type.SESSIONS)).thenReturn(Optional.of(expired));

        final var thrown = catchThrowable(() -> useCase.execute(command));

        assertThat(thrown).isInstanceOf(InvalidCheckerVerificationException.class);
        verify(checkers, never()).deleteById(any());
        verify(sessions, never()).open(any(), any(), any(), any());
    }

    @Test
    @DisplayName("MASTER com VERIFY_EMAIL usa o código de verificação e não pede SESSIONS")
    void masterWithVerifyEmailDoesNotRequireSignIn() {
        final var checker = TokenUseCaseFixture.verifyEmailChecker();
        final var command = command(TokenUseCaseFixture.EMAIL, TokenUseCaseFixture.PASSWORD, false, checker.code());
        final var profile = TokenUseCaseFixture.persistedProfile().withType(Profile.Type.MASTER).withTwoFactor(true);
        final var access = TokenUseCaseFixture.access();
        when(profiles.findByEmail(command.email())).thenReturn(Optional.of(profile));
        when(passwordHasher.matches(command.password(), profile.password())).thenReturn(true);
        when(checkers.findByProfileIdAndType(profile.id(), Checker.Type.VERIFY_EMAIL)).thenReturn(Optional.of(checker));
        when(tokens.issueAccess(TokenUseCaseFixture.NOW, TokenUseCaseFixture.PROFILE_ID)).thenReturn(access);

        final var issued = useCase.execute(command);

        assertThat(issued.access()).isEqualTo(access);
        verify(checkers).deleteById(checker.id());
        verify(checkers, never()).findByProfileIdAndType(profile.id(), Checker.Type.SESSIONS);
        verify(sessions).open(any(), any(), any(), any());
    }

    @Test
    @DisplayName("Sem termo vigente grava termId nulo e ignora o texto")
    void storesNullWhenNoCurrentTerm() {
        final var command = command(false, "nao-e-uuid");
        final var profile = TokenUseCaseFixture.persistedProfile();
        final var access = TokenUseCaseFixture.access();
        credentialsAccepted(profile);
        when(terms.findCurrentId()).thenReturn(Optional.empty());
        when(tokens.issueAccess(TokenUseCaseFixture.NOW, TokenUseCaseFixture.PROFILE_ID)).thenReturn(access);

        useCase.execute(command);

        final var order = inOrder(sessions, profiles);
        order.verify(sessions).open(any(), any(), any(), any());
        final var saved = ArgumentCaptor.forClass(Profile.class);
        order.verify(profiles).save(saved.capture());
        assertThat(saved.getValue().termId()).isNull();
    }

    @Test
    @DisplayName("Vínculo já vigente ignora o texto e não grava")
    void keepsStoredCurrentTerm() {
        final var current = UUID.fromString("019c6000-a111-7000-8000-aaaaaaaaaaaa");
        final var profile = TokenUseCaseFixture.persistedProfile().withTermId(current);
        final var access = TokenUseCaseFixture.access();
        credentialsAccepted(profile);
        when(terms.findCurrentId()).thenReturn(Optional.of(current));
        when(tokens.issueAccess(TokenUseCaseFixture.NOW, TokenUseCaseFixture.PROFILE_ID)).thenReturn(access);

        useCase.execute(command(false, "nao-e-uuid"));

        verify(sessions).open(any(), any(), any(), any());
        verify(profiles, never()).save(any());
    }

    @Test
    @DisplayName("Aceita o vigente e grava termId depois de abrir a sessão")
    void storesCurrentTermAfterOpeningSession() {
        final var current = UUID.fromString("019c6000-a111-7000-8000-aaaaaaaaaaaa");
        final var profile = TokenUseCaseFixture.persistedProfile();
        final var access = TokenUseCaseFixture.access();
        credentialsAccepted(profile);
        when(terms.findCurrentId()).thenReturn(Optional.of(current));
        when(tokens.issueAccess(TokenUseCaseFixture.NOW, TokenUseCaseFixture.PROFILE_ID)).thenReturn(access);

        useCase.execute(command(false, current.toString()));

        final var order = inOrder(sessions, profiles);
        order.verify(sessions).open(any(), any(), any(), any());
        final var saved = ArgumentCaptor.forClass(Profile.class);
        order.verify(profiles).save(saved.capture());
        assertThat(saved.getValue().termId()).isEqualTo(current);
    }

    @Test
    @DisplayName("termId em branco com vigente responde 403 e não abre sessão")
    void requiresTermWhenTextIsBlank() {
        final var current = UUID.fromString("019c6000-a111-7000-8000-aaaaaaaaaaaa");
        final var profile = TokenUseCaseFixture.persistedProfile();
        credentialsAccepted(profile);
        when(terms.findCurrentId()).thenReturn(Optional.of(current));

        final var thrown = catchThrowable(() -> useCase.execute(command(false, "   ")));

        assertThat(thrown).isInstanceOf(TermRequiredException.class);
        verify(sessions, never()).open(any(), any(), any(), any());
        verify(profiles, never()).save(any());
    }

    @Test
    @DisplayName("termId ausente com vigente responde 403 e não abre sessão")
    void requiresTermWhenLinkIsMissing() {
        final var current = UUID.fromString("019c6000-a111-7000-8000-aaaaaaaaaaaa");
        final var profile = TokenUseCaseFixture.persistedProfile();
        credentialsAccepted(profile);
        when(terms.findCurrentId()).thenReturn(Optional.of(current));

        final var thrown = catchThrowable(() -> useCase.execute(command(false)));

        assertThat(thrown).isInstanceOf(TermRequiredException.class);
        verify(sessions, never()).open(any(), any(), any(), any());
        verify(profiles, never()).save(any());
        verify(tokens, never()).issueAccess(any(), any());
    }

    @Test
    @DisplayName("termId mal formado responde 400 e não abre sessão")
    void rejectsMalformedTermId() {
        final var current = UUID.fromString("019c6000-a111-7000-8000-aaaaaaaaaaaa");
        final var profile = TokenUseCaseFixture.persistedProfile();
        credentialsAccepted(profile);
        when(terms.findCurrentId()).thenReturn(Optional.of(current));

        final var thrown = catchThrowable(() -> useCase.execute(command(false, "nao-e-uuid")));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        assertThat(((ConstraintViolationException) thrown).getConstraintViolations())
                .anyMatch(violation -> violation.getPropertyPath().toString().endsWith("termId"));
        verify(sessions, never()).open(any(), any(), any(), any());
        verify(profiles, never()).save(any());
    }

    @Test
    @DisplayName("termId divergente responde 401 e não abre sessão")
    void rejectsDivergentTermId() {
        final var current = UUID.fromString("019c6000-a111-7000-8000-aaaaaaaaaaaa");
        final var profile = TokenUseCaseFixture.persistedProfile();
        credentialsAccepted(profile);
        when(terms.findCurrentId()).thenReturn(Optional.of(current));

        final var thrown = catchThrowable(() -> useCase.execute(
                command(false, "019c6000-0111-7000-8000-111111111111")));

        assertThat(thrown).isInstanceOf(InvalidTermIdException.class);
        verify(sessions, never()).open(any(), any(), any(), any());
        verify(profiles, never()).save(any());
    }

    @Test
    @DisplayName("MASTER ignora termId e não grava")
    void masterIgnoresTermText() {
        final var checker = TokenUseCaseFixture.verifyEmailChecker();
        final var profile = TokenUseCaseFixture.persistedProfile()
                .withType(Profile.Type.MASTER)
                .withTwoFactor(true)
                .withTermId(UUID.fromString("019c6000-0111-7000-8000-111111111111"));
        final var access = TokenUseCaseFixture.access();
        when(profiles.findByEmail(TokenUseCaseFixture.EMAIL)).thenReturn(Optional.of(profile));
        when(passwordHasher.matches(TokenUseCaseFixture.PASSWORD, profile.password())).thenReturn(true);
        when(checkers.findByProfileIdAndType(profile.id(), Checker.Type.VERIFY_EMAIL)).thenReturn(Optional.of(checker));
        when(tokens.issueAccess(TokenUseCaseFixture.NOW, TokenUseCaseFixture.PROFILE_ID)).thenReturn(access);

        useCase.execute(command(TokenUseCaseFixture.EMAIL, TokenUseCaseFixture.PASSWORD, false, checker.code(), "nao-e-uuid"));

        verify(terms, never()).findCurrentId();
        verify(profiles, never()).save(any());
        verify(sessions).open(any(), any(), any(), any());
    }

    private void credentialsAccepted(final Profile profile) {
        when(profiles.findByEmail(profile.email())).thenReturn(Optional.of(profile));
        when(passwordHasher.matches(TokenUseCaseFixture.PASSWORD, profile.password())).thenReturn(true);
        when(checkers.findByProfileIdAndType(profile.id(), Checker.Type.VERIFY_EMAIL)).thenReturn(Optional.empty());
    }

    private Session capturedSession() {
        final var captor = ArgumentCaptor.forClass(Session.class);
        verify(sessions).open(captor.capture(), any(), any(), any());
        return captor.getValue();
    }

    private static SessionsTokenCommand command(final boolean refresh) {
        return command(TokenUseCaseFixture.EMAIL, TokenUseCaseFixture.PASSWORD, refresh, null, null);
    }

    private static SessionsTokenCommand command(final boolean refresh, final String termId) {
        return command(TokenUseCaseFixture.EMAIL, TokenUseCaseFixture.PASSWORD, refresh, null, termId);
    }

    private static SessionsTokenCommand command(final String email, final String password, final boolean refresh) {
        return command(email, password, refresh, null, null);
    }

    private static SessionsTokenCommand command(
            final String email,
            final String password,
            final boolean refresh,
            final String code) {
        return command(email, password, refresh, code, null);
    }

    private static SessionsTokenCommand command(
            final String email,
            final String password,
            final boolean refresh,
            final String code,
            final String termId) {
        return new SessionsTokenCommand(
                email,
                password,
                refresh,
                TokenUseCaseFixture.ADDRESS,
                TokenUseCaseFixture.CLIENT,
                code,
                termId);
    }

}
