package com.sajitar.backend.adapter.in.web.controller.token;

import static com.sajitar.backend.settlement.profile.ProfileSettlementFixture.ALICE_EMAIL;
import static com.sajitar.backend.settlement.term.TermSettlementFixture.PREVIOUS_PUBLISHED_ID;
import static com.sajitar.backend.settlement.term.TermSettlementFixture.PUBLISHED_ID;
import static com.sajitar.backend.settlement.profile.ProfileSettlementFixture.ALICE_ID;
import static com.sajitar.backend.settlement.profile.ProfileSettlementFixture.BRUNO_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sajitar.backend.adapter.in.web.Routes;
import com.sajitar.backend.adapter.in.web.controller.IntegrationAuth;
import com.sajitar.backend.adapter.out.mail.RecordingMailer;
import com.sajitar.backend.adapter.out.persistence.checker.CheckerJpaEntity;
import com.sajitar.backend.adapter.out.persistence.checker.CheckerJpaRepository;
import com.sajitar.backend.adapter.out.persistence.profile.ProfileJpaRepository;
import com.sajitar.backend.configuration.JwtProperties;
import com.sajitar.backend.domain.model.checker.Checker;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.model.token.TokenClaims;
import com.sajitar.backend.domain.model.token.TokenUse;
import com.sajitar.backend.domain.port.token.RefreshTokenDecoder;
import com.sajitar.backend.domain.port.token.TokenIssuer;
import com.sajitar.backend.settlement.token.SessionSettlementFixture;

/**
 * Integração do {@link TokenController} com PostgreSQL (perfis) e Redis
 * (sessões). Cada teste começa com o store de sessões limpo.
 */
@SpringBootTest(properties = {
		"sajitar.security.attempt.credentials-max=5",
		"sajitar.security.attempt.credentials-window-seconds=60",
		"sajitar.security.attempt.refresh-max=5",
		"sajitar.security.attempt.refresh-window-seconds=60"
})
@DisplayName("TokenController (integração HTTP + Redis)")
class TokenControllerIntegrationTest {

	private static final String EMAIL = "tokens.nova@example.com";

	private static final String PASSWORD = "senhaSegura1";

	private static final String CHROME_LINUX_UA = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";

