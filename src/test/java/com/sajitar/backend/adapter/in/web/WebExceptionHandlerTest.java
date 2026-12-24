package com.sajitar.backend.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.mock;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;
import static org.springframework.http.HttpStatus.TOO_MANY_REQUESTS;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.core.MethodParameter;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import com.sajitar.backend.configuration.LocaleConfiguration;
import com.sajitar.backend.domain.exception.DuplicateRelationshipException;
import com.sajitar.backend.domain.exception.EmailAlreadyRegisteredException;
import com.sajitar.backend.domain.exception.EmailNotVerifiedException;
import com.sajitar.backend.domain.exception.ForbiddenNoteException;
import com.sajitar.backend.domain.exception.ForbiddenSubnoteException;
import com.sajitar.backend.domain.exception.ForbiddenProfileDeletionException;
import com.sajitar.backend.domain.exception.ForbiddenProfileDetailsException;
import com.sajitar.backend.domain.exception.ForbiddenProfileTypeException;
import com.sajitar.backend.domain.exception.ForbiddenProfileUpdateException;
import com.sajitar.backend.domain.exception.ForbiddenProfileVerifiedException;
import com.sajitar.backend.domain.exception.ForbiddenRelationshipBlockException;
import com.sajitar.backend.domain.exception.ForbiddenRelationshipException;
import com.sajitar.backend.domain.exception.InvalidCheckerTypeException;
import com.sajitar.backend.domain.exception.InvalidCheckerVerificationException;
import com.sajitar.backend.domain.exception.InvalidCredentialsException;
import com.sajitar.backend.domain.exception.InvalidNoteTypeException;
import com.sajitar.backend.domain.exception.InvalidProfileSearchException;
import com.sajitar.backend.domain.exception.InvalidProfileTypeException;
import com.sajitar.backend.domain.exception.InvalidRefreshTokenException;
import com.sajitar.backend.domain.exception.InvalidRelationshipTypeException;
import com.sajitar.backend.domain.exception.InvalidTermIdException;
import com.sajitar.backend.domain.exception.MailUnavailableException;
import com.sajitar.backend.domain.exception.NickAlreadyRegisteredException;
import com.sajitar.backend.domain.exception.NoteNotFoundException;
import com.sajitar.backend.domain.exception.SubnoteNotFoundException;
import com.sajitar.backend.domain.exception.ProfileNotFoundException;
import com.sajitar.backend.domain.exception.ProfileUnavailableException;
import com.sajitar.backend.domain.exception.RelationshipNotFoundException;
import com.sajitar.backend.domain.exception.SessionNotFoundException;
import com.sajitar.backend.domain.exception.SessionStoreUnavailableException;
import com.sajitar.backend.domain.exception.TermRequiredException;
import com.sajitar.backend.domain.exception.TooManyAttemptsException;
import com.sajitar.backend.domain.exception.TwoFactorRequiredException;
import com.sajitar.backend.domain.exception.UnverifiedRelationshipException;
import com.sajitar.backend.domain.validation.profile.Name;

import jakarta.validation.ConstraintViolationException;
@DisplayName("WebExceptionHandler")
class WebExceptionHandlerTest {

