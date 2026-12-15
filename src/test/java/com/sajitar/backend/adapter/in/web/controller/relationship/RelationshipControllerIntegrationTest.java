package com.sajitar.backend.adapter.in.web.controller.relationship;

import static com.sajitar.backend.settlement.profile.ProfileSettlementFixture.ALICE_ID;
import static com.sajitar.backend.settlement.profile.ProfileSettlementFixture.BRUNO_ID;
import static com.sajitar.backend.settlement.profile.ProfileSettlementFixture.CARLA_ID;
import static com.sajitar.backend.settlement.profile.ProfileSettlementFixture.DANIEL_ID;
import static com.sajitar.backend.settlement.profile.ProfileSettlementFixture.UNKNOWN_ID;
import static com.sajitar.backend.settlement.relationship.RelationshipSettlementFixture.NATALIA_ID;
import static com.sajitar.backend.settlement.relationship.RelationshipSettlementFixture.OTAVIO_ID;
import static com.sajitar.backend.settlement.relationship.RelationshipSettlementFixture.PATRICIA_ID;
import static com.sajitar.backend.settlement.relationship.RelationshipSettlementFixture.RICARDO_ID;
import static com.sajitar.backend.settlement.relationship.RelationshipSettlementFixture.SOFIA_ID;
import static com.sajitar.backend.settlement.relationship.RelationshipSettlementFixture.THIAGO_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sajitar.backend.adapter.in.web.Routes;
import com.sajitar.backend.adapter.in.web.controller.IntegrationAuth;
import com.sajitar.backend.adapter.out.persistence.checker.CheckerJpaEntity;
import com.sajitar.backend.adapter.out.persistence.checker.CheckerJpaRepository;
import com.sajitar.backend.domain.model.checker.Checker;

import jakarta.persistence.EntityManager;

/**
 * Integração do relacionamento com a massa {@code classpath:settlement/relationship.sql}.
 */
@SpringBootTest
@DisplayName("RelationshipController (integração HTTP + settlement)")
class RelationshipControllerIntegrationTest {

	@Autowired
	private WebApplicationContext webApplicationContext;

	@Autowired
	private CheckerJpaRepository checkerRepository;

	@Autowired
	private EntityManager entityManager;

	private final ObjectMapper objectMapper = new ObjectMapper();

	private MockMvc bruno;

	@BeforeEach
	void setUp() {
		bruno = IntegrationAuth.withSecurityAndBearer(webApplicationContext, BRUNO_ID);
	}