	private static final String FIREFOX_WINDOWS_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:121.0) Gecko/20100101 Firefox/121.0";

	private static final String POSTMAN_UA = "PostmanRuntime/7.43.0";

	@Autowired
	private WebApplicationContext webApplicationContext;

	@Autowired
	private StringRedisTemplate redis;

	@Autowired
	private CheckerJpaRepository checkerRepository;

	@Autowired
	private ProfileJpaRepository profileRepository;

	@Autowired(required = false)
	private RecordingMailer recordingMailer;

	@Autowired
	private TokenIssuer tokenIssuer;

	@Autowired
	private RefreshTokenDecoder refreshTokens;

	@Autowired
	private JwtProperties jwtProperties;

	@Autowired
	private JwtEncoder jwtEncoder;

	@Autowired
	private Clock clock;

	private final ObjectMapper objectMapper = new ObjectMapper();

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		SessionSettlementFixture.clear(redis);
		if (recordingMailer != null) {
			recordingMailer.clear();
		}
		mockMvc = IntegrationAuth.withSecurity(webApplicationContext);
	}

	@Nested
	@Transactional
	@DisplayName("POST /tokens/sessions")
	class SignIn {

		@Test
		@DisplayName("200 só com access.bearer quando o refresh não é pedido")
		void returnsAccessOnlyByDefault() throws Exception {
			final var profileId = createProfileReadyForSignIn();

			final MvcResult result = signIn(EMAIL, PASSWORD, false)
					.andExpect(status().isOk())
					.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
					.andExpect(header().string("Cache-Control", containsString("no-store")))
					.andReturn();

			final JsonNode body = objectMapper.readTree(responseBodyUtf8(result));
			assertThat(jsonObjectKeys(body)).containsExactly("access");
			assertThat(jsonObjectKeys(body.get("access"))).containsExactly("bearer");
			assertThat(accessBearer(body).split("\\.")).hasSize(3);
			assertIssuedClaims(accessBearer(body), profileId, "ACCESS");
			assertThat(sessionIdOf(body)).isNotBlank();
		}

		@Test
		@DisplayName("200 com access.bearer e refresh.bearer quando o corpo pede refresh")
		void returnsPairWhenSessionsRefreshRequested() throws Exception {
			final var profileId = createProfileReadyForSignIn();

			final MvcResult result = signIn(EMAIL, PASSWORD, true)
					.andExpect(status().isOk())
					.andReturn();

			final JsonNode body = objectMapper.readTree(responseBodyUtf8(result));
			assertThat(jsonObjectKeys(body)).containsExactlyInAnyOrder("access", "refresh");
			assertThat(jsonObjectKeys(body.get("access"))).containsExactly("bearer");
			assertThat(jsonObjectKeys(body.get("refresh"))).containsExactly("bearer");
			assertThat(refreshBearer(body).split("\\.")).hasSize(3);
			assertIssuedClaims(accessBearer(body), profileId, "ACCESS");
			assertIssuedClaims(refreshBearer(body), profileId, "REFRESH");
		}

		@Test
		@DisplayName("401 quando o access tem sub divergente do profileId da sessão")
		void returns401WhenAccessSubjectDiverges() throws Exception {
			final var profileId = createProfileReadyForSignIn();
			final var issued = IntegrationAuth.openSession(webApplicationContext, profileId, false);
			final var forged = tokenIssuer.reissue(new TokenClaims(
					issued.access().id(),
					TokenUse.ACCESS,
					issued.access().claims().issuedAt(),
					issued.access().claims().expiresAt(),
					BRUNO_ID));

			final MvcResult result = getProfileWith(forged.value())
					.andExpect(status().isUnauthorized())
					.andReturn();

			assertSingleProperty(result, "token", "bearer token");
			getProfileWith(issued.access().value()).andExpect(status().isOk());
		}

		@Test
		@DisplayName("401 quando o JWT antigo com token_use é apresentado")
		void returns401WhenLegacyJwtIsPresented() throws Exception {
			final var profileId = createProfileReadyForSignIn();
			final var issued = IntegrationAuth.openSession(webApplicationContext, profileId, false);
			final var now = clock.instant();
			final var legacy = jwtEncoder.encode(JwtEncoderParameters.from(
					JwsHeader.with(MacAlgorithm.HS256).build(),
					JwtClaimsSet.builder()
							.id(issued.access().id().toString())
							.issuer(jwtProperties.issuer())
							.audience(List.of(jwtProperties.audience()))
							.issuedAt(now)
							.expiresAt(now.plusSeconds(jwtProperties.expirationSeconds()))
							.subject(profileId.toString())
							.claim("token_use", "access")
							.build()))
					.getTokenValue();

			final MvcResult result = getProfileWith(legacy)
					.andExpect(status().isUnauthorized())
					.andReturn();

			assertSingleProperty(result, "token", "bearer token");
		}

		@Test
		@DisplayName("O access emitido autentica nas rotas protegidas")
		void issuedAccessAuthenticatesProtectedRoutes() throws Exception {
			createProfileReadyForSignIn();
			final var token = objectMapper.readTree(responseBodyUtf8(signIn(EMAIL, PASSWORD, false)
					.andExpect(status().isOk())
					.andReturn()))
					.get("access")
					.get("bearer")
					.asText();

			mockMvc.perform(get(Routes.PROFILE + "/" + BRUNO_ID)
					.header("Authorization", "Bearer " + token)
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk());
		}

		@Test
		@DisplayName("400 quando o e-mail é inválido")
		void returns400WhenEmailIsInvalid() throws Exception {
			final MvcResult result = signIn("not-an-email", PASSWORD, false)
					.andExpect(status().isBadRequest())
					.andExpect(header().string("Cache-Control", containsString("no-store")))
					.andReturn();

			assertSingleProperty(result, "email", "well-formed email");
		}

		@Test
		@DisplayName("401 quando o e-mail não existe")
		void returns401WhenEmailIsUnknown() throws Exception {
			final MvcResult result = signIn("ausente@example.com", PASSWORD, false)
					.andExpect(status().isUnauthorized())
					.andReturn();

			assertSingleProperty(result, "credentials", "valid credentials");
		}

		@Test
		@DisplayName("401 quando a senha está errada")
		void returns401WhenPasswordIsWrong() throws Exception {
			final MvcResult result = signIn(ALICE_EMAIL, "senhaErrada1", false)
					.andExpect(status().isUnauthorized())
					.andReturn();

			assertSingleProperty(result, "credentials", "valid credentials");
		}

		@ParameterizedTest(name = "lang={0}")
		@CsvSource({
				"pt, credenciais válidas",
				"es, credenciales válidas"
		})
		@DisplayName("401 traduz credenciais inválidas conforme lang")
		void unauthorizedCredentialsFollowsLang(final String lang, final String expected) throws Exception {
			final MvcResult result = mockMvc.perform(post(Routes.TOKEN + "/sessions")
					.param("lang", lang)
					.contentType(MediaType.APPLICATION_JSON)
					.content(signInBody(ALICE_EMAIL, "senhaErrada1", false))
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isUnauthorized())
					.andReturn();

			assertSingleProperty(result, "credentials", expected);
		}

		@Test
		@DisplayName("403 quando o perfil tem checker VERIFY_EMAIL e o código falta")
		void returns403WhenVerifyEmailCheckerExists() throws Exception {
			createProfile();

			final MvcResult result = signIn(EMAIL, PASSWORD, true)
					.andExpect(status().isForbidden())
					.andReturn();

			assertSingleProperty(result, "email", "verified email");
		}

		@Test
		@DisplayName("400 quando o código de VERIFY_EMAIL está mal formado")
		void returns400WhenVerifyEmailCodeIsMalformed() throws Exception {
			createProfile();

			final MvcResult result = signIn(EMAIL, PASSWORD, false, null, "12a45")
					.andExpect(status().isBadRequest())
					.andReturn();

			assertSingleProperty(result, "code", "6 digits");
		}

		@Test
		@DisplayName("401 quando o código de VERIFY_EMAIL diverge")
		void returns401WhenVerifyEmailCodeIsWrong() throws Exception {
			final var profileId = createProfile();

			final MvcResult result = signIn(EMAIL, PASSWORD, false, null, "000000")
					.andExpect(status().isUnauthorized())
					.andReturn();

			assertSingleProperty(result, "code", "verification code");
			final var remaining = checkerRepository.findByProfileIdAndType(profileId, Checker.Type.VERIFY_EMAIL)
					.orElseThrow();
			assertThat(remaining.getCode()).isNotEqualTo("000000");
		}

		@Test
		@DisplayName("200 no primeiro acesso quando senha e código de VERIFY_EMAIL conferem")
		void returns200WhenVerifyEmailCodeMatches() throws Exception {
			final var profileId = createProfile();
			final var code = checkerRepository.findByProfileIdAndType(profileId, Checker.Type.VERIFY_EMAIL)
					.orElseThrow()
					.getCode();

			signIn(EMAIL, PASSWORD, true, null, code).andExpect(status().isOk());

			assertThat(checkerRepository.findByProfileIdAndType(profileId, Checker.Type.VERIFY_EMAIL)).isEmpty();
		}

		@Test
		@DisplayName("403 quando twoFactor está ligado e o código de SESSIONS falta")
		void returns403WhenTwoFactorCodeIsMissing() throws Exception {
			final var profileId = createProfileReadyForSignIn();
			enableTwoFactor(profileId);

			final MvcResult result = signIn(EMAIL, PASSWORD, false)
					.andExpect(status().isForbidden())
					.andReturn();

			assertSingleProperty(result, "email", "two-factor code");
		}

		@Test
		@DisplayName("403 quando o tipo é MASTER e o código de SESSIONS falta")
		void returns403WhenMasterCodeIsMissing() throws Exception {
			final var profileId = createProfileReadyForSignIn();
			promoteToMaster(profileId);

			final MvcResult result = signIn(EMAIL, PASSWORD, false)
					.andExpect(status().isForbidden())
					.andReturn();

			assertSingleProperty(result, "email", "two-factor code");
		}

		@Test
		@DisplayName("400 quando o código de SESSIONS está mal formado")
		void returns400WhenSignInCodeIsMalformed() throws Exception {
			final var profileId = createProfileReadyForSignIn();
			enableTwoFactor(profileId);
			persistSignInChecker(profileId);

			final MvcResult result = signIn(EMAIL, PASSWORD, false, null, "12a45")
					.andExpect(status().isBadRequest())
					.andReturn();

			assertSingleProperty(result, "code", "6 digits");
		}

		@Test
		@DisplayName("401 quando o checker SESSIONS não existe")
		void returns401WhenSignInCheckerIsMissing() throws Exception {
			final var profileId = createProfileReadyForSignIn();
			enableTwoFactor(profileId);

			final MvcResult result = signIn(EMAIL, PASSWORD, false, null, "123456")
					.andExpect(status().isUnauthorized())
					.andReturn();

			assertSingleProperty(result, "code", "verification code");
		}

		@Test
		@DisplayName("401 quando o código de SESSIONS diverge")
		void returns401WhenSignInCodeIsWrong() throws Exception {
			final var profileId = createProfileReadyForSignIn();
			enableTwoFactor(profileId);
			persistSignInChecker(profileId);

			final MvcResult result = signIn(EMAIL, PASSWORD, false, null, "000000")
					.andExpect(status().isUnauthorized())
					.andReturn();

			assertSingleProperty(result, "code", "verification code");
			final var remaining = checkerRepository.findByProfileIdAndType(profileId, Checker.Type.SESSIONS)
					.orElseThrow();
			assertThat(remaining.getCode()).isNotEqualTo("000000");
		}

		@Test
		@DisplayName("401 quando o SESSIONS tem mais de 30 minutos")
		void returns401WhenSignInCheckerIsExpired() throws Exception {
			final var profileId = createProfileReadyForSignIn();
			enableTwoFactor(profileId);
			persistExpiredSignIn(profileId, "123456");

			final MvcResult result = signIn(EMAIL, PASSWORD, false, null, "123456")
					.andExpect(status().isUnauthorized())
					.andReturn();

			assertSingleProperty(result, "code", "verification code");
			final var remaining = checkerRepository.findByProfileIdAndType(profileId, Checker.Type.SESSIONS)
					.orElseThrow();
			assertThat(remaining.getCode()).isEqualTo("123456");
		}

		@Test
		@DisplayName("200 quando senha e código de SESSIONS conferem")
		void returns200WhenSignInCodeMatches() throws Exception {
			final var profileId = createProfileReadyForSignIn();
			enableTwoFactor(profileId);
			final var code = persistSignInChecker(profileId);

			signIn(EMAIL, PASSWORD, true, null, code).andExpect(status().isOk());

			assertThat(checkerRepository.findByProfileIdAndType(profileId, Checker.Type.SESSIONS)).isEmpty();
		}

		@ParameterizedTest(name = "{0}")
		@ValueSource(strings = { "Basic dXNlcjpwYXNz", "Bearer not-a-jwt" })
		@DisplayName("200 mesmo com Authorization Basic ou Bearer inválido: rota pública ignora o header")
		void ignoresAuthorizationHeader(final String authorization) throws Exception {
			createProfileReadyForSignIn();

			mockMvc.perform(post(Routes.TOKEN + "/sessions")
					.header("Authorization", authorization)
					.contentType(MediaType.APPLICATION_JSON)
					.content(signInBody(EMAIL, PASSWORD, false))
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk());
		}

		@Test
		@DisplayName("403 quando o perfil novo não envia termId")
		void returns403WhenTermIdIsMissing() throws Exception {
			createProfileReadyForSignIn();

			final MvcResult result = signInRaw(signInBodyWithoutTerm(EMAIL, PASSWORD, false, null))
					.andExpect(status().isForbidden())
					.andReturn();

			assertSingleProperty(result, "termId", "present");
		}

		@Test
		@DisplayName("400 quando termId não é um UUID")
		void returns400WhenTermIdIsMalformed() throws Exception {
			createProfileReadyForSignIn();

			final MvcResult result = signInRaw(signInBodyWithTerm(EMAIL, PASSWORD, false, null, "nao-e-uuid"))
					.andExpect(status().isBadRequest())
					.andReturn();

			assertSingleProperty(result, "termId", "UUID");
		}

		@Test
		@DisplayName("401 quando termId não é o vigente")
		void returns401WhenTermIdIsNotCurrent() throws Exception {
			createProfileReadyForSignIn();

			final MvcResult result = signInRaw(
					signInBodyWithTerm(EMAIL, PASSWORD, false, null, PREVIOUS_PUBLISHED_ID.toString()))
					.andExpect(status().isUnauthorized())
					.andReturn();

			assertSingleProperty(result, "termId", "current term");
		}

		@Test
		@DisplayName("403 de termId ausente preserva o código de VERIFY_EMAIL")
		void missingTermIdKeepsVerifyEmailCode() throws Exception {
			final var email = "tokens.term-rollback@example.com";
			final var profileId = createProfile(email);
			final var code = checkerRepository.findByProfileIdAndType(profileId, Checker.Type.VERIFY_EMAIL)
					.orElseThrow()
					.getCode();
			TestTransaction.flagForCommit();
			TestTransaction.end();
			TestTransaction.start();

			signInRaw(signInBodyWithoutTerm(email, PASSWORD, false, code))
					.andExpect(status().isForbidden());
			TestTransaction.flagForRollback();
			TestTransaction.end();
			TestTransaction.start();

			assertThat(checkerRepository.findByProfileIdAndType(profileId, Checker.Type.VERIFY_EMAIL)
					.orElseThrow()
					.getCode()).isEqualTo(code);
			signInRaw(signInBodyWithTerm(email, PASSWORD, false, code, PUBLISHED_ID.toString()))
					.andExpect(status().isOk());

			profileRepository.deleteById(profileId);
			TestTransaction.flagForCommit();
			TestTransaction.end();
			TestTransaction.start();
		}
	}

	@Nested
	@Transactional
	@DisplayName("POST /tokens/sessions/email/verification")
	class Verification {

		@Test
		@DisplayName("204 gira o código e envia o e-mail")
		void returns204RotatesCodeAndSendsMail() throws Exception {
			final var profileId = createProfile();
			final var before = checkerRepository.findByProfileIdAndType(profileId, Checker.Type.VERIFY_EMAIL)
					.orElseThrow();
			final var previousCode = before.getCode();
			if (recordingMailer != null) {
				recordingMailer.clear();
			}

			verifyEmail(EMAIL, PASSWORD).andExpect(status().isNoContent());

			checkerRepository.flush();
			final var after = checkerRepository.findByProfileIdAndType(profileId, Checker.Type.VERIFY_EMAIL)
					.orElseThrow();
			assertThat(after.getCode()).isNotEqualTo(previousCode);
			assertThat(after.getCode()).matches("^[0-9]{6}$");
			if (recordingMailer != null) {
				assertThat(recordingMailer.sent()).hasSize(1);
				final var mail = recordingMailer.sent().getFirst();
				assertThat(mail.to()).isEqualTo(EMAIL);
				assertThat(mail.subject()).doesNotContain(after.getCode());
				assertThat(mail.body()).contains(after.getCode());
				assertThat(mail.body()).doesNotContain(previousCode);
			}
			signIn(EMAIL, PASSWORD, false, null, previousCode).andExpect(status().isUnauthorized());
			signIn(EMAIL, PASSWORD, false, null, after.getCode()).andExpect(status().isOk());
			assertThat(checkerRepository.findByProfileIdAndType(profileId, Checker.Type.VERIFY_EMAIL)).isEmpty();
		}

		@Test
		@DisplayName("204 sem e-mail quando o perfil já está verificado")
		void returns204WhenAlreadyVerified() throws Exception {
			createProfileReadyForSignIn();
			if (recordingMailer != null) {
				recordingMailer.clear();
			}

			verifyEmail(EMAIL, PASSWORD).andExpect(status().isNoContent());

			if (recordingMailer != null) {
				assertThat(recordingMailer.sent()).isEmpty();
			}
		}

		@Test
		@DisplayName("204 em reenvios consecutivos gira o código de novo")
		void returns204OnConsecutiveResends() throws Exception {
			final var profileId = createProfile();
			verifyEmail(EMAIL, PASSWORD).andExpect(status().isNoContent());
			final var first = checkerRepository.findByProfileIdAndType(profileId, Checker.Type.VERIFY_EMAIL)
					.orElseThrow()
					.getCode();

			verifyEmail(EMAIL, PASSWORD).andExpect(status().isNoContent());

			final var second = checkerRepository.findByProfileIdAndType(profileId, Checker.Type.VERIFY_EMAIL)
					.orElseThrow()
					.getCode();
			assertThat(second).isNotEqualTo(first);
		}

		@Test
		@DisplayName("401 quando o e-mail não existe")
		void returns401WhenEmailIsUnknown() throws Exception {
			final MvcResult result = verifyEmail("ausente@example.com", PASSWORD)
					.andExpect(status().isUnauthorized())
					.andReturn();

			assertSingleProperty(result, "credentials", "valid credentials");
		}

		@Test
		@DisplayName("401 quando a senha está errada")
		void returns401WhenPasswordIsWrong() throws Exception {
			createProfile();

			final MvcResult result = verifyEmail(EMAIL, "senhaErrada1")
					.andExpect(status().isUnauthorized())
					.andReturn();

			assertSingleProperty(result, "credentials", "valid credentials");
		}

		@ParameterizedTest(name = "{0}")
		@ValueSource(strings = { "Basic dXNlcjpwYXNz", "Bearer not-a-jwt" })
		@DisplayName("204 mesmo com Authorization Basic ou Bearer inválido: rota pública ignora o header")
		void ignoresAuthorizationHeader(final String authorization) throws Exception {
			createProfile();

			mockMvc.perform(post(Routes.TOKEN + "/sessions/email/verification")
					.header("Authorization", authorization)
					.contentType(MediaType.APPLICATION_JSON)
					.content(verificationBody(EMAIL, PASSWORD))
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNoContent());
		}
	}

	@Nested
	@Transactional
	@DisplayName("POST /tokens/sessions/two-factor")
	class Authentication {

		@Test
		@DisplayName("204 cria o SESSIONS e envia o e-mail quando o segundo fator é obrigatório")
		void returns204CreatesCheckerAndSendsMail() throws Exception {
			final var profileId = createProfileReadyForSignIn();
			enableTwoFactor(profileId);
			if (recordingMailer != null) {
				recordingMailer.clear();
			}

			requestAuthentication(EMAIL, PASSWORD).andExpect(status().isNoContent());

			checkerRepository.flush();
			final var checker = checkerRepository.findByProfileIdAndType(profileId, Checker.Type.SESSIONS)
					.orElseThrow();
			assertThat(checker.getCode()).matches("^[0-9]{6}$");
			if (recordingMailer != null) {
				assertThat(recordingMailer.sent()).hasSize(1);
				final var mail = recordingMailer.sent().getFirst();
				assertThat(mail.to()).isEqualTo(EMAIL);
				assertThat(mail.subject()).doesNotContain(checker.getCode());
				assertThat(mail.body()).contains(checker.getCode());
				assertThat(mail.body()).contains(
						"You have 30 minutes from the first request; after that the code expires and you must start again.");
			}
			signIn(EMAIL, PASSWORD, false, null, checker.getCode()).andExpect(status().isOk());
			assertThat(checkerRepository.findByProfileIdAndType(profileId, Checker.Type.SESSIONS)).isEmpty();
		}

		@Test
		@DisplayName("204 gira o código vigente em pedidos consecutivos")
		void returns204RotatesExistingCode() throws Exception {
			final var profileId = createProfileReadyForSignIn();
			enableTwoFactor(profileId);
			requestAuthentication(EMAIL, PASSWORD).andExpect(status().isNoContent());
			final var first = checkerRepository.findByProfileIdAndType(profileId, Checker.Type.SESSIONS)
					.orElseThrow()
					.getCode();

			requestAuthentication(EMAIL, PASSWORD).andExpect(status().isNoContent());

			final var second = checkerRepository.findByProfileIdAndType(profileId, Checker.Type.SESSIONS)
					.orElseThrow();
			assertThat(second.getCode()).isNotEqualTo(first);
			signIn(EMAIL, PASSWORD, false, null, first).andExpect(status().isUnauthorized());
			signIn(EMAIL, PASSWORD, false, null, second.getCode()).andExpect(status().isOk());
		}

		@Test
		@DisplayName("204 sem e-mail quando o SESSIONS tem mais de 30 minutos")
		void returns204WhenSignInCheckerIsExpired() throws Exception {
			final var profileId = createProfileReadyForSignIn();
			enableTwoFactor(profileId);
			persistExpiredSignIn(profileId, "123456");
			if (recordingMailer != null) {
				recordingMailer.clear();
			}

			requestAuthentication(EMAIL, PASSWORD).andExpect(status().isNoContent());

			if (recordingMailer != null) {
				assertThat(recordingMailer.sent()).isEmpty();
			}
			final var checker = checkerRepository.findByProfileIdAndType(profileId, Checker.Type.SESSIONS)
					.orElseThrow();
			assertThat(checker.getCode()).isEqualTo("123456");
		}

		@Test
		@DisplayName("204 sem e-mail quando o segundo fator não é obrigatório")
		void returns204WhenTwoFactorIsNotRequired() throws Exception {
			createProfileReadyForSignIn();
			if (recordingMailer != null) {
				recordingMailer.clear();
			}

			requestAuthentication(EMAIL, PASSWORD).andExpect(status().isNoContent());

			if (recordingMailer != null) {
				assertThat(recordingMailer.sent()).isEmpty();
			}
		}

		@Test
		@DisplayName("204 sem e-mail quando ainda há VERIFY_EMAIL")
		void returns204WhenVerifyEmailIsPresent() throws Exception {
			final var profileId = createProfile();
			enableTwoFactor(profileId);
			if (recordingMailer != null) {
				recordingMailer.clear();
			}

			requestAuthentication(EMAIL, PASSWORD).andExpect(status().isNoContent());

			assertThat(checkerRepository.findByProfileIdAndType(profileId, Checker.Type.SESSIONS)).isEmpty();
			if (recordingMailer != null) {
				assertThat(recordingMailer.sent()).isEmpty();
			}
		}

		@Test
		@DisplayName("401 quando o e-mail não existe")
		void returns401WhenEmailIsUnknown() throws Exception {
			final MvcResult result = requestAuthentication("ausente@example.com", PASSWORD)
					.andExpect(status().isUnauthorized())
					.andReturn();

			assertSingleProperty(result, "credentials", "valid credentials");
		}

		@Test
		@DisplayName("401 quando a senha está errada")
		void returns401WhenPasswordIsWrong() throws Exception {
			createProfileReadyForSignIn();

			final MvcResult result = requestAuthentication(EMAIL, "senhaErrada1")
					.andExpect(status().isUnauthorized())
					.andReturn();

			assertSingleProperty(result, "credentials", "valid credentials");
		}

		@ParameterizedTest(name = "{0}")
		@ValueSource(strings = { "Basic dXNlcjpwYXNz", "Bearer not-a-jwt" })
		@DisplayName("204 mesmo com Authorization Basic ou Bearer inválido: rota pública ignora o header")
		void ignoresAuthorizationHeader(final String authorization) throws Exception {
			final var profileId = createProfileReadyForSignIn();
			enableTwoFactor(profileId);

			mockMvc.perform(post(Routes.TOKEN + "/sessions/two-factor")
					.header("Authorization", authorization)
					.contentType(MediaType.APPLICATION_JSON)
					.content(verificationBody(EMAIL, PASSWORD))
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNoContent());
		}
	}

	@Nested
	@Transactional
	@DisplayName("POST /tokens/sessions/refresh")
	class Refresh {

		@Test
		@DisplayName("200 com par novo na mesma sessão; o par anterior deixa de valer")
		void rotatesPairKeepingSession() throws Exception {
			final var profileId = createProfileReadyForSignIn();
			final JsonNode first = signInWithRefresh();
			final var sessionId = sessionIdOf(first);

			final MvcResult result = refresh(refreshBearer(first))
					.andExpect(status().isOk())
					.andExpect(header().string("Cache-Control", containsString("no-store")))
					.andReturn();

			final JsonNode rotated = objectMapper.readTree(responseBodyUtf8(result));
			assertThat(jsonObjectKeys(rotated)).containsExactlyInAnyOrder("access", "refresh");
			assertThat(sessionIdOf(rotated)).isEqualTo(sessionId);
			assertThat(accessBearer(rotated)).isNotEqualTo(accessBearer(first));
			assertThat(refreshBearer(rotated)).isNotEqualTo(refreshBearer(first));
			assertIssuedClaims(accessBearer(rotated), profileId, "ACCESS");
			assertIssuedClaims(refreshBearer(rotated), profileId, "REFRESH");
			mockMvc.perform(get(Routes.PROFILE + "/" + BRUNO_ID)
					.header("Authorization", "Bearer " + accessBearer(first))
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isUnauthorized());
			mockMvc.perform(get(Routes.PROFILE + "/" + BRUNO_ID)
					.header("Authorization", "Bearer " + accessBearer(rotated))
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk());
		}

		@Test
		@DisplayName("Retry na janela de graça devolve o mesmo par sucessor")
		void replaysSuccessorWithinGrace() throws Exception {
			createProfileReadyForSignIn();
			final JsonNode first = signInWithRefresh();
			final JsonNode rotated = objectMapper.readTree(responseBodyUtf8(
					refresh(refreshBearer(first)).andExpect(status().isOk()).andReturn()));
			final var sessionId = sessionIdOf(rotated);

			final MvcResult retry = refresh(refreshBearer(first))
					.andExpect(status().isOk())
					.andReturn();

			final JsonNode replayed = objectMapper.readTree(responseBodyUtf8(retry));
			assertThat(jsonObjectKeys(replayed)).containsExactlyInAnyOrder("access", "refresh");
			assertThat(accessBearer(replayed)).isEqualTo(accessBearer(rotated));
			assertThat(refreshBearer(replayed)).isEqualTo(refreshBearer(rotated));
			assertThat(sessionIdOf(replayed)).isEqualTo(sessionId);
		}

		@Test
		@DisplayName("403 no primeiro refresh quando o vínculo ainda não é o vigente")
		void returns403WhenTermIdIsMissing() throws Exception {
			final var profileId = createProfileReadyForSignIn();
			final JsonNode first = signInWithRefresh();
			clearTerm(profileId);

			final MvcResult result = refresh(refreshBearer(first))
					.andExpect(status().isForbidden())
					.andReturn();

			assertSingleProperty(result, "termId", "present");
		}

		@Test
		@DisplayName("400 no primeiro refresh quando termId não é um UUID")
		void returns400WhenTermIdIsMalformed() throws Exception {
			final var profileId = createProfileReadyForSignIn();
			final JsonNode first = signInWithRefresh();
			clearTerm(profileId);

			final MvcResult result = refreshRaw(refreshBearer(first), "nao-e-uuid")
					.andExpect(status().isBadRequest())
					.andReturn();

			assertSingleProperty(result, "termId", "UUID");
		}

		@Test
		@DisplayName("401 no primeiro refresh quando termId não é o vigente")
		void returns401WhenTermIdIsNotCurrent() throws Exception {
			final var profileId = createProfileReadyForSignIn();
			final JsonNode first = signInWithRefresh();
			clearTerm(profileId);

			final MvcResult result = refreshRaw(refreshBearer(first), PREVIOUS_PUBLISHED_ID.toString())
					.andExpect(status().isUnauthorized())
					.andReturn();

			assertSingleProperty(result, "termId", "current term");
		}

		@Test
		@DisplayName("200 no primeiro refresh quando termId é o vigente")
		void acceptsCurrentTermOnRefresh() throws Exception {
			final var profileId = createProfileReadyForSignIn();
			final JsonNode first = signInWithRefresh();
			clearTerm(profileId);

			refreshRaw(refreshBearer(first), PUBLISHED_ID.toString())
					.andExpect(status().isOk());

			assertThat(profileRepository.findById(profileId).orElseThrow().getTermId()).isEqualTo(PUBLISHED_ID);
		}

		@Test
		@DisplayName("Retry na graça ignora termId mal formado")
		void graceRetryIgnoresMalformedTermId() throws Exception {
			final var profileId = createProfileReadyForSignIn();
			final JsonNode first = signInWithRefresh();
			final JsonNode rotated = objectMapper.readTree(responseBodyUtf8(
					refresh(refreshBearer(first)).andExpect(status().isOk()).andReturn()));
			clearTerm(profileId);

			final MvcResult retry = refreshRaw(refreshBearer(first), "nao-e-uuid")
					.andExpect(status().isOk())
					.andReturn();

			final JsonNode replayed = objectMapper.readTree(responseBodyUtf8(retry));
			assertThat(accessBearer(replayed)).isEqualTo(accessBearer(rotated));
			assertThat(refreshBearer(replayed)).isEqualTo(refreshBearer(rotated));
		}

		@Test
		@DisplayName("400 quando o refreshToken está em branco")
		void returns400WhenRefreshTokenIsBlank() throws Exception {
			final MvcResult result = refresh("   ")
					.andExpect(status().isBadRequest())
					.andReturn();

			assertSingleProperty(result, "refreshToken", "blank");
		}

		@Test
		@DisplayName("401 quando o refreshToken é lixo")
		void returns401WhenRefreshTokenIsGarbage() throws Exception {
			final MvcResult result = refresh("not-a-jwt")
					.andExpect(status().isUnauthorized())
					.andReturn();

			assertSingleProperty(result, "refreshToken", "refresh token");
		}

		@Test
		@DisplayName("401 quando o access é enviado no lugar do refresh")
		void returns401WhenAccessTokenIsUsedAsRefresh() throws Exception {
			createProfileReadyForSignIn();
			final var access = accessBearer(signInWithRefresh());

			final MvcResult result = refresh(access)
					.andExpect(status().isUnauthorized())
					.andReturn();

			assertSingleProperty(result, "refreshToken", "refresh token");
		}

		@Test
		@DisplayName("401 quando o refresh tem sub divergente; a sessão permanece")
		void returns401WhenRefreshSubjectDiverges() throws Exception {
			createProfileReadyForSignIn();
			final JsonNode signedIn = signInWithRefresh();
			final var decoder = NimbusJwtDecoder.withSecretKey(
					new SecretKeySpec(jwtProperties.secret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"))
					.macAlgorithm(MacAlgorithm.HS256)
					.build();
			final var jwt = decoder.decode(refreshBearer(signedIn));
			final var forged = tokenIssuer.reissue(new TokenClaims(
					UUID.fromString(jwt.getId()),
					TokenUse.REFRESH,
					jwt.getIssuedAt(),
					jwt.getExpiresAt(),
					BRUNO_ID));

			final MvcResult result = refresh(forged.value())
					.andExpect(status().isUnauthorized())
					.andReturn();

			assertSingleProperty(result, "refreshToken", "refresh token");
			refresh(refreshBearer(signedIn)).andExpect(status().isOk());
		}

		@Test
		@DisplayName("401 quando o tombstone da graça omite profileId; a sessão permanece")
		void returns401WhenTombstoneOmitsProfileId() throws Exception {
			createProfileReadyForSignIn();
			final JsonNode first = signInWithRefresh();
			final JsonNode rotated = objectMapper.readTree(responseBodyUtf8(
					refresh(refreshBearer(first)).andExpect(status().isOk()).andReturn()));
			redis.opsForHash().delete("tomb:" + refreshTokens.refreshId(refreshBearer(first)), "profileId");

			final MvcResult result = refresh(refreshBearer(first))
					.andExpect(status().isUnauthorized())
					.andReturn();

			assertSingleProperty(result, "refreshToken", "refresh token");
			listSessions(accessBearer(rotated)).andExpect(status().isOk());
		}

		@Test
		@DisplayName("401 quando o refresh é válido mas não tem sessão no store")
		void returns401WhenRefreshHasNoSession() throws Exception {
			final var dangling = IntegrationAuth.danglingRefreshToken(webApplicationContext);

			final MvcResult result = refresh(dangling)
					.andExpect(status().isUnauthorized())
					.andReturn();

			assertSingleProperty(result, "refreshToken", "refresh token");
		}

		@Test
		@DisplayName("403 quando o perfil ganhou checker VERIFY_EMAIL depois do sessions")
		void returns403WhenVerifyEmailCheckerExists() throws Exception {
			final var profileId = createProfileReadyForSignIn();
			final JsonNode signedIn = signInWithRefresh();
			persistVerifyEmailChecker(profileId);

			final MvcResult result = refresh(refreshBearer(signedIn))
					.andExpect(status().isForbidden())
					.andReturn();

			assertSingleProperty(result, "email", "verified email");
		}

		@Test
		@DisplayName("200 mesmo com checker SESSIONS presente")
		void returns200WhenSignInCheckerExists() throws Exception {
			final var profileId = createProfileReadyForSignIn();
			final JsonNode signedIn = signInWithRefresh();
			persistSignInChecker(profileId);

			refresh(refreshBearer(signedIn)).andExpect(status().isOk());
		}

		@ParameterizedTest(name = "{0}")
		@ValueSource(strings = { "Basic dXNlcjpwYXNz", "Bearer not-a-jwt" })
		@DisplayName("200 mesmo com Authorization Basic ou Bearer inválido: rota pública ignora o header")
		void ignoresAuthorizationHeader(final String authorization) throws Exception {
			createProfileReadyForSignIn();
			final JsonNode signedIn = signInWithRefresh();

			mockMvc.perform(post(Routes.TOKEN + "/sessions/refresh")
					.header("Authorization", authorization)
					.contentType(MediaType.APPLICATION_JSON)
					.content(refreshBody(refreshBearer(signedIn)))
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk());
		}

		private JsonNode signInWithRefresh() throws Exception {
			return objectMapper.readTree(responseBodyUtf8(
					signIn(EMAIL, PASSWORD, true).andExpect(status().isOk()).andReturn()));
		}
	}

	@Nested
	@Transactional
	@DisplayName("GET /tokens")
	class Sessions {

		@Test
		@DisplayName("200 com as sessões do perfil, marcando só a do Bearer como corrente")
		void listsSessionsMarkingTheCurrentOne() throws Exception {
			createProfileReadyForSignIn();
			final JsonNode first = signedIn(false);
			final JsonNode second = signedIn(false);

			final MvcResult result = listSessions(accessBearer(second))
					.andExpect(status().isOk())
					.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
					.andExpect(header().string("Cache-Control", containsString("no-store")))
					.andReturn();

			final JsonNode body = objectMapper.readTree(responseBodyUtf8(result));
			assertThat(jsonObjectKeys(body)).containsExactly("content");
			final JsonNode content = body.get("content");
			assertThat(content.size()).isEqualTo(2);
			assertThat(jsonObjectKeys(content.get(0))).containsExactlyInAnyOrder("id", "current");
			assertThat(sessionIds(content)).containsExactly(
					sessionIdOf(first),
					sessionIdOf(second));
			assertThat(currentSessionIds(content)).containsExactly(sessionIdOf(second));
		}

		@Test
		@DisplayName("Rotação mantém a sessão na listagem, com o novo access ainda corrente")
		void keepsSessionAfterRotation() throws Exception {
			createProfileReadyForSignIn();
			final JsonNode signedIn = signedIn(true);
			final var sessionId = sessionIdOf(signedIn);
			final JsonNode rotated = objectMapper.readTree(responseBodyUtf8(
					refresh(refreshBearer(signedIn)).andExpect(status().isOk()).andReturn()));

			final MvcResult result = listSessions(accessBearer(rotated))
					.andExpect(status().isOk())
					.andReturn();

			final JsonNode content = objectMapper.readTree(responseBodyUtf8(result)).get("content");
			assertThat(content.size()).isEqualTo(1);
			assertThat(currentSessionIds(content)).containsExactly(sessionId);
		}

		@Test
		@DisplayName("200 inclui client quando o sessions mandou User-Agent")
		void includesParsedClientWhenUserAgentIsPresent() throws Exception {
			createProfileReadyForSignIn();
			final JsonNode signedIn = objectMapper.readTree(responseBodyUtf8(
					signIn(EMAIL, PASSWORD, false, CHROME_LINUX_UA).andExpect(status().isOk()).andReturn()));

			final MvcResult result = listSessions(accessBearer(signedIn))
					.andExpect(status().isOk())
					.andReturn();

			final JsonNode item = objectMapper.readTree(responseBodyUtf8(result)).get("content").get(0);
			assertThat(jsonObjectKeys(item)).containsExactlyInAnyOrder("id", "current", "client");
			assertThat(item.get("client").get("name").asText()).isEqualTo("Chrome");
			assertThat(item.get("client").get("os").asText()).isEqualTo("Linux");
			assertThat(item.get("client").get("device").asText()).isEqualTo("desktop");
		}

		@Test
		@DisplayName("200 omite client quando o sessions não mandou User-Agent")
		void omitsClientWhenUserAgentIsAbsent() throws Exception {
			createProfileReadyForSignIn();
			final JsonNode signedIn = signedIn(false);

			final MvcResult result = listSessions(accessBearer(signedIn))
					.andExpect(status().isOk())
					.andReturn();

			assertThat(jsonObjectKeys(objectMapper.readTree(responseBodyUtf8(result)).get("content").get(0)))
					.containsExactlyInAnyOrder("id", "current");
		}

		@Test
		@DisplayName("Refresh troca o client da sessão pelo User-Agent daquela requisição")
		void refreshOverwritesClient() throws Exception {
			createProfileReadyForSignIn();
			final JsonNode signedIn = objectMapper.readTree(responseBodyUtf8(
					signIn(EMAIL, PASSWORD, true, CHROME_LINUX_UA).andExpect(status().isOk()).andReturn()));
			final JsonNode rotated = objectMapper.readTree(responseBodyUtf8(
					refresh(refreshBearer(signedIn), FIREFOX_WINDOWS_UA)
							.andExpect(status().isOk())
							.andReturn()));

			final JsonNode item = objectMapper.readTree(responseBodyUtf8(
					listSessions(accessBearer(rotated)).andExpect(status().isOk()).andReturn()))
					.get("content")
					.get(0);
			assertThat(item.get("client").get("name").asText()).isEqualTo("Firefox");
			assertThat(item.get("client").get("os").asText()).isEqualTo("Windows NT");
		}

		@Test
		@DisplayName("200 inclui client do Postman quando o sessions mandou PostmanRuntime")
		void includesPostmanClientWhenUserAgentIsPostmanRuntime() throws Exception {
			createProfileReadyForSignIn();
			final JsonNode signedIn = objectMapper.readTree(responseBodyUtf8(
					signIn(EMAIL, PASSWORD, false, POSTMAN_UA).andExpect(status().isOk()).andReturn()));

			final JsonNode item = objectMapper.readTree(responseBodyUtf8(
					listSessions(accessBearer(signedIn)).andExpect(status().isOk()).andReturn()))
					.get("content")
					.get(0);
			assertThat(item.get("client").get("name").asText()).isEqualTo("Postman Runtime");
			assertThat(item.get("client").get("device").asText()).isEqualTo("unknown");
		}

		@Test
		@DisplayName("401 sem Bearer")
		void returns401WithoutBearer() throws Exception {
			final MvcResult result = mockMvc.perform(get(Routes.TOKEN + "/sessions").accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isUnauthorized())
					.andReturn();

			assertSingleProperty(result, "token", "bearer token");
		}

		@Test
		@DisplayName("401 quando o access já foi encerrado")
		void returns401WhenAccessWasSignedOut() throws Exception {
			createProfileReadyForSignIn();
			final JsonNode signedIn = signedIn(false);
			signOut(accessBearer(signedIn), signOutBody(null, sessionIdOf(signedIn)))
					.andExpect(status().isNoContent());

			listSessions(accessBearer(signedIn)).andExpect(status().isUnauthorized());
		}
	}

	@Nested
	@Transactional
	@DisplayName("POST /tokens/sessions/signout")
	class SignOut {

		@Test
		@DisplayName("204 só com o Bearer quando a lista é a própria sessão; o par deixa de valer")
		void closesCurrentSessionWithoutPassword() throws Exception {
			createProfileReadyForSignIn();
			final JsonNode signedIn = signedIn(true);

			signOut(accessBearer(signedIn), signOutBody(null, sessionIdOf(signedIn)))
					.andExpect(status().isNoContent())
					.andExpect(content().string(""));

			getProfileWith(accessBearer(signedIn)).andExpect(status().isUnauthorized());
			refresh(refreshBearer(signedIn)).andExpect(status().isUnauthorized());
		}

		@Test
		@DisplayName("204 com a senha quando a lista inclui outra sessão")
		void closesAnotherSessionWithPassword() throws Exception {
			createProfileReadyForSignIn();
			final JsonNode other = signedIn(false);
			final JsonNode current = signedIn(false);

			signOut(accessBearer(current), signOutBody(PASSWORD, sessionIdOf(other)))
					.andExpect(status().isNoContent());

			getProfileWith(accessBearer(other)).andExpect(status().isUnauthorized());
			getProfileWith(accessBearer(current)).andExpect(status().isOk());
		}

		@Test
		@DisplayName("400 quando a lista de sessões vem vazia")
		void returns400WhenIdsAreEmpty() throws Exception {
			createProfileReadyForSignIn();
			final JsonNode signedIn = signedIn(false);

			final MvcResult result = signOut(accessBearer(signedIn), "{\"ids\": []}")
					.andExpect(status().isBadRequest())
					.andReturn();

			assertSingleProperty(result, "ids", "empty");
		}

		@Test
		@DisplayName("400 quando a senha é exigida e não vem no corpo")
		void returns400WhenPasswordIsRequiredAndAbsent() throws Exception {
			createProfileReadyForSignIn();
			final JsonNode signedIn = signedIn(false);

			final MvcResult result = signOut(
					accessBearer(signedIn),
					signOutBody(null, UUID.randomUUID().toString()))
					.andExpect(status().isBadRequest())
					.andReturn();

			assertSingleProperty(result, "password", "null");
		}

		@Test
		@DisplayName("401 quando a senha exigida não confere, sem revelar a sessão alheia")
		void returns401WhenPasswordDoesNotMatch() throws Exception {
			createProfileReadyForSignIn();
			final JsonNode other = signedIn(false);
			final JsonNode current = signedIn(false);

			final MvcResult result = signOut(
					accessBearer(current),
					signOutBody("senhaErrada1", sessionIdOf(other)))
					.andExpect(status().isUnauthorized())
					.andReturn();

			assertSingleProperty(result, "credentials", "valid credentials");
			getProfileWith(accessBearer(other)).andExpect(status().isOk());
		}

		@Test
		@DisplayName("404 sem corpo quando algum id não é sessão ativa do perfil; nada é encerrado")
		void returns404WhenAnyIdIsNotAnActiveSession() throws Exception {
			createProfileReadyForSignIn();
			final JsonNode signedIn = signedIn(false);

			signOut(
					accessBearer(signedIn),
					signOutBody(PASSWORD, sessionIdOf(signedIn), UUID.randomUUID().toString()))
					.andExpect(status().isNotFound())
					.andExpect(content().string(""));

			getProfileWith(accessBearer(signedIn)).andExpect(status().isOk());
		}

		@Test
		@DisplayName("404 quando o id é de sessão de outro perfil")
		void returns404WhenSessionBelongsToAnotherProfile() throws Exception {
			createProfileReadyForSignIn();
			final JsonNode signedIn = signedIn(false);
			final var foreign = IntegrationAuth.openSession(webApplicationContext, ALICE_ID, false);

			signOut(accessBearer(signedIn), signOutBody(PASSWORD, foreign.sessionId().toString()))
					.andExpect(status().isNotFound());

			getProfileWith(foreign.access().value()).andExpect(status().isOk());
		}

		@Test
		@DisplayName("401 sem Bearer")
		void returns401WithoutBearer() throws Exception {
			final MvcResult result = mockMvc.perform(post(Routes.TOKEN + "/sessions/signout")
					.contentType(MediaType.APPLICATION_JSON)
					.content(signOutBody(null, UUID.randomUUID().toString()))
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isUnauthorized())
					.andReturn();

			assertSingleProperty(result, "token", "bearer token");
		}
	}

	@Nested
	@Transactional
	@DisplayName("Limite de tentativas")
	class Throttle {

		@Test
		@DisplayName("429 no sessions depois do teto, com Retry-After, mesmo para e-mail inexistente")
		void signInReturns429WhenLimitIsExceeded() throws Exception {
			MvcResult last = null;
			for (int i = 0; i < 6; i++) {
				last = signIn("ausente@example.com", PASSWORD, false).andReturn();
			}

			assertThat(last.getResponse().getStatus()).isEqualTo(429);
			assertThat(Integer.parseInt(last.getResponse().getHeader(HttpHeaders.RETRY_AFTER))).isPositive();
			assertSingleProperty(last, "credentials", "wait");
		}

		@Test
		@DisplayName("429 no reenvio depois do teto, com Retry-After, mesmo para e-mail inexistente")
		void verificationReturns429WhenLimitIsExceeded() throws Exception {
			MvcResult last = null;
			for (int i = 0; i < 6; i++) {
				last = verifyEmail("ausente.verification@example.com", PASSWORD).andReturn();
			}

			assertThat(last.getResponse().getStatus()).isEqualTo(429);
			assertThat(Integer.parseInt(last.getResponse().getHeader(HttpHeaders.RETRY_AFTER))).isPositive();
			assertSingleProperty(last, "credentials", "wait");
		}

		@Test
		@DisplayName("429 no pedido de SESSIONS depois do teto, com Retry-After, mesmo para e-mail inexistente")
		void authenticationReturns429WhenLimitIsExceeded() throws Exception {
			MvcResult last = null;
			for (int i = 0; i < 6; i++) {
				last = requestAuthentication("ausente.authentication@example.com", PASSWORD).andReturn();
			}

			assertThat(last.getResponse().getStatus()).isEqualTo(429);
			assertThat(Integer.parseInt(last.getResponse().getHeader(HttpHeaders.RETRY_AFTER))).isPositive();
			assertSingleProperty(last, "credentials", "wait");
		}

		@Test
		@DisplayName("429 no refresh depois do teto, com Retry-After, mesmo com token lixo")
		void refreshReturns429WhenLimitIsExceeded() throws Exception {
			MvcResult last = null;
			for (int i = 0; i < 6; i++) {
				last = refresh("not-a-jwt").andReturn();
			}

			assertThat(last.getResponse().getStatus()).isEqualTo(429);
			assertThat(Integer.parseInt(last.getResponse().getHeader(HttpHeaders.RETRY_AFTER))).isPositive();
			assertSingleProperty(last, "refreshToken", "wait");
		}

		@Test
		@DisplayName("429 no signout com senha reaproveita o contador já estourado do sessions")
		void signOutReturns429WhenSignInAlreadyExceededTheLimit() throws Exception {
			createProfileReadyForSignIn();
			final JsonNode other = signedIn(false);
			final JsonNode current = signedIn(false);
			for (int i = 0; i < 3; i++) {
				signIn("ausente" + i + "@example.com", PASSWORD, false).andExpect(status().isUnauthorized());
			}

			final MvcResult result = signOut(
					accessBearer(current),
					signOutBody(PASSWORD, sessionIdOf(other)))
					.andExpect(status().isTooManyRequests())
					.andReturn();

			assertThat(Integer.parseInt(result.getResponse().getHeader(HttpHeaders.RETRY_AFTER))).isPositive();
			assertSingleProperty(result, "credentials", "wait");
		}
	}

	private JsonNode signedIn(final boolean refresh) throws Exception {
		return objectMapper.readTree(responseBodyUtf8(
				signIn(EMAIL, PASSWORD, refresh).andExpect(status().isOk()).andReturn()));
	}

	private static String accessBearer(final JsonNode body) {
		return body.get("access").get("bearer").asText();
	}

	private static String refreshBearer(final JsonNode body) {
		return body.get("refresh").get("bearer").asText();
	}

	private String sessionIdOf(final JsonNode signedIn) throws Exception {
		final JsonNode content = objectMapper.readTree(responseBodyUtf8(
				listSessions(accessBearer(signedIn)).andExpect(status().isOk()).andReturn()))
				.get("content");
		return currentSessionIds(content).get(0);
	}

	private void assertIssuedClaims(final String compact, final UUID profileId, final String type) {
		final var decoder = NimbusJwtDecoder.withSecretKey(
				new SecretKeySpec(jwtProperties.secret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"))
				.macAlgorithm(MacAlgorithm.HS256)
				.build();
		final var jwt = decoder.decode(compact);
		assertThat(jwt.getSubject()).isEqualTo(profileId.toString());
		assertThat(jwt.getClaimAsString("type")).isEqualTo(type);
		assertThat(jwt.getAudience()).containsExactly(jwtProperties.audience());
		assertThat(jwt.getIssuedAt()).isNotNull();
		assertThat(jwt.getClaimAsString("token_use")).isNull();
	}

	private UUID createProfile() throws Exception {
		return createProfile(EMAIL);
	}

	private UUID createProfile(final String email) throws Exception {
		final var nick = email.substring(0, email.indexOf('@')).replaceAll("[^a-z0-9._]", "");
		final MvcResult created = mockMvc.perform(post(Routes.PROFILE)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "type": "READER",
						  "name": "Zaida Tokens",
						  "nick": "%s",
						  "description": "Perfil para os testes de /tokens.",
						  "birthday": "1990-01-01",
						  "email": "%s",
						  "password": "%s"
						}
						""".formatted(nick, email, PASSWORD))
				.accept(MediaType.APPLICATION_JSON))
				.andExpect(status().isOk())
				.andReturn();
		return UUID.fromString(objectMapper.readTree(responseBodyUtf8(created)).get("id").asText());
	}

	private UUID createProfileReadyForSignIn() throws Exception {
		final var profileId = createProfile();
		removeVerifyEmailChecker(profileId);
		return profileId;
	}

	private void removeVerifyEmailChecker(final UUID profileId) {
		checkerRepository.findByProfileIdAndType(profileId, Checker.Type.VERIFY_EMAIL)
				.ifPresent(entity -> checkerRepository.deleteById(entity.getId()));
		checkerRepository.flush();
	}

	private void persistVerifyEmailChecker(final UUID profileId) {
		final var checker = Checker.create(profileId, Checker.Type.VERIFY_EMAIL);
		checkerRepository.save(CheckerJpaEntity.builder()
				.id(checker.id())
				.profileId(checker.profileId())
				.type(checker.type())
				.code(checker.code())
				.payload(checker.payload())
				.build());
		checkerRepository.flush();
	}

	private String persistSignInChecker(final UUID profileId) {
		final var checker = Checker.create(profileId, Checker.Type.SESSIONS);
		checkerRepository.save(CheckerJpaEntity.builder()
				.id(checker.id())
				.profileId(checker.profileId())
				.type(checker.type())
				.code(checker.code())
				.payload(checker.payload())
				.build());
		checkerRepository.flush();
		return checker.code();
	}

	private void persistExpiredSignIn(final UUID profileId, final String code) {
		checkerRepository.save(CheckerJpaEntity.builder()
				.id(Checker.uuidV7At(Instant.now().minus(Duration.ofMinutes(31))))
				.profileId(profileId)
				.type(Checker.Type.SESSIONS)
				.code(code)
				.build());
		checkerRepository.flush();
	}

	private void enableTwoFactor(final UUID profileId) {
		final var profile = profileRepository.findById(profileId).orElseThrow();
		profile.setTwoFactor(true);
		profileRepository.saveAndFlush(profile);
	}

	private void promoteToMaster(final UUID profileId) {
		final var profile = profileRepository.findById(profileId).orElseThrow();
		profile.setType(Profile.Type.MASTER);
		profile.setTwoFactor(true);
		profileRepository.saveAndFlush(profile);
	}

	private org.springframework.test.web.servlet.ResultActions signIn(
			final String email,
			final String password,
			final boolean refresh) throws Exception {
		return signIn(email, password, refresh, null);
	}

	private org.springframework.test.web.servlet.ResultActions signIn(
			final String email,
			final String password,
			final boolean refresh,
			final String userAgent) throws Exception {
		return signIn(email, password, refresh, userAgent, null);
	}

	private org.springframework.test.web.servlet.ResultActions signIn(
			final String email,
			final String password,
			final boolean refresh,
			final String userAgent,
			final String code) throws Exception {
		var request = post(Routes.TOKEN + "/sessions")
				.contentType(MediaType.APPLICATION_JSON)
				.content(signInBody(email, password, refresh, code))
				.accept(MediaType.APPLICATION_JSON);
		if (userAgent != null) {
			request = request.header(HttpHeaders.USER_AGENT, userAgent);
		}
		return mockMvc.perform(request);
	}

	private org.springframework.test.web.servlet.ResultActions verifyEmail(
			final String email,
			final String password) throws Exception {
		return mockMvc.perform(post(Routes.TOKEN + "/sessions/email/verification")
				.contentType(MediaType.APPLICATION_JSON)
				.content(verificationBody(email, password))
				.accept(MediaType.APPLICATION_JSON));
	}

	private org.springframework.test.web.servlet.ResultActions requestAuthentication(
			final String email,
			final String password) throws Exception {
		return mockMvc.perform(post(Routes.TOKEN + "/sessions/two-factor")
				.contentType(MediaType.APPLICATION_JSON)
				.content(verificationBody(email, password))
				.accept(MediaType.APPLICATION_JSON));
	}

	private org.springframework.test.web.servlet.ResultActions refresh(final String refreshToken) throws Exception {
		return refresh(refreshToken, null);
	}

	private org.springframework.test.web.servlet.ResultActions refresh(
			final String refreshToken,
			final String userAgent) throws Exception {
		var request = post(Routes.TOKEN + "/sessions/refresh")
				.contentType(MediaType.APPLICATION_JSON)
				.content(refreshBody(refreshToken))
				.accept(MediaType.APPLICATION_JSON);
		if (userAgent != null) {
			request = request.header(HttpHeaders.USER_AGENT, userAgent);
		}
		return mockMvc.perform(request);
	}

	private org.springframework.test.web.servlet.ResultActions listSessions(final String accessToken) throws Exception {
		return mockMvc.perform(get(Routes.TOKEN + "/sessions")
				.header("Authorization", "Bearer " + accessToken)
				.accept(MediaType.APPLICATION_JSON));
	}

	private org.springframework.test.web.servlet.ResultActions signOut(
			final String accessToken,
			final String body) throws Exception {
		return mockMvc.perform(post(Routes.TOKEN + "/sessions/signout")
				.header("Authorization", "Bearer " + accessToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content(body)
				.accept(MediaType.APPLICATION_JSON));
	}

	private org.springframework.test.web.servlet.ResultActions getProfileWith(final String accessToken) throws Exception {
		return mockMvc.perform(get(Routes.PROFILE + "/" + BRUNO_ID)
				.header("Authorization", "Bearer " + accessToken)
				.accept(MediaType.APPLICATION_JSON));
	}

	private static String signInBody(final String email, final String password, final boolean refresh) {
		return signInBody(email, password, refresh, null);
	}

	private static String signInBody(
			final String email,
			final String password,
			final boolean refresh,
			final String code) {
		return signInBodyWithTerm(email, password, refresh, code, PUBLISHED_ID.toString());
	}

	private static String signInBodyWithoutTerm(
			final String email,
			final String password,
			final boolean refresh,
			final String code) {
		if (code == null) {
			return """
					{
					  "email": "%s",
					  "password": "%s",
					  "refresh": %s
					}
					""".formatted(email, password, refresh);
		}
		return """
				{
				  "email": "%s",
				  "password": "%s",
				  "refresh": %s,
				  "code": "%s"
				}
				""".formatted(email, password, refresh, code);
	}

	private static String signInBodyWithTerm(
			final String email,
			final String password,
			final boolean refresh,
			final String code,
			final String termId) {
		if (code == null) {
			return """
					{
					  "email": "%s",
					  "password": "%s",
					  "refresh": %s,
					  "termId": "%s"
					}
					""".formatted(email, password, refresh, termId);
		}
		return """
				{
				  "email": "%s",
				  "password": "%s",
				  "refresh": %s,
				  "code": "%s",
				  "termId": "%s"
				}
				""".formatted(email, password, refresh, code, termId);
	}

	private org.springframework.test.web.servlet.ResultActions signInRaw(final String body) throws Exception {
		return mockMvc.perform(post(Routes.TOKEN + "/sessions")
				.contentType(MediaType.APPLICATION_JSON)
				.content(body)
				.accept(MediaType.APPLICATION_JSON));
	}

	private org.springframework.test.web.servlet.ResultActions refreshRaw(
			final String refreshToken, final String termId) throws Exception {
		return mockMvc.perform(post(Routes.TOKEN + "/sessions/refresh")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "refreshToken": "%s",
						  "termId": "%s"
						}
						""".formatted(refreshToken, termId))
				.accept(MediaType.APPLICATION_JSON));
	}

	private void clearTerm(final UUID profileId) {
		final var profile = profileRepository.findById(profileId).orElseThrow();
		profile.setTermId(null);
		profileRepository.saveAndFlush(profile);
	}

	private static String verificationBody(final String email, final String password) {
		return """
				{
				  "email": "%s",
				  "password": "%s"
				}
				""".formatted(email, password);
	}

	private static String refreshBody(final String refreshToken) {
		return """
				{
				  "refreshToken": "%s"
				}
				""".formatted(refreshToken);
	}

	private static String signOutBody(final String password, final String... sessionIds) {
		final var ids = Stream.of(sessionIds).map("\"%s\""::formatted).collect(Collectors.joining(", "));
		if (password == null) {
			return """
					{
					  "ids": [%s]
					}
					""".formatted(ids);
		}
		return """
				{
				  "ids": [%s],
				  "password": "%s"
				}
				""".formatted(ids, password);
	}

	private static List<String> sessionIds(final JsonNode content) {
		return StreamSupport.stream(content.spliterator(), false)
				.map(item -> item.get("id").asText())
				.toList();
	}

	private static List<String> currentSessionIds(final JsonNode content) {
		return StreamSupport.stream(content.spliterator(), false)
				.filter(item -> item.get("current").asBoolean())
				.map(item -> item.get("id").asText())
				.toList();
	}

	private void assertSingleProperty(final MvcResult result, final String property, final String messageSubstring)
			throws Exception {
		assertThat(result.getResponse().getContentType()).contains("json");
		final JsonNode root = objectMapper.readTree(responseBodyUtf8(result));
		assertThat(jsonObjectKeys(root)).containsExactly(property);
		assertThat(root.get(property).get(0).asText()).contains(messageSubstring);
	}

	private static String responseBodyUtf8(final MvcResult result) {
		return new String(result.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
	}

	private static Set<String> jsonObjectKeys(final JsonNode node) {
		final var keys = new HashSet<String>();
		node.fieldNames().forEachRemaining(keys::add);
		return keys;
	}

}