    private WebExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new WebExceptionHandler(new LocaleConfiguration().messageSource());
    }

    @AfterEach
    void resetLocale() {
        LocaleContextHolder.resetLocaleContext();
    }

    static Stream<Arguments> conflictMessages() {
        return Stream.of(
                Arguments.of("en", "must be an unregistered email"),
                Arguments.of("pt", "deve ser um e-mail não registrado"),
                Arguments.of("es", "debe ser un correo no registrado"));
    }

    static Stream<Arguments> nickConflictMessages() {
        return Stream.of(
                Arguments.of("en", "must be an unregistered nick"),
                Arguments.of("pt", "deve ser um nick não registrado"),
                Arguments.of("es", "debe ser un nick no registrado"));
    }

    static Stream<Arguments> searchMessages() {
        return Stream.of(
                Arguments.of("en", "must be omitted when name is present"),
                Arguments.of("pt", "deve ser omitido quando name está presente"),
                Arguments.of("es", "debe ser omitido cuando name está presente"));
    }

    static Stream<Arguments> typeMismatchMessages() {
        return Stream.of(
                Arguments.of("en", "must belong to type UUID"),
                Arguments.of("pt", "deve pertencer ao tipo UUID"),
                Arguments.of("es", "debe pertenecer al tipo UUID"));
    }

    @ParameterizedTest(name = "lang={0}")
    @MethodSource("conflictMessages")
    @DisplayName("409 traduz a chave de e-mail já registrado")
    void conflictFollowsLocale(final String lang, final String expected) {
        LocaleContextHolder.setLocale(Locale.forLanguageTag(lang));

        final var response = handler.handle(new EmailAlreadyRegisteredException());

        assertThat(response.getStatusCode()).isEqualTo(CONFLICT);
        assertThat(response.getBody()).containsOnlyKeys("email");
        assertThat(response.getBody().get("email")).containsExactly(expected);
    }

    @ParameterizedTest(name = "lang={0}")
    @MethodSource("nickConflictMessages")
    @DisplayName("409 traduz a chave de nick já registrado")
    void nickConflictFollowsLocale(final String lang, final String expected) {
        LocaleContextHolder.setLocale(Locale.forLanguageTag(lang));

        final var response = handler.handle(new NickAlreadyRegisteredException());

        assertThat(response.getStatusCode()).isEqualTo(CONFLICT);
        assertThat(response.getBody()).containsOnlyKeys("nick");
        assertThat(response.getBody().get("nick")).containsExactly(expected);
    }

    @ParameterizedTest(name = "lang={0}")
    @MethodSource("searchMessages")
    @DisplayName("400 traduz a chave da busca inválida")
    void invalidSearchFollowsLocale(final String lang, final String expected) {
        LocaleContextHolder.setLocale(Locale.forLanguageTag(lang));

        final var response = handler.handle(new InvalidProfileSearchException(
                Map.of("nick", List.of("validation.nick.excluded-by-name"))));

        assertThat(response.getStatusCode()).isEqualTo(BAD_REQUEST);
        assertThat(response.getBody()).containsOnlyKeys("nick");
        assertThat(response.getBody().get("nick")).containsExactly(expected);
    }

    @ParameterizedTest(name = "lang={0}")
    @MethodSource("typeMismatchMessages")
    @DisplayName("400 de tipo inválido traduz o nome do tipo")
    void typeMismatchFollowsLocale(final String lang, final String expected) {
        LocaleContextHolder.setLocale(Locale.forLanguageTag(lang));
        final var exception = new MethodArgumentTypeMismatchException(
                "bad",
                UUID.class,
                "id",
                mock(MethodParameter.class),
                new IllegalArgumentException());

        final var response = handler.handle(exception);

        assertThat(response.getStatusCode()).isEqualTo(BAD_REQUEST);
        assertThat(response.getBody()).containsOnlyKeys("id");
        assertThat(response.getBody().get("id")).containsExactly(expected);
    }

    @Test
    @DisplayName("400 de tipo inválido usa unknown quando o tipo requerido é nulo")
    void typeMismatchWithoutRequiredType() {
        LocaleContextHolder.setLocale(Locale.ENGLISH);
        final var exception = new MethodArgumentTypeMismatchException(
                "bad",
                null,
                "id",
                mock(MethodParameter.class),
                new IllegalArgumentException());

        final var response = handler.handle(exception);

        assertThat(response.getBody().get("id")).containsExactly("must belong to type unknown");
    }

    @Test
    @DisplayName("404 de perfil inexistente não tem corpo")
    void profileNotFoundHasEmptyBody() {
        final var response = handler.handle(new ProfileNotFoundException());

        assertThat(response.getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(response.getBody()).isNull();
    }

    @Test
    @DisplayName("404 de note inexistente não tem corpo")
    void noteNotFoundHasEmptyBody() {
        final var response = handler.handle(new NoteNotFoundException());

        assertThat(response.getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(response.getBody()).isNull();
    }

    @Test
    @DisplayName("404 de subnota inexistente não tem corpo")
    void subnoteNotFoundHasEmptyBody() {
        final var response = handler.handle(new SubnoteNotFoundException());

        assertThat(response.getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(response.getBody()).isNull();
    }

    @Test
    @DisplayName("404 de sessão inexistente não tem corpo")
    void sessionNotFoundHasEmptyBody() {
        final var response = handler.handle(new SessionNotFoundException());

        assertThat(response.getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(response.getBody()).isNull();
    }

    @Test
    @DisplayName("503 sem corpo quando o store de sessões está indisponível")
    void sessionStoreUnavailableHasEmptyBody() {
        final var response = handler.handle(new SessionStoreUnavailableException());

        assertThat(response.getStatusCode()).isEqualTo(SERVICE_UNAVAILABLE);
        assertThat(response.getBody()).isNull();
    }

    @Test
    @DisplayName("503 sem corpo quando o envio de e-mail está indisponível")
    void mailUnavailableHasEmptyBody() {
        final var response = handler.handle(new MailUnavailableException());

        assertThat(response.getStatusCode()).isEqualTo(SERVICE_UNAVAILABLE);
        assertThat(response.getBody()).isNull();
    }

    static Stream<Arguments> invalidTypeMessages() {
        return Stream.of(
                Arguments.of("en", "value not found '5' from 'Checker.Type'"),
                Arguments.of("pt", "valor não encontrado '5' em 'Checker.Type'"),
                Arguments.of("es", "valor no encontrado '5' en 'Checker.Type'"));
    }

    @ParameterizedTest(name = "lang={0}")
    @MethodSource("invalidTypeMessages")
    @DisplayName("400 de tipo desconhecido interpola o valor rejeitado")
    void invalidTypeFollowsLocale(final String lang, final String expected) {
        LocaleContextHolder.setLocale(Locale.forLanguageTag(lang));

        final var response = handler.handle(new InvalidCheckerTypeException("5"));

        assertThat(response.getStatusCode()).isEqualTo(BAD_REQUEST);
        assertThat(response.getBody()).containsOnlyKeys("type");
        assertThat(response.getBody().get("type")).containsExactly(expected);
    }

    static Stream<Arguments> invalidProfileTypeMessages() {
        return Stream.of(
                Arguments.of("en", "value not found '4' from 'Profile.Type'"),
                Arguments.of("pt", "valor não encontrado '4' em 'Profile.Type'"),
                Arguments.of("es", "valor no encontrado '4' en 'Profile.Type'"));
    }

    @ParameterizedTest(name = "lang={0}")
    @MethodSource("invalidProfileTypeMessages")
    @DisplayName("400 de tipo de perfil desconhecido interpola o valor rejeitado")
    void invalidProfileTypeFollowsLocale(final String lang, final String expected) {
        LocaleContextHolder.setLocale(Locale.forLanguageTag(lang));

        final var response = handler.handle(new InvalidProfileTypeException("4"));

        assertThat(response.getStatusCode()).isEqualTo(BAD_REQUEST);
        assertThat(response.getBody()).containsOnlyKeys("type");
        assertThat(response.getBody().get("type")).containsExactly(expected);
    }

    static Stream<Arguments> invalidNoteTypeMessages() {
        return Stream.of(
                Arguments.of("en", "value not found '4' from 'Note.Type'"),
                Arguments.of("pt", "valor não encontrado '4' em 'Note.Type'"),
                Arguments.of("es", "valor no encontrado '4' en 'Note.Type'"));
    }

    @ParameterizedTest(name = "lang={0}")
    @MethodSource("invalidNoteTypeMessages")
    @DisplayName("400 de tipo de note desconhecido interpola o valor rejeitado")
    void invalidNoteTypeFollowsLocale(final String lang, final String expected) {
        LocaleContextHolder.setLocale(Locale.forLanguageTag(lang));

        final var response = handler.handle(new InvalidNoteTypeException("4"));

        assertThat(response.getStatusCode()).isEqualTo(BAD_REQUEST);
        assertThat(response.getBody()).containsOnlyKeys("type");
        assertThat(response.getBody().get("type")).containsExactly(expected);
    }

    static Stream<Arguments> profileUnavailableMessages() {
        return Stream.of(
                Arguments.of("en", "must be available"),
                Arguments.of("pt", "deve estar disponível"),
                Arguments.of("es", "debe estar disponible"));
    }

    @ParameterizedTest(name = "lang={0}")
    @MethodSource("profileUnavailableMessages")
    @DisplayName("404 de perfil indisponível devolve corpo traduzido")
    void profileUnavailableFollowsLocale(final String lang, final String expected) {
        LocaleContextHolder.setLocale(Locale.forLanguageTag(lang));

        final var response = handler.handle(new ProfileUnavailableException());

        assertThat(response.getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(response.getBody()).containsOnlyKeys("profileId");
        assertThat(response.getBody().get("profileId")).containsExactly(expected);
    }

    static Stream<Arguments> invalidCredentialsMessages() {
        return Stream.of(
                Arguments.of("en", "must be valid credentials"),
                Arguments.of("pt", "devem ser credenciais válidas"),
                Arguments.of("es", "deben ser credenciales válidas"));
    }

    @ParameterizedTest(name = "lang={0}")
    @MethodSource("invalidCredentialsMessages")
    @DisplayName("401 de credenciais inválidas traduz a chave")
    void invalidCredentialsFollowsLocale(final String lang, final String expected) {
        LocaleContextHolder.setLocale(Locale.forLanguageTag(lang));

        final var response = handler.handle(new InvalidCredentialsException());

        assertThat(response.getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(response.getBody()).containsOnlyKeys("credentials");
        assertThat(response.getBody().get("credentials")).containsExactly(expected);
    }

    static Stream<Arguments> invalidCheckerVerificationEmailMessages() {
        return Stream.of(
                Arguments.of("en", "must match the profile email"),
                Arguments.of("pt", "deve ser o e-mail do perfil"),
                Arguments.of("es", "debe ser el correo del perfil"));
    }

    static Stream<Arguments> invalidCheckerVerificationCodeMessages() {
        return Stream.of(
                Arguments.of("en", "must be a valid verification code"),
                Arguments.of("pt", "deve ser um código de verificação válido"),
                Arguments.of("es", "debe ser un código de verificación válido"));
    }

    static Stream<Arguments> invalidRefreshTokenMessages() {
        return Stream.of(
                Arguments.of("en", "must be a valid refresh token"),
                Arguments.of("pt", "deve ser um refresh token válido"),
                Arguments.of("es", "debe ser un refresh token válido"));
    }

    @ParameterizedTest(name = "lang={0}")
    @MethodSource("invalidCheckerVerificationEmailMessages")
    @DisplayName("401 de e-mail de verificação inválido traduz a chave")
    void invalidCheckerVerificationEmailFollowsLocale(final String lang, final String expected) {
        LocaleContextHolder.setLocale(Locale.forLanguageTag(lang));

        final var response = handler.handle(InvalidCheckerVerificationException.forEmail());

        assertThat(response.getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(response.getBody()).containsOnlyKeys("email");
        assertThat(response.getBody().get("email")).containsExactly(expected);
    }

    @ParameterizedTest(name = "lang={0}")
    @MethodSource("invalidCheckerVerificationCodeMessages")
    @DisplayName("401 de código de verificação inválido traduz a chave")
    void invalidCheckerVerificationCodeFollowsLocale(final String lang, final String expected) {
        LocaleContextHolder.setLocale(Locale.forLanguageTag(lang));

        final var response = handler.handle(InvalidCheckerVerificationException.forCode());

        assertThat(response.getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(response.getBody()).containsOnlyKeys("code");
        assertThat(response.getBody().get("code")).containsExactly(expected);
    }

    @ParameterizedTest(name = "lang={0}")
    @MethodSource("invalidRefreshTokenMessages")
    @DisplayName("401 de refresh inválido traduz a chave")
    void invalidRefreshTokenFollowsLocale(final String lang, final String expected) {
        LocaleContextHolder.setLocale(Locale.forLanguageTag(lang));

        final var response = handler.handle(new InvalidRefreshTokenException());

        assertThat(response.getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(response.getBody()).containsOnlyKeys("refreshToken");
        assertThat(response.getBody().get("refreshToken")).containsExactly(expected);
    }

    static Stream<Arguments> emailNotVerifiedMessages() {
        return Stream.of(
                Arguments.of("en", "must be a verified email"),
                Arguments.of("pt", "deve ser um e-mail verificado"),
                Arguments.of("es", "debe ser un correo verificado"));
    }

    @ParameterizedTest(name = "lang={0}")
    @MethodSource("emailNotVerifiedMessages")
    @DisplayName("403 de e-mail não verificado traduz a chave")
    void emailNotVerifiedFollowsLocale(final String lang, final String expected) {
        LocaleContextHolder.setLocale(Locale.forLanguageTag(lang));

        final var response = handler.handle(new EmailNotVerifiedException());

        assertThat(response.getStatusCode()).isEqualTo(FORBIDDEN);
        assertThat(response.getBody()).containsOnlyKeys("email");
        assertThat(response.getBody().get("email")).containsExactly(expected);
    }

    static Stream<Arguments> twoFactorRequiredMessages() {
        return Stream.of(
                Arguments.of("en", "must include a two-factor code"),
                Arguments.of("pt", "deve incluir um código de autenticação de dois fatores"),
                Arguments.of("es", "debe incluir un código de autenticación de dos factores"));
    }

    @ParameterizedTest(name = "lang={0}")
    @MethodSource("twoFactorRequiredMessages")
    @DisplayName("403 de segundo fator traduz a chave")
    void twoFactorRequiredFollowsLocale(final String lang, final String expected) {
        LocaleContextHolder.setLocale(Locale.forLanguageTag(lang));

        final var response = handler.handle(new TwoFactorRequiredException());

        assertThat(response.getStatusCode()).isEqualTo(FORBIDDEN);
        assertThat(response.getBody()).containsOnlyKeys("email");
        assertThat(response.getBody().get("email")).containsExactly(expected);
    }

    static Stream<Arguments> termRequiredMessages() {
        return Stream.of(
                Arguments.of("en", "must be present"),
                Arguments.of("pt", "deve estar presente"),
                Arguments.of("es", "debe estar presente"));
    }

    @ParameterizedTest(name = "lang={0}")
    @MethodSource("termRequiredMessages")
    @DisplayName("403 de termId ausente traduz a chave")
    void termRequiredFollowsLocale(final String lang, final String expected) {
        LocaleContextHolder.setLocale(Locale.forLanguageTag(lang));

        final var response = handler.handle(new TermRequiredException());

        assertThat(response.getStatusCode()).isEqualTo(FORBIDDEN);
        assertThat(response.getBody()).containsOnlyKeys("termId");
        assertThat(response.getBody().get("termId")).containsExactly(expected);
    }

    static Stream<Arguments> invalidTermIdMessages() {
        return Stream.of(
                Arguments.of("en", "must be the current term id"),
                Arguments.of("pt", "deve ser o id do termo vigente"),
                Arguments.of("es", "debe ser el id del término vigente"));
    }

    @ParameterizedTest(name = "lang={0}")
    @MethodSource("invalidTermIdMessages")
    @DisplayName("401 de termId divergente traduz a chave")
    void invalidTermIdFollowsLocale(final String lang, final String expected) {
        LocaleContextHolder.setLocale(Locale.forLanguageTag(lang));

        final var response = handler.handle(new InvalidTermIdException());

        assertThat(response.getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(response.getBody()).containsOnlyKeys("termId");
        assertThat(response.getBody().get("termId")).containsExactly(expected);
    }

    static Stream<Arguments> forbiddenProfileTypeMessages() {
        return Stream.of(
                Arguments.of("en", "must be assigned by a master"),
                Arguments.of("pt", "deve ser atribuído por um master"),
                Arguments.of("es", "debe ser asignado por un master"));
    }

    @ParameterizedTest(name = "lang={0}")
    @MethodSource("forbiddenProfileTypeMessages")
    @DisplayName("403 de type proibido traduz a chave")
    void forbiddenProfileTypeFollowsLocale(final String lang, final String expected) {
        LocaleContextHolder.setLocale(Locale.forLanguageTag(lang));

        final var response = handler.handle(new ForbiddenProfileTypeException());

        assertThat(response.getStatusCode()).isEqualTo(FORBIDDEN);
        assertThat(response.getBody()).containsOnlyKeys("type");
        assertThat(response.getBody().get("type")).containsExactly(expected);
    }

    static Stream<Arguments> forbiddenProfileVerifiedMessages() {
        return Stream.of(
                Arguments.of("en", "must be requested by a master"),
                Arguments.of("pt", "deve ser pedido por um master"),
                Arguments.of("es", "debe ser solicitado por un master"));
    }

    @ParameterizedTest(name = "lang={0}")
    @MethodSource("forbiddenProfileVerifiedMessages")
    @DisplayName("403 de verified proibido traduz a chave")
    void forbiddenProfileVerifiedFollowsLocale(final String lang, final String expected) {
        LocaleContextHolder.setLocale(Locale.forLanguageTag(lang));

        final var response = handler.handle(new ForbiddenProfileVerifiedException());

        assertThat(response.getStatusCode()).isEqualTo(FORBIDDEN);
        assertThat(response.getBody()).containsOnlyKeys("verified");
        assertThat(response.getBody().get("verified")).containsExactly(expected);
    }

    static Stream<Arguments> forbiddenProfileDetailsMessages() {
        return Stream.of(
                Arguments.of("en", "must be the authenticated profile"),
                Arguments.of("pt", "deve ser o perfil autenticado"),
                Arguments.of("es", "debe ser el perfil autenticado"));
    }

    @ParameterizedTest(name = "lang={0}")
    @MethodSource("forbiddenProfileDetailsMessages")
    @DisplayName("403 de detalhes proibidos traduz a chave")
    void forbiddenProfileDetailsFollowsLocale(final String lang, final String expected) {
        LocaleContextHolder.setLocale(Locale.forLanguageTag(lang));

        final var response = handler.handle(new ForbiddenProfileDetailsException());

        assertThat(response.getStatusCode()).isEqualTo(FORBIDDEN);
        assertThat(response.getBody()).containsOnlyKeys("id");
        assertThat(response.getBody().get("id")).containsExactly(expected);
    }

    static Stream<Arguments> forbiddenProfileDeletionMessages() {
        return Stream.of(
                Arguments.of("en", "must be the authenticated profile"),
                Arguments.of("pt", "deve ser o perfil autenticado"),
                Arguments.of("es", "debe ser el perfil autenticado"));
    }

    @ParameterizedTest(name = "lang={0}")
    @MethodSource("forbiddenProfileDeletionMessages")
    @DisplayName("403 de exclusão proibida traduz a chave")
    void forbiddenProfileDeletionFollowsLocale(final String lang, final String expected) {
        LocaleContextHolder.setLocale(Locale.forLanguageTag(lang));

        final var response = handler.handle(new ForbiddenProfileDeletionException());

        assertThat(response.getStatusCode()).isEqualTo(FORBIDDEN);
        assertThat(response.getBody()).containsOnlyKeys("id");
        assertThat(response.getBody().get("id")).containsExactly(expected);
    }

    static Stream<Arguments> forbiddenProfileUpdateMessages() {
        return Stream.of(
                Arguments.of("en", "must be the authenticated profile"),
                Arguments.of("pt", "deve ser o perfil autenticado"),
                Arguments.of("es", "debe ser el perfil autenticado"));
    }

    @ParameterizedTest(name = "lang={0}")
    @MethodSource("forbiddenProfileUpdateMessages")
    @DisplayName("403 de escrita de atributos proibida traduz a chave")
    void forbiddenProfileUpdateFollowsLocale(final String lang, final String expected) {
        LocaleContextHolder.setLocale(Locale.forLanguageTag(lang));

        final var response = handler.handle(new ForbiddenProfileUpdateException());

        assertThat(response.getStatusCode()).isEqualTo(FORBIDDEN);
        assertThat(response.getBody()).containsOnlyKeys("id");
        assertThat(response.getBody().get("id")).containsExactly(expected);
    }

    static Stream<Arguments> forbiddenNoteMessages() {
        return Stream.of(
                Arguments.of("en", "must be the authenticated profile"),
                Arguments.of("pt", "deve ser o perfil autenticado"),
                Arguments.of("es", "debe ser el perfil autenticado"));
    }

    @ParameterizedTest(name = "lang={0}")
    @MethodSource("forbiddenNoteMessages")
    @DisplayName("403 de nota alheia traduz a chave")
    void forbiddenNoteFollowsLocale(final String lang, final String expected) {
        LocaleContextHolder.setLocale(Locale.forLanguageTag(lang));

        final var response = handler.handle(new ForbiddenNoteException());

        assertThat(response.getStatusCode()).isEqualTo(FORBIDDEN);
        assertThat(response.getBody()).containsOnlyKeys("id");
        assertThat(response.getBody().get("id")).containsExactly(expected);
    }

    static Stream<Arguments> forbiddenSubnoteMessages() {
        return Stream.of(
                Arguments.of("en", "must be authorized for this subnote"),
                Arguments.of("pt", "deve estar autorizado nesta subnota"),
                Arguments.of("es", "debe estar autorizado en esta subnota"));
    }

    @ParameterizedTest(name = "lang={0}")
    @MethodSource("forbiddenSubnoteMessages")
    @DisplayName("403 de subnota traduz a chave")
    void forbiddenSubnoteFollowsLocale(final String lang, final String expected) {
        LocaleContextHolder.setLocale(Locale.forLanguageTag(lang));

        final var response = handler.handle(new ForbiddenSubnoteException());

        assertThat(response.getStatusCode()).isEqualTo(FORBIDDEN);
        assertThat(response.getBody()).containsOnlyKeys("id");
        assertThat(response.getBody().get("id")).containsExactly(expected);
    }

    static Stream<Arguments> tooManyAttemptsMessages() {
        return Stream.of(
                Arguments.of("en", "must wait before retrying"),
                Arguments.of("pt", "deve esperar antes de tentar de novo"),
                Arguments.of("es", "debe esperar antes de volver a intentar"));
    }

    @ParameterizedTest(name = "lang={0}")
    @MethodSource("tooManyAttemptsMessages")
    @DisplayName("429 de credenciais traduz a chave e envia Retry-After")
    void tooManyCredentialAttemptsFollowsLocale(final String lang, final String expected) {
        LocaleContextHolder.setLocale(Locale.forLanguageTag(lang));

        final var response = handler.handle(TooManyAttemptsException.forCredentials(Duration.ofMillis(1500)));

        assertThat(response.getStatusCode()).isEqualTo(TOO_MANY_REQUESTS);
        assertThat(response.getHeaders().getFirst("Retry-After")).isEqualTo("2");
        assertThat(response.getBody()).containsOnlyKeys("credentials");
        assertThat(response.getBody().get("credentials")).containsExactly(expected);
    }

    @ParameterizedTest(name = "lang={0}")
    @MethodSource("tooManyAttemptsMessages")
    @DisplayName("429 de refresh traduz a chave e envia Retry-After")
    void tooManyRefreshAttemptsFollowsLocale(final String lang, final String expected) {
        LocaleContextHolder.setLocale(Locale.forLanguageTag(lang));

        final var response = handler.handle(TooManyAttemptsException.forRefreshToken(Duration.ofSeconds(8)));

        assertThat(response.getStatusCode()).isEqualTo(TOO_MANY_REQUESTS);
        assertThat(response.getHeaders().getFirst("Retry-After")).isEqualTo("8");
        assertThat(response.getBody()).containsOnlyKeys("refreshToken");
        assertThat(response.getBody().get("refreshToken")).containsExactly(expected);
    }

    @Test
    @DisplayName("400 de ConstraintViolationException agrupa mensagens já interpoladas")
    void constraintViolationKeepsInterpolatedMessage() {
        final var thrown = catchThrowable(() -> Name.Validation.validate("123"));
        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);

        final var response = handler.handle((ConstraintViolationException) thrown);

        assertThat(response.getStatusCode()).isEqualTo(BAD_REQUEST);
        assertThat(response.getBody()).containsOnlyKeys("name");
        assertThat(response.getBody().get("name")).containsExactly("must be a well-formed name");
    }

    @Test
    @DisplayName("400 de MethodArgumentNotValidException usa a mensagem do FieldError")
    void methodArgumentNotValidUsesFieldErrorMessage() throws Exception {
        final var bindingResult = new BeanPropertyBindingResult(new Object(), "request");
        bindingResult.addError(new FieldError("request", "name", "must be a well-formed name"));
        final var exception = new MethodArgumentNotValidException(mock(MethodParameter.class), bindingResult);

        final var response = handler.handle(exception);

        assertThat(response.getStatusCode()).isEqualTo(BAD_REQUEST);
        assertThat(response.getBody()).containsOnlyKeys("name");
        assertThat(response.getBody().get("name")).containsExactly("must be a well-formed name");
    }

    @Test
    @DisplayName("404 de vínculo inexistente não tem corpo e 409 de par duplicado também não")
    void relationshipNotFoundAndDuplicateHaveEmptyBody() {
        assertThat(handler.handle(new RelationshipNotFoundException()).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(handler.handle(new RelationshipNotFoundException()).getBody()).isNull();
        assertThat(handler.handle(new DuplicateRelationshipException()).getStatusCode()).isEqualTo(CONFLICT);
        assertThat(handler.handle(new DuplicateRelationshipException()).getBody()).isNull();
    }

    @Test
    @DisplayName("400 de type desconhecido interpola o valor e type rejeitado usa a outra chave")
    void invalidRelationshipTypeFollowsTheKey() {
        LocaleContextHolder.setLocale(Locale.ENGLISH);

        final var unknown = handler.handle(InvalidRelationshipTypeException.unknown("FRIEND"));
        final var rejected = handler.handle(InvalidRelationshipTypeException.rejected("PENDING"));

        assertThat(unknown.getStatusCode()).isEqualTo(BAD_REQUEST);
        assertThat(unknown.getBody().get("type")).containsExactly("value not found 'FRIEND' from 'Relationship.Type'");
        assertThat(rejected.getBody().get("type")).containsExactly("must be an allowed type");

        final var profileType = handler.handle(new InvalidProfileTypeException("profileType", "NOPE"));
        final var relationshipType = handler.handle(InvalidRelationshipTypeException.unknown("relationshipType", "FRIEND"));
        assertThat(profileType.getBody()).containsOnlyKeys("profileType");
        assertThat(profileType.getBody().get("profileType"))
                .containsExactly("value not found 'NOPE' from 'Profile.Type'");
        assertThat(relationshipType.getBody()).containsOnlyKeys("relationshipType");
        assertThat(relationshipType.getBody().get("relationshipType"))
                .containsExactly("value not found 'FRIEND' from 'Relationship.Type'");
    }

    @Test
    @DisplayName("400 de VERIFY_EMAIL, 403 de READER e 403 de bloqueio traduzem os campos")
    void relationshipForbiddenAndUnverifiedFollowLocale() {
        LocaleContextHolder.setLocale(Locale.ENGLISH);

        final var unverified = handler.handle(UnverifiedRelationshipException.of(true, true));
        final var reader = handler.handle(ForbiddenRelationshipException.reader());
        final var ends = handler.handle(ForbiddenRelationshipException.notEndpoint());
        final var block = handler.handle(new ForbiddenRelationshipBlockException());

        assertThat(unverified.getStatusCode()).isEqualTo(BAD_REQUEST);
        assertThat(unverified.getBody()).containsOnlyKeys("originId", "targetId");
        assertThat(unverified.getBody().get("originId")).containsExactly("must be a verified profile");
        assertThat(reader.getStatusCode()).isEqualTo(FORBIDDEN);
        assertThat(reader.getBody().get("originId")).containsExactly("must not be a reader");
        assertThat(ends.getBody()).containsOnlyKeys("originId", "targetId");
        assertThat(ends.getBody().get("targetId")).containsExactly("must be an endpoint of the relationship");
        assertThat(block.getStatusCode()).isEqualTo(FORBIDDEN);
        assertThat(block.getBody().get("targetId")).containsExactly("must not block a master");
    }

}