	private static String body(final MvcResult result) {
		return new String(result.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
	}

	private Set<String> keys(final JsonNode node) {
		final var names = new HashSet<String>();
		node.fieldNames().forEachRemaining(names::add);
		return names;
	}

	private void assertEmpty(final MvcResult result) {
		assertThat(result.getResponse().getContentAsByteArray()).isEmpty();
	}

	private void assertField(final MvcResult result, final String field, final String part) throws Exception {
		final JsonNode root = objectMapper.readTree(body(result));
		assertThat(keys(root)).containsExactly(field);
		assertThat(root.get(field).get(0).asText()).contains(part);
	}

	private MockMvc bearer(final UUID profileId) {
		return IntegrationAuth.withSecurityAndBearer(webApplicationContext, profileId);
	}

	@Nested
	@DisplayName("autenticação")
	class Authentication {

		@Test
		@DisplayName("GET, POST, PATCH e DELETE sem Bearer respondem 401 {token}")
		void missingBearerIsUnauthorized() throws Exception {
			final var anonymous = IntegrationAuth.withSecurity(webApplicationContext);
			for (final var request : java.util.List.of(
					get(Routes.RELATIONSHIP),
					post(Routes.RELATIONSHIP).contentType(MediaType.APPLICATION_JSON).content("{}"),
					patch(Routes.RELATIONSHIP).contentType(MediaType.APPLICATION_JSON).content("{}"),
					delete(Routes.RELATIONSHIP))) {
				final MvcResult result = anonymous.perform(request.accept(MediaType.APPLICATION_JSON))
						.andExpect(status().isUnauthorized())
						.andReturn();
				final JsonNode root = objectMapper.readTree(body(result));
				assertThat(keys(root)).containsExactly("token");
				assertThat(root.get("token").get(0).asText()).contains("bearer token");
			}
		}
	}

	@Nested
	@DisplayName("GET /relationships")
	class Read {

		@Test
		@DisplayName("MASTER vê o par PENDING com type e hide")
		void masterSeesPendingPair() throws Exception {
			final MvcResult result = bruno.perform(get(Routes.RELATIONSHIP)
					.param("originId", NATALIA_ID.toString())
					.param("targetId", OTAVIO_ID.toString())
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode root = objectMapper.readTree(body(result));
			assertThat(keys(root)).containsExactlyInAnyOrder("originId", "targetId", "type", "hide");
			assertThat(root.get("type").asText()).isEqualTo("PENDING");
			assertThat(root.get("hide").asBoolean()).isFalse();
		}

		@Test
		@DisplayName("extremo vê PENDING sem hide e terceiro recebe 404")
		void endpointSeesPendingAndThirdPartyDoesNot() throws Exception {
			final MvcResult origin = bearer(NATALIA_ID).perform(get(Routes.RELATIONSHIP)
					.param("originId", NATALIA_ID.toString())
					.param("targetId", OTAVIO_ID.toString())
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode seen = objectMapper.readTree(body(origin));
			assertThat(keys(seen)).containsExactlyInAnyOrder("originId", "targetId", "type");
			assertThat(seen.get("type").asText()).isEqualTo("PENDING");

			final MvcResult hidden = bearer(RICARDO_ID).perform(get(Routes.RELATIONSHIP)
					.param("originId", NATALIA_ID.toString())
					.param("targetId", OTAVIO_ID.toString())
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertEmpty(hidden);
		}

		@Test
		@DisplayName("terceiro vê ACCEPTED só com os ids e a parte bloqueada recebe 404")
		void thirdPartySeesAcceptedAndBlockedPartyDoesNotSeeBlock() throws Exception {
			final MvcResult accepted = bearer(RICARDO_ID).perform(get(Routes.RELATIONSHIP)
					.param("originId", OTAVIO_ID.toString())
					.param("targetId", PATRICIA_ID.toString())
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			assertThat(keys(objectMapper.readTree(body(accepted)))).containsExactlyInAnyOrder("originId", "targetId");

			final MvcResult blocked = bearer(NATALIA_ID).perform(get(Routes.RELATIONSHIP)
					.param("originId", PATRICIA_ID.toString())
					.param("targetId", NATALIA_ID.toString())
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertEmpty(blocked);

			final MvcResult origin = bearer(PATRICIA_ID).perform(get(Routes.RELATIONSHIP)
					.param("originId", PATRICIA_ID.toString())
					.param("targetId", NATALIA_ID.toString())
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			assertThat(objectMapper.readTree(body(origin)).get("type").asText()).isEqualTo("BLOCKED");
		}

		@Test
		@DisplayName("MASTER vê hide verdadeiro e o extremo READER recebe 404")
		void masterSeesHiddenPair() throws Exception {
			final MvcResult result = bruno.perform(get(Routes.RELATIONSHIP)
					.param("originId", CARLA_ID.toString())
					.param("targetId", DANIEL_ID.toString())
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode root = objectMapper.readTree(body(result));
			assertThat(root.get("hide").asBoolean()).isTrue();
			assertThat(root.get("type").asText()).isEqualTo("ACCEPTED");

			final MvcResult hidden = bearer(CARLA_ID).perform(get(Routes.RELATIONSHIP)
					.param("originId", CARLA_ID.toString())
					.param("targetId", DANIEL_ID.toString())
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertEmpty(hidden);
		}

		@Test
		@DisplayName("par ausente e type diferente do vigente respondem 404")
		void missingAndMismatchedTypeAreNotFound() throws Exception {
			final MvcResult missing = bruno.perform(get(Routes.RELATIONSHIP)
					.param("originId", NATALIA_ID.toString())
					.param("targetId", RICARDO_ID.toString())
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertEmpty(missing);

			final MvcResult mismatch = bruno.perform(get(Routes.RELATIONSHIP)
					.param("originId", NATALIA_ID.toString())
					.param("targetId", OTAVIO_ID.toString())
					.param("type", "ACCEPTED")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertEmpty(mismatch);
		}

		@Test
		@DisplayName("sem os dois ids responde 400 e UUID inválido responde 400")
		void missingIdsAndInvalidUuidAreBadRequest() throws Exception {
			final MvcResult missing = bruno.perform(get(Routes.RELATIONSHIP).accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andReturn();
			final JsonNode root = objectMapper.readTree(body(missing));
			assertThat(keys(root)).containsExactlyInAnyOrder("originId", "targetId");

			final MvcResult invalid = bruno.perform(get(Routes.RELATIONSHIP)
					.param("originId", "nao-e-uuid")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andReturn();
			assertField(invalid, "originId", "UUID");
		}

		@Test
		@DisplayName("type desconhecido e limit inválido respondem 400")
		void invalidTypeAndLimitAreBadRequest() throws Exception {
			final MvcResult type = bruno.perform(get(Routes.RELATIONSHIP)
					.param("originId", NATALIA_ID.toString())
					.param("type", "FRIEND")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andReturn();
			assertField(type, "type", "value not found");

			final MvcResult limit = bruno.perform(get(Routes.RELATIONSHIP)
					.param("targetId", OTAVIO_ID.toString())
					.param("limit", "0")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andReturn();
			assertField(limit, "limit", "positive number");
		}

		@Test
		@DisplayName("lista por origem omite PENDING para terceiro e entrega ACCEPTED só com ids")
		void listRespectsVisibility() throws Exception {
			final MvcResult own = bearer(NATALIA_ID).perform(get(Routes.RELATIONSHIP)
					.param("originId", NATALIA_ID.toString())
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode ownPage = objectMapper.readTree(body(own));
			assertThat(keys(ownPage)).containsExactlyInAnyOrder(
					"content", "precedingElements", "followingElements", "reverse");
			assertThat(ownPage.get("content")).hasSize(1);
			assertThat(ownPage.get("content").get(0).get("type").asText()).isEqualTo("PENDING");
			assertThat(ownPage.get("reverse").asBoolean()).isFalse();

			final MvcResult thirdPending = bearer(RICARDO_ID).perform(get(Routes.RELATIONSHIP)
					.param("originId", NATALIA_ID.toString())
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertEmpty(thirdPending);

			final MvcResult thirdAccepted = bearer(RICARDO_ID).perform(get(Routes.RELATIONSHIP)
					.param("originId", OTAVIO_ID.toString())
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			assertThat(keys(objectMapper.readTree(body(thirdAccepted)).get("content").get(0)))
					.containsExactlyInAnyOrder("originId", "targetId");
		}

		@Test
		@DisplayName("lista por alvo esconde BLOCKED da parte bloqueada e mostra para a origem e o MASTER")
		void listByTargetHidesTheBlockFromTheBlockedParty() throws Exception {
			final MvcResult blocked = bearer(NATALIA_ID).perform(get(Routes.RELATIONSHIP)
					.param("targetId", NATALIA_ID.toString())
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertEmpty(blocked);

			final MvcResult origin = bearer(PATRICIA_ID).perform(get(Routes.RELATIONSHIP)
					.param("targetId", NATALIA_ID.toString())
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			assertThat(objectMapper.readTree(body(origin)).get("content").get(0).get("type").asText())
					.isEqualTo("BLOCKED");

			final MvcResult master = bruno.perform(get(Routes.RELATIONSHIP)
					.param("originId", CARLA_ID.toString())
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			assertThat(objectMapper.readTree(body(master)).get("content").get(0).get("hide").asBoolean()).isTrue();

			final MvcResult reader = bearer(DANIEL_ID).perform(get(Routes.RELATIONSHIP)
					.param("originId", CARLA_ID.toString())
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertEmpty(reader);
		}

		@Test
		@DisplayName("filtro de type na lista vazia responde 404")
		void typeFilterEmptyPageIsNotFound() throws Exception {
			final MvcResult result = bearer(NATALIA_ID).perform(get(Routes.RELATIONSHIP)
					.param("originId", NATALIA_ID.toString())
					.param("type", "ACCEPTED")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertEmpty(result);
		}
	}

	@Nested
	@Transactional
	@DisplayName("POST/PATCH/DELETE /relationships")
	class Write {

		@Test
		@DisplayName("POST grava PENDING quando type está ausente, é ACCEPTED ou é outro valor")
		void postStoresPendingUnlessBlocked() throws Exception {
			final var natalia = bearer(NATALIA_ID);
			final MvcResult omitted = natalia.perform(post(Routes.RELATIONSHIP)
					.param("targetId", RICARDO_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{}")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			assertThat(objectMapper.readTree(body(omitted)).get("type").asText()).isEqualTo("PENDING");
			assertThat(keys(objectMapper.readTree(body(omitted)))).doesNotContain("hide");

			final MvcResult accepted = natalia.perform(post(Routes.RELATIONSHIP)
					.param("targetId", SOFIA_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{ \"type\": \"ACCEPTED\" }")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			assertThat(objectMapper.readTree(body(accepted)).get("type").asText()).isEqualTo("PENDING");

			final MvcResult other = natalia.perform(post(Routes.RELATIONSHIP)
					.param("targetId", THIAGO_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{ \"type\": \"FRIEND\" }")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			assertThat(objectMapper.readTree(body(other)).get("type").asText()).isEqualTo("PENDING");

			final MvcResult withoutBody = natalia.perform(post(Routes.RELATIONSHIP)
					.param("targetId", UUID.fromString("0198f85f-d961-7000-c798-4c40a012a17c").toString())
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			assertThat(objectMapper.readTree(body(withoutBody)).get("type").asText()).isEqualTo("PENDING");
		}

		@Test
		@DisplayName("POST BLOCKED grava BLOCKED e o MASTER vê hide falso")
		void postBlocked() throws Exception {
			final MvcResult result = bruno.perform(post(Routes.RELATIONSHIP)
					.param("targetId", RICARDO_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{ \"type\": \"BLOCKED\" }")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode root = objectMapper.readTree(body(result));
			assertThat(root.get("type").asText()).isEqualTo("BLOCKED");
			assertThat(root.get("hide").asBoolean()).isFalse();
			assertThat(root.get("originId").asText()).isEqualTo(BRUNO_ID.toString());
		}

		@Test
		@DisplayName("POST sem alvo, alvo igual à sessão ou type nulo responde 400")
		void postRejectsMissingSameAndNullType() throws Exception {
			final var natalia = bearer(NATALIA_ID);
			final MvcResult missing = natalia.perform(post(Routes.RELATIONSHIP)
					.contentType(MediaType.APPLICATION_JSON)
					.content("{}")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andReturn();
			assertField(missing, "targetId", "must not be null");

			final MvcResult same = natalia.perform(post(Routes.RELATIONSHIP)
					.param("targetId", NATALIA_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{}")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andReturn();
			assertField(same, "targetId", "must differ");

			final MvcResult type = natalia.perform(post(Routes.RELATIONSHIP)
					.param("targetId", RICARDO_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{ \"type\": null }")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andReturn();
			assertField(type, "type", "value not found");
		}

		@Test
		@DisplayName("READER recebe 403, alvo ausente 404 e alvo READER segue o caller")
		void postRejectsReaderAndMissingTarget() throws Exception {
			final MvcResult reader = bearer(CARLA_ID).perform(post(Routes.RELATIONSHIP)
					.param("targetId", RICARDO_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{}")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isForbidden())
					.andReturn();
			assertField(reader, "originId", "must not be a reader");

			final MvcResult missing = bearer(NATALIA_ID).perform(post(Routes.RELATIONSHIP)
					.param("targetId", UNKNOWN_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{}")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertEmpty(missing);

			final MvcResult writer = bearer(NATALIA_ID).perform(post(Routes.RELATIONSHIP)
					.param("targetId", CARLA_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{}")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertEmpty(writer);

			final MvcResult master = bruno.perform(post(Routes.RELATIONSHIP)
					.param("targetId", CARLA_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{}")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andReturn();
			assertField(master, "targetId", "must not be a reader");
		}

		@Test
		@DisplayName("BLOCKED contra MASTER responde 403 e PENDING contra MASTER grava")
		void postAgainstMaster() throws Exception {
			final var natalia = bearer(NATALIA_ID);
			final MvcResult blocked = natalia.perform(post(Routes.RELATIONSHIP)
					.param("targetId", BRUNO_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{ \"type\": \"BLOCKED\" }")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isForbidden())
					.andReturn();
			assertField(blocked, "targetId", "must not block a master");

			final MvcResult pending = natalia.perform(post(Routes.RELATIONSHIP)
					.param("targetId", BRUNO_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{ \"type\": \"PENDING\" }")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			assertThat(objectMapper.readTree(body(pending)).get("type").asText()).isEqualTo("PENDING");
		}

		@Test
		@DisplayName("par repetido responde 409")
		void postDuplicateIsConflict() throws Exception {
			final MvcResult result = bearer(NATALIA_ID).perform(post(Routes.RELATIONSHIP)
					.param("targetId", OTAVIO_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{}")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isConflict())
					.andReturn();
			assertEmpty(result);
		}

		@Test
		@DisplayName("VERIFY_EMAIL no POST responde 400 para o MASTER e 404 para os demais")
		void postUnverified() throws Exception {
			final MvcResult alice = bearer(ALICE_ID).perform(post(Routes.RELATIONSHIP)
					.param("targetId", RICARDO_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{}")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andReturn();
			assertField(alice, "originId", "verified profile");

			final MvcResult target = bruno.perform(post(Routes.RELATIONSHIP)
					.param("targetId", ALICE_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{}")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andReturn();
			assertField(target, "targetId", "verified profile");

			checkerRepository.save(CheckerJpaEntity.builder()
					.profileId(OTAVIO_ID)
					.type(Checker.Type.VERIFY_EMAIL)
					.code("654321")
					.build());
			entityManager.flush();
			final MvcResult both = bearer(ALICE_ID).perform(post(Routes.RELATIONSHIP)
					.param("targetId", OTAVIO_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{}")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andReturn();
			assertThat(keys(objectMapper.readTree(body(both)))).containsExactlyInAnyOrder("originId", "targetId");

			final MvcResult writer = bearer(NATALIA_ID).perform(post(Routes.RELATIONSHIP)
					.param("targetId", ALICE_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{}")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertEmpty(writer);
		}

		@Test
		@DisplayName("alvo aceita PENDING e a origem bloqueia ACCEPTED")
		void patchAcceptsAndBlocks() throws Exception {
			final MvcResult accepted = bearer(OTAVIO_ID).perform(patch(Routes.RELATIONSHIP)
					.param("originId", NATALIA_ID.toString())
					.param("targetId", OTAVIO_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{ \"type\": \"ACCEPTED\" }")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			assertThat(objectMapper.readTree(body(accepted)).get("type").asText()).isEqualTo("ACCEPTED");

			final MvcResult blocked = bearer(OTAVIO_ID).perform(patch(Routes.RELATIONSHIP)
					.param("originId", OTAVIO_ID.toString())
					.param("targetId", PATRICIA_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{ \"type\": \"BLOCKED\" }")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			assertThat(objectMapper.readTree(body(blocked)).get("type").asText()).isEqualTo("BLOCKED");
		}

		@Test
		@DisplayName("BLOCKED pedido de novo pela origem mantém o par")
		void patchBlockedKeepsThePair() throws Exception {
			final MvcResult result = bearer(PATRICIA_ID).perform(patch(Routes.RELATIONSHIP)
					.param("originId", PATRICIA_ID.toString())
					.param("targetId", NATALIA_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{ \"type\": \"BLOCKED\" }")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			assertThat(objectMapper.readTree(body(result)).get("type").asText()).isEqualTo("BLOCKED");
		}

		@Test
		@DisplayName("transição ilegal, type nulo e type desconhecido respondem 400")
		void patchRejectsIllegalType() throws Exception {
			final var natalia = bearer(NATALIA_ID);
			final MvcResult pending = natalia.perform(patch(Routes.RELATIONSHIP)
					.param("originId", NATALIA_ID.toString())
					.param("targetId", OTAVIO_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{ \"type\": \"PENDING\" }")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andReturn();
			assertField(pending, "type", "allowed type");

			final MvcResult absent = natalia.perform(patch(Routes.RELATIONSHIP)
					.param("originId", NATALIA_ID.toString())
					.param("targetId", OTAVIO_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{}")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andReturn();
			assertField(absent, "type", "value not found");

			final MvcResult withoutBody = natalia.perform(patch(Routes.RELATIONSHIP)
					.param("originId", NATALIA_ID.toString())
					.param("targetId", OTAVIO_ID.toString())
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andReturn();
			assertField(withoutBody, "type", "value not found");

			final MvcResult unknown = natalia.perform(patch(Routes.RELATIONSHIP)
					.param("originId", NATALIA_ID.toString())
					.param("targetId", OTAVIO_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{ \"type\": \"FRIEND\" }")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andReturn();
			assertField(unknown, "type", "value not found");
		}

		@Test
		@DisplayName("ids iguais, par ausente, terceiro e parte bloqueada seguem a ordem")
		void patchGuardsPrecedeTheBody() throws Exception {
			final MvcResult equal = bearer(NATALIA_ID).perform(patch(Routes.RELATIONSHIP)
					.param("originId", NATALIA_ID.toString())
					.param("targetId", NATALIA_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{}")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andReturn();
			assertThat(keys(objectMapper.readTree(body(equal)))).containsExactlyInAnyOrder("originId", "targetId");

			final MvcResult missing = bearer(NATALIA_ID).perform(patch(Routes.RELATIONSHIP)
					.param("originId", NATALIA_ID.toString())
					.param("targetId", RICARDO_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{}")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertEmpty(missing);

			final MvcResult third = bearer(RICARDO_ID).perform(patch(Routes.RELATIONSHIP)
					.param("originId", OTAVIO_ID.toString())
					.param("targetId", PATRICIA_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{}")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isForbidden())
					.andReturn();
			assertThat(keys(objectMapper.readTree(body(third)))).containsExactlyInAnyOrder("originId", "targetId");

			final MvcResult blocked = bearer(NATALIA_ID).perform(patch(Routes.RELATIONSHIP)
					.param("originId", PATRICIA_ID.toString())
					.param("targetId", NATALIA_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{ \"type\": \"ACCEPTED\" }")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertEmpty(blocked);
		}

		@Test
		@DisplayName("origem e alvo excluem PENDING ou ACCEPTED e só a origem exclui BLOCKED")
		void deleteFollowsWhoCanRemove() throws Exception {
			final MvcResult pending = bearer(OTAVIO_ID).perform(delete(Routes.RELATIONSHIP)
					.param("originId", NATALIA_ID.toString())
					.param("targetId", OTAVIO_ID.toString()))
					.andExpect(status().isNoContent())
					.andReturn();
			assertEmpty(pending);

			final MvcResult blockedParty = bearer(NATALIA_ID).perform(delete(Routes.RELATIONSHIP)
					.param("originId", PATRICIA_ID.toString())
					.param("targetId", NATALIA_ID.toString()))
					.andExpect(status().isNotFound())
					.andReturn();
			assertEmpty(blockedParty);

			final MvcResult blocked = bearer(PATRICIA_ID).perform(delete(Routes.RELATIONSHIP)
					.param("originId", PATRICIA_ID.toString())
					.param("targetId", NATALIA_ID.toString()))
					.andExpect(status().isNoContent())
					.andReturn();
			assertEmpty(blocked);

			final MvcResult third = bearer(RICARDO_ID).perform(delete(Routes.RELATIONSHIP)
					.param("originId", OTAVIO_ID.toString())
					.param("targetId", PATRICIA_ID.toString()))
					.andExpect(status().isForbidden())
					.andReturn();
			assertThat(keys(objectMapper.readTree(body(third)))).containsExactlyInAnyOrder("originId", "targetId");
		}

		@Test
		@DisplayName("DELETE de par ausente responde 404 e ids iguais respondem 400")
		void deleteMissingAndEqualIds() throws Exception {
			final MvcResult missing = bearer(NATALIA_ID).perform(delete(Routes.RELATIONSHIP)
					.param("originId", NATALIA_ID.toString())
					.param("targetId", RICARDO_ID.toString()))
					.andExpect(status().isNotFound())
					.andReturn();
			assertEmpty(missing);

			final MvcResult equal = bearer(NATALIA_ID).perform(delete(Routes.RELATIONSHIP)
					.param("originId", NATALIA_ID.toString())
					.param("targetId", NATALIA_ID.toString()))
					.andExpect(status().isBadRequest())
					.andReturn();
			assertThat(keys(objectMapper.readTree(body(equal)))).containsExactlyInAnyOrder("originId", "targetId");
		}

		@Test
		@DisplayName("cursor da lista por origem caminha por target_id")
		void cursorWalksTargetIds() throws Exception {
			final var natalia = bearer(NATALIA_ID);
			natalia.perform(post(Routes.RELATIONSHIP)
					.param("targetId", RICARDO_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{}"))
					.andExpect(status().isOk());
			natalia.perform(post(Routes.RELATIONSHIP)
					.param("targetId", SOFIA_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{}"))
					.andExpect(status().isOk());
			natalia.perform(post(Routes.RELATIONSHIP)
					.param("targetId", THIAGO_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{}"))
					.andExpect(status().isOk());

			final MvcResult first = natalia.perform(get(Routes.RELATIONSHIP)
					.param("originId", NATALIA_ID.toString())
					.param("limit", "1")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode firstPage = objectMapper.readTree(body(first));
			assertThat(firstPage.get("content").get(0).get("targetId").asText()).isEqualTo(OTAVIO_ID.toString());
			assertThat(firstPage.get("precedingElements").asLong()).isZero();
			assertThat(firstPage.get("followingElements").asLong()).isEqualTo(3);

			final MvcResult next = natalia.perform(get(Routes.RELATIONSHIP)
					.param("originId", NATALIA_ID.toString())
					.param("limit", "1")
					.param("lastSeenTargetId", OTAVIO_ID.toString())
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode nextPage = objectMapper.readTree(body(next));
			assertThat(nextPage.get("content").get(0).get("targetId").asText()).isEqualTo(RICARDO_ID.toString());
			assertThat(nextPage.get("precedingElements").asLong()).isEqualTo(1);
			assertThat(nextPage.get("followingElements").asLong()).isEqualTo(2);

			final MvcResult reverse = natalia.perform(get(Routes.RELATIONSHIP)
					.param("originId", NATALIA_ID.toString())
					.param("limit", "1")
					.param("reverse", "true")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode reversePage = objectMapper.readTree(body(reverse));
			assertThat(reversePage.get("reverse").asBoolean()).isTrue();
			assertThat(reversePage.get("content").get(0).get("targetId").asText()).isEqualTo(THIAGO_ID.toString());
		}
	}

}
