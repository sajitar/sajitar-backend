package com.sajitar.backend.adapter.in.web.controller.note;

import static com.sajitar.backend.settlement.note.NoteSettlementFixture.ALICE_PRIVATED_ID;
import static com.sajitar.backend.settlement.note.NoteSettlementFixture.ALICE_PROTECTED_ID;
import static com.sajitar.backend.settlement.note.NoteSettlementFixture.ALICE_PUBLIC_ONE_ID;
import static com.sajitar.backend.settlement.note.NoteSettlementFixture.ALICE_PUBLIC_TWO_ID;
import static com.sajitar.backend.settlement.note.NoteSettlementFixture.ALICE_SUBNOTE_BRUNO_PUBLIC_ID;
import static com.sajitar.backend.settlement.note.NoteSettlementFixture.ALICE_SUBNOTE_PUBLIC_ONE_ID;
import static com.sajitar.backend.settlement.note.NoteSettlementFixture.BRUNO_PUBLIC_ID;
import static com.sajitar.backend.settlement.note.NoteSettlementFixture.BRUNO_SUBNOTE_ALICE_PUBLIC_ID;
import static com.sajitar.backend.settlement.note.NoteSettlementFixture.CARLA_ID;
import static com.sajitar.backend.settlement.note.NoteSettlementFixture.NATALIA_ID;
import static com.sajitar.backend.settlement.note.NoteSettlementFixture.NATALIA_SUBNOTE_BRUNO_PROTECTED_ID;
import static com.sajitar.backend.settlement.profile.ProfileSettlementFixture.ALICE_ID;
import static com.sajitar.backend.settlement.profile.ProfileSettlementFixture.UNKNOWN_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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
import com.sajitar.backend.adapter.out.persistence.note.NoteJpaEntity;
import com.sajitar.backend.adapter.out.persistence.note.NoteJpaRepository;
import com.sajitar.backend.adapter.out.persistence.profile.ProfileJpaEntity;
import com.sajitar.backend.adapter.out.persistence.relationship.RelationshipId;
import com.sajitar.backend.adapter.out.persistence.relationship.RelationshipJpaEntity;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.validation.note.Content;
import com.sajitar.backend.settlement.profile.ProfileSettlementFixture;
import com.sajitar.backend.settlement.relationship.RelationshipSettlementFixture;

import jakarta.persistence.EntityManager;

/**
 * Integração do {@link NoteController} com a massa
 * {@code classpath:settlement/note.sql}.
 */
@SpringBootTest
@DisplayName("NoteController (integração HTTP + settlement)")
class NoteControllerIntegrationTest {

	@Autowired
	private WebApplicationContext webApplicationContext;

	@Autowired
	private NoteJpaRepository noteRepository;

	@Autowired
	private EntityManager entityManager;

	private final ObjectMapper objectMapper = new ObjectMapper();

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = IntegrationAuth.withSecurityAndAliceBearer(webApplicationContext);
	}

	private static String responseBodyUtf8(final MvcResult result) {
		return new String(result.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
	}

	private Set<String> jsonObjectKeys(final JsonNode node) {
		final var keys = new HashSet<String>();
		node.fieldNames().forEachRemaining(keys::add);
		return keys;
	}

	private void assertNoContentBody(final MvcResult result) {
		assertThat(result.getResponse().getContentAsByteArray()).as("corpo 404").isEmpty();
	}

	private void assertNoteKeys(final JsonNode node) {
		assertThat(jsonObjectKeys(node)).containsExactlyInAnyOrder(
				"id", "profileId", "type", "content", "edited", "hide");
	}

	private void assertNoteWithoutHide(final JsonNode node) {
		assertThat(jsonObjectKeys(node)).containsExactlyInAnyOrder("id", "profileId", "type", "content", "edited");
		assertThat(node.has("hide")).isFalse();
	}

	private void assertNoteNode(final JsonNode node, final NoteJpaEntity expected) {
		assertNoteKeys(node);
		assertThat(node.get("id").asText()).isEqualTo(expected.getId().toString());
		assertThat(node.get("profileId").asText()).isEqualTo(expected.getProfileId().toString());
		assertThat(node.get("type").asText()).isEqualTo(expected.getType().name());
		assertThat(node.get("content").asText()).isEqualTo(expected.getContent());
		assertThat(node.get("hide").booleanValue()).isEqualTo(expected.isHide());
		assertThat(node.get("edited").booleanValue()).isEqualTo(expected.isEdited());
	}

	private void assertBadRequestSingleProperty(final MvcResult result, final String propertyKey,
			final String... messageSubstrings) throws Exception {
		assertThat(result.getResponse().getContentType()).as("Content-Type do 400").contains("json");
		final JsonNode root = objectMapper.readTree(responseBodyUtf8(result));
		assertThat(root.isObject()).isTrue();
		assertThat(jsonObjectKeys(root)).containsExactly(propertyKey);
		final JsonNode arr = root.get(propertyKey);
		assertThat(arr.isArray()).isTrue();
		assertThat(arr.size()).as("número de mensagens em %s", propertyKey).isEqualTo(1);
		final String text = arr.get(0).asText();
		for (final String part : messageSubstrings) {
			assertThat(text).as("mensagem de validação em %s", propertyKey).contains(part);
		}
	}

	@Nested
	@DisplayName("GET /notes/{id}")
	class GetById {

		@Test
		@DisplayName("200 com Alice PUBLIC one")
		void returns200WithAlicePublicOne() throws Exception {
			final NoteJpaEntity expected = noteRepository.findById(ALICE_PUBLIC_ONE_ID).orElseThrow();
			final MvcResult result = mockMvc.perform(get(Routes.NOTE + "/" + ALICE_PUBLIC_ONE_ID)
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
					.andReturn();
			final JsonNode n = objectMapper.readTree(responseBodyUtf8(result));
			assertNoteNode(n, expected);
		}

		@Test
		@DisplayName("200 com Bruno PUBLIC")
		void returns200WithBrunoPublic() throws Exception {
			final NoteJpaEntity expected = noteRepository.findById(BRUNO_PUBLIC_ID).orElseThrow();
			final MvcResult result = mockMvc.perform(get(Routes.NOTE + "/" + BRUNO_PUBLIC_ID)
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode n = objectMapper.readTree(responseBodyUtf8(result));
			assertNoteNode(n, expected);
			assertThat(n.get("type").asText()).isEqualTo("PUBLIC");
		}

		@Test
		@DisplayName("404 quando o id é de uma subnota")
		void returns404WhenIdIsSubnote() throws Exception {
			final var result = mockMvc.perform(get(Routes.NOTE + "/" + ALICE_SUBNOTE_PUBLIC_ONE_ID)
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertNoContentBody(result);
		}

		@Test
		@DisplayName("404 sem corpo quando a nota não existe")
		void returns404WhenMissing() throws Exception {
			final var result = mockMvc.perform(get(Routes.NOTE + "/" + UNKNOWN_ID).accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertNoContentBody(result);
		}

		@Test
		@DisplayName("400 quando o id na URL não é um UUID válido")
		void returns400WhenIdIsNotUuid() throws Exception {
			mockMvc.perform(get(Routes.NOTE + "/nao-e-uuid").accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest());
		}
	}

	@Nested
	@DisplayName("GET /notes lista")
	class GetList {

		@Test
		@DisplayName("200 lista Alice ordenada por id, metadados de página")
		void listsAliceOrderedById() throws Exception {
			final MvcResult result = mockMvc.perform(get(Routes.NOTE)
					.param("profileId", ALICE_ID.toString())
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode root = objectMapper.readTree(responseBodyUtf8(result));
			assertThat(jsonObjectKeys(root)).containsExactlyInAnyOrder(
					"content", "precedingElements", "followingElements", "reverse");
			assertThat(root.get("precedingElements").asLong()).isZero();
			assertThat(root.get("followingElements").asLong()).isZero();
			assertThat(root.get("reverse").booleanValue()).isFalse();
			final JsonNode content = root.get("content");
			assertThat(content.size()).isEqualTo(4);
			assertThat(content.get(0).get("id").asText()).isEqualTo(ALICE_PUBLIC_ONE_ID.toString());
			assertThat(content.get(1).get("id").asText()).isEqualTo(ALICE_PROTECTED_ID.toString());
			assertThat(content.get(2).get("id").asText()).isEqualTo(ALICE_PRIVATED_ID.toString());
			assertThat(content.get(3).get("id").asText()).isEqualTo(ALICE_PUBLIC_TWO_ID.toString());
			assertNoteKeys(content.get(0));
		}

		@Test
		@DisplayName("200 com cursor lastSeenId da primeira nota")
		void listsAfterCursor() throws Exception {
			final MvcResult result = mockMvc.perform(get(Routes.NOTE)
					.param("profileId", ALICE_ID.toString())
					.param("lastSeenId", ALICE_PUBLIC_ONE_ID.toString())
					.param("limit", "10")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode root = objectMapper.readTree(responseBodyUtf8(result));
			assertThat(jsonObjectKeys(root)).containsExactlyInAnyOrder(
					"content", "precedingElements", "followingElements", "reverse");
			assertThat(root.get("precedingElements").asLong()).isEqualTo(1);
			assertThat(root.get("followingElements").asLong()).isZero();
			assertThat(root.get("reverse").booleanValue()).isFalse();
			assertThat(root.get("content").size()).isEqualTo(3);
			assertThat(root.get("content").get(0).get("id").asText()).isEqualTo(ALICE_PROTECTED_ID.toString());
			assertThat(root.get("content").get(1).get("id").asText()).isEqualTo(ALICE_PRIVATED_ID.toString());
			assertThat(root.get("content").get(2).get("id").asText()).isEqualTo(ALICE_PUBLIC_TWO_ID.toString());
		}

		@Test
		@DisplayName("200 com reverse=true ordena ids descendentes")
		void listsAliceReverse() throws Exception {
			final MvcResult result = mockMvc.perform(get(Routes.NOTE)
					.param("profileId", ALICE_ID.toString())
					.param("reverse", "true")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode root = objectMapper.readTree(responseBodyUtf8(result));
			assertThat(jsonObjectKeys(root)).containsExactlyInAnyOrder(
					"content", "precedingElements", "followingElements", "reverse");
			assertThat(root.get("precedingElements").asLong()).isZero();
			assertThat(root.get("followingElements").asLong()).isZero();
			assertThat(root.get("reverse").booleanValue()).isTrue();
			final JsonNode content = root.get("content");
			assertThat(content.size()).isEqualTo(4);
			assertThat(content.get(0).get("id").asText()).isEqualTo(ALICE_PUBLIC_TWO_ID.toString());
			assertThat(content.get(1).get("id").asText()).isEqualTo(ALICE_PRIVATED_ID.toString());
			assertThat(content.get(2).get("id").asText()).isEqualTo(ALICE_PROTECTED_ID.toString());
			assertThat(content.get(3).get("id").asText()).isEqualTo(ALICE_PUBLIC_ONE_ID.toString());
		}

		@Test
		@DisplayName("200 com reverse e cursor lastSeenId da última nota")
		void listsAfterCursorReverse() throws Exception {
			final MvcResult result = mockMvc.perform(get(Routes.NOTE)
					.param("profileId", ALICE_ID.toString())
					.param("lastSeenId", ALICE_PUBLIC_TWO_ID.toString())
					.param("reverse", "true")
					.param("limit", "10")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode root = objectMapper.readTree(responseBodyUtf8(result));
			assertThat(root.get("precedingElements").asLong()).isEqualTo(1);
			assertThat(root.get("followingElements").asLong()).isZero();
			assertThat(root.get("reverse").booleanValue()).isTrue();
			assertThat(root.get("content").size()).isEqualTo(3);
			assertThat(root.get("content").get(0).get("id").asText()).isEqualTo(ALICE_PRIVATED_ID.toString());
			assertThat(root.get("content").get(1).get("id").asText()).isEqualTo(ALICE_PROTECTED_ID.toString());
			assertThat(root.get("content").get(2).get("id").asText()).isEqualTo(ALICE_PUBLIC_ONE_ID.toString());
		}

		@Test
		@DisplayName("200 filtra type=PUBLIC e devolve página")
		void listsAlicePublicTypeFilter() throws Exception {
			final MvcResult result = mockMvc.perform(get(Routes.NOTE)
					.param("profileId", ALICE_ID.toString())
					.param("type", "PUBLIC")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode root = objectMapper.readTree(responseBodyUtf8(result));
			assertThat(jsonObjectKeys(root)).containsExactlyInAnyOrder(
					"content", "precedingElements", "followingElements", "reverse");
			assertThat(root.get("content").size()).isEqualTo(2);
			assertThat(root.get("content").get(0).get("id").asText()).isEqualTo(ALICE_PUBLIC_ONE_ID.toString());
			assertThat(root.get("content").get(1).get("id").asText()).isEqualTo(ALICE_PUBLIC_TWO_ID.toString());
			assertThat(root.get("content").get(0).get("type").asText()).isEqualTo("PUBLIC");
			assertThat(root.get("content").get(1).get("type").asText()).isEqualTo("PUBLIC");
		}

		@Test
		@DisplayName("404 quando a lista é vazia")
		void returns404WhenEmpty() throws Exception {
			final var result = mockMvc.perform(get(Routes.NOTE)
					.param("profileId", CARLA_ID.toString())
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertNoContentBody(result);
		}

		@Test
		@DisplayName("404 quando o cursor não deixa itens")
		void returns404WhenCursorExhausted() throws Exception {
			final var result = mockMvc.perform(get(Routes.NOTE)
					.param("profileId", ALICE_ID.toString())
					.param("lastSeenId", ALICE_PUBLIC_TWO_ID.toString())
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertNoContentBody(result);
		}

		@Test
		@DisplayName("200 lista notas de todos os perfis quando profileId está ausente")
		void listsAllProfilesWhenProfileIdMissing() throws Exception {
			final MvcResult result = mockMvc.perform(get(Routes.NOTE)
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode root = objectMapper.readTree(responseBodyUtf8(result));
			assertThat(jsonObjectKeys(root)).containsExactlyInAnyOrder(
					"content", "precedingElements", "followingElements", "reverse");
			assertThat(root.get("precedingElements").asLong()).isZero();
			assertThat(root.get("followingElements").asLong()).isZero();
			final JsonNode content = root.get("content");
			assertThat(content.size()).isEqualTo(5);
			assertThat(content.get(0).get("id").asText()).isEqualTo(ALICE_PUBLIC_ONE_ID.toString());
			assertThat(content.get(1).get("id").asText()).isEqualTo(ALICE_PROTECTED_ID.toString());
			assertThat(content.get(2).get("id").asText()).isEqualTo(ALICE_PRIVATED_ID.toString());
			assertThat(content.get(3).get("id").asText()).isEqualTo(ALICE_PUBLIC_TWO_ID.toString());
			assertThat(content.get(4).get("id").asText()).isEqualTo(BRUNO_PUBLIC_ID.toString());
		}

		@Test
		@DisplayName("200 filtra type=PUBLIC sem profileId retornando notas de todos os perfis")
		void listsAllProfilesFilteredByTypeWhenProfileIdMissing() throws Exception {
			final MvcResult result = mockMvc.perform(get(Routes.NOTE)
					.param("type", "PUBLIC")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode root = objectMapper.readTree(responseBodyUtf8(result));
			final JsonNode content = root.get("content");
			assertThat(content.size()).isEqualTo(3);
			assertThat(content.get(0).get("id").asText()).isEqualTo(ALICE_PUBLIC_ONE_ID.toString());
			assertThat(content.get(1).get("id").asText()).isEqualTo(ALICE_PUBLIC_TWO_ID.toString());
			assertThat(content.get(2).get("id").asText()).isEqualTo(BRUNO_PUBLIC_ID.toString());
			assertThat(content.get(0).get("type").asText()).isEqualTo("PUBLIC");
			assertThat(content.get(1).get("type").asText()).isEqualTo("PUBLIC");
			assertThat(content.get(2).get("type").asText()).isEqualTo("PUBLIC");
		}

		@Test
		@DisplayName("400 quando lastSeenId não é UUID")
		void returns400WhenLastSeenIdIsNotUuid() throws Exception {
			mockMvc.perform(get(Routes.NOTE)
					.param("profileId", ALICE_ID.toString())
					.param("lastSeenId", "nao-e-uuid")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest());
		}

		@ParameterizedTest
		@ValueSource(strings = { "SECRET", "HIDDEN", "4", "3" })
		@DisplayName("400 para tipo desconhecido no filtro")
		void returns400ForUnknownType(final String type) throws Exception {
			final var result = mockMvc.perform(get(Routes.NOTE)
					.param("profileId", ALICE_ID.toString())
					.param("type", type)
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andReturn();
			assertBadRequestSingleProperty(result, "type", "value not found");
		}
	}

	@Nested
	@Transactional
	@DisplayName("POST/PUT/PATCH/DELETE /notes")
	class WriteNotes {

		@Test
		@DisplayName("POST PUBLIC sem profileId cria nota no perfil da sessão")
		void postPublicReturns200() throws Exception {
			final MvcResult result = mockMvc.perform(post(Routes.NOTE)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PUBLIC", "content": "Alice public" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode n = objectMapper.readTree(responseBodyUtf8(result));
			assertNoteKeys(n);
			assertThat(n.get("hide").booleanValue()).isFalse();
			assertThat(n.get("profileId").asText()).isEqualTo(ALICE_ID.toString());
			assertThat(n.get("type").asText()).isEqualTo("PUBLIC");
			assertThat(n.get("content").asText()).isEqualTo("Alice public");
			assertThat(n.get("id").asText()).isNotBlank();
			assertThat(n.get("edited").booleanValue()).isFalse();
		}

		@Test
		@DisplayName("POST segunda nota PUBLIC do mesmo perfil retorna 200")
		void postSecondPublicForSameProfileReturns200() throws Exception {
			mockMvc.perform(post(Routes.NOTE)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PUBLIC", "content": "Alice public one extra" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk());
			final MvcResult result = mockMvc.perform(post(Routes.NOTE)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PUBLIC", "content": "Alice public two extra" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode n = objectMapper.readTree(responseBodyUtf8(result));
			assertThat(n.get("type").asText()).isEqualTo("PUBLIC");
			assertThat(n.get("content").asText()).isEqualTo("Alice public two extra");
		}

		@Test
		@DisplayName("POST com profileId de outro perfil grava no perfil da sessão")
		void postIgnoresForeignProfileId() throws Exception {
			final MvcResult result = mockMvc.perform(post(Routes.NOTE)
					.param("profileId", UNKNOWN_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PUBLIC", "content": "Ignora o outro perfil" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode n = objectMapper.readTree(responseBodyUtf8(result));
			assertNoteKeys(n);
			assertThat(n.get("profileId").asText()).isEqualTo(ALICE_ID.toString());
			assertThat(n.get("content").asText()).isEqualTo("Ignora o outro perfil");
		}

		@Test
		@DisplayName("POST com profileId inválido grava no perfil da sessão")
		void postIgnoresInvalidProfileId() throws Exception {
			final MvcResult result = mockMvc.perform(post(Routes.NOTE)
					.param("profileId", "nao-e-uuid")
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PRIVATE", "content": "Ignora a query inválida" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode n = objectMapper.readTree(responseBodyUtf8(result));
			assertNoteKeys(n);
			assertThat(n.get("profileId").asText()).isEqualTo(ALICE_ID.toString());
			assertThat(n.get("type").asText()).isEqualTo("PRIVATE");
			assertThat(n.get("content").asText()).isEqualTo("Ignora a query inválida");
		}

		@Test
		@DisplayName("POST com type nulo retorna 400")
		void postNullTypeReturns400() throws Exception {
			final var result = mockMvc.perform(post(Routes.NOTE)
					.param("profileId", CARLA_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": null, "content": "x" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andReturn();
			assertBadRequestSingleProperty(result, "type", "must not be null");
		}

		@Test
		@DisplayName("POST com content em branco retorna 400")
		void postBlankContentReturns400() throws Exception {
			final var result = mockMvc.perform(post(Routes.NOTE)
					.param("profileId", CARLA_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PUBLIC", "content": "" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andReturn();
			assertBadRequestSingleProperty(result, "content", "must not be blank");
		}

		@Test
		@DisplayName("POST com content acima de 1000 caracteres retorna 400")
		void postTooLongContentReturns400() throws Exception {
			final var body = "{\"type\":\"PUBLIC\",\"content\":\"" + "a".repeat(Content.MAX_SIZE + 1) + "\"}";
			final var result = mockMvc.perform(post(Routes.NOTE)
					.param("profileId", CARLA_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content(body)
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andReturn();
			assertBadRequestSingleProperty(result, "content", "at most");
		}

		@ParameterizedTest
		@ValueSource(strings = { "SECRET", "4", "3" })
		@DisplayName("POST com tipo desconhecido retorna 400")
		void postUnknownTypeReturns400(final String type) throws Exception {
			final var result = mockMvc.perform(post(Routes.NOTE)
					.param("profileId", CARLA_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("{\"type\": \"" + type + "\", \"content\": \"x\"}")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andReturn();
			assertBadRequestSingleProperty(result, "type", "value not found");
		}

		@Test
		@DisplayName("POST com type numérico 4 retorna 400")
		void postNumericUnknownTypeReturns400() throws Exception {
			final var result = mockMvc.perform(post(Routes.NOTE)
					.param("profileId", CARLA_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": 4, "content": "x" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andReturn();
			assertBadRequestSingleProperty(result, "type", "value not found", "4");
		}

		@Test
		@DisplayName("PUT troca type e content e preserva id e profileId")
		void putTypeAndContentChange() throws Exception {
			final var before = noteRepository.findById(ALICE_PUBLIC_ONE_ID).orElseThrow();
			final MvcResult result = mockMvc.perform(put(Routes.NOTE + "/" + ALICE_PUBLIC_ONE_ID)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PRIVATE", "content": "Alice privated" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode n = objectMapper.readTree(responseBodyUtf8(result));
			assertNoteKeys(n);
			assertThat(n.get("id").asText()).isEqualTo(ALICE_PUBLIC_ONE_ID.toString());
			assertThat(n.get("profileId").asText()).isEqualTo(before.getProfileId().toString());
			assertThat(n.get("type").asText()).isEqualTo("PRIVATE");
			assertThat(n.get("content").asText()).isEqualTo("Alice privated");
			assertThat(n.get("edited").booleanValue()).isTrue();
			final var after = noteRepository.findById(ALICE_PUBLIC_ONE_ID).orElseThrow();
			assertThat(after.getType().name()).isEqualTo("PRIVATE");
			assertThat(after.getContent()).isEqualTo("Alice privated");
			assertThat(after.isEdited()).isTrue();
		}

		@Test
		@DisplayName("PUT sem type retorna 400")
		void putWithoutTypeReturns400() throws Exception {
			final var result = mockMvc.perform(put(Routes.NOTE + "/" + BRUNO_PUBLIC_ID)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "content": "x" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andReturn();
			assertBadRequestSingleProperty(result, "type", "must not be null");
		}

		@Test
		@DisplayName("PUT idêntico não grava")
		void putIdenticalDoesNotPersist() throws Exception {
			final var before = noteRepository.findById(ALICE_PUBLIC_ONE_ID).orElseThrow();
			final MvcResult result = mockMvc.perform(put(Routes.NOTE + "/" + ALICE_PUBLIC_ONE_ID)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PUBLIC", "content": "Alice public one" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode n = objectMapper.readTree(responseBodyUtf8(result));
			assertThat(n.get("type").asText()).isEqualTo("PUBLIC");
			assertThat(n.get("content").asText()).isEqualTo("Alice public one");
			assertThat(n.get("edited").booleanValue()).isFalse();
			final var after = noteRepository.findById(ALICE_PUBLIC_ONE_ID).orElseThrow();
			assertThat(after.getType()).isEqualTo(before.getType());
			assertThat(after.getContent()).isEqualTo(before.getContent());
			assertThat(after.isEdited()).isEqualTo(before.isEdited());
		}

		@Test
		@DisplayName("PUT de nota de outro perfil retorna 403")
		void putForeignNoteReturns403() throws Exception {
			final var before = noteRepository.findById(BRUNO_PUBLIC_ID).orElseThrow();
			final var result = mockMvc.perform(put(Routes.NOTE + "/" + BRUNO_PUBLIC_ID)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PRIVATE", "content": "Bruno privated" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isForbidden())
					.andReturn();
			final JsonNode n = objectMapper.readTree(responseBodyUtf8(result));
			assertThat(jsonObjectKeys(n)).containsExactly("id");
			assertThat(n.get("id").get(0).asText()).contains("authenticated profile");
			final var after = noteRepository.findById(BRUNO_PUBLIC_ID).orElseThrow();
			assertThat(after.getType()).isEqualTo(before.getType());
			assertThat(after.getContent()).isEqualTo(before.getContent());
		}

		@Test
		@DisplayName("PUT inexistente retorna 404")
		void putMissingReturns404() throws Exception {
			final var result = mockMvc.perform(put(Routes.NOTE + "/" + UNKNOWN_ID)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PUBLIC", "content": "x" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertNoContentBody(result);
		}

		@Test
		@DisplayName("PATCH altera type")
		void patchTypeChange() throws Exception {
			final MvcResult result = mockMvc.perform(patch(Routes.NOTE + "/" + ALICE_PUBLIC_ONE_ID)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PROTECTED" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode n = objectMapper.readTree(responseBodyUtf8(result));
			assertThat(n.get("type").asText()).isEqualTo("PROTECTED");
			assertThat(n.get("content").asText()).isEqualTo("Alice public one");
			assertThat(n.get("id").asText()).isEqualTo(ALICE_PUBLIC_ONE_ID.toString());
		}

		@Test
		@DisplayName("PATCH altera content")
		void patchContentChange() throws Exception {
			final MvcResult result = mockMvc.perform(patch(Routes.NOTE + "/" + ALICE_PUBLIC_ONE_ID)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "content": "Alice atualizada" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode n = objectMapper.readTree(responseBodyUtf8(result));
			assertThat(n.get("type").asText()).isEqualTo("PUBLIC");
			assertThat(n.get("content").asText()).isEqualTo("Alice atualizada");
		}

		@Test
		@DisplayName("PATCH vazio devolve o estado atual")
		void patchEmptyKeepsState() throws Exception {
			final var before = noteRepository.findById(ALICE_PUBLIC_ONE_ID).orElseThrow();
			final MvcResult result = mockMvc.perform(patch(Routes.NOTE + "/" + ALICE_PUBLIC_ONE_ID)
					.contentType(MediaType.APPLICATION_JSON)
					.content("{}")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode n = objectMapper.readTree(responseBodyUtf8(result));
			assertThat(n.get("type").asText()).isEqualTo(before.getType().name());
			assertThat(n.get("content").asText()).isEqualTo(before.getContent());
			final var after = noteRepository.findById(ALICE_PUBLIC_ONE_ID).orElseThrow();
			assertThat(after.getType()).isEqualTo(before.getType());
			assertThat(after.getContent()).isEqualTo(before.getContent());
		}

		@Test
		@DisplayName("PATCH de nota de outro perfil retorna 403")
		void patchForeignNoteReturns403() throws Exception {
			final var before = noteRepository.findById(BRUNO_PUBLIC_ID).orElseThrow();
			final var result = mockMvc.perform(patch(Routes.NOTE + "/" + BRUNO_PUBLIC_ID)
					.contentType(MediaType.APPLICATION_JSON)
					.content("{}")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isForbidden())
					.andReturn();
			final JsonNode n = objectMapper.readTree(responseBodyUtf8(result));
			assertThat(jsonObjectKeys(n)).containsExactly("id");
			assertThat(n.get("id").get(0).asText()).contains("authenticated profile");
			final var after = noteRepository.findById(BRUNO_PUBLIC_ID).orElseThrow();
			assertThat(after.getType()).isEqualTo(before.getType());
			assertThat(after.getContent()).isEqualTo(before.getContent());
		}

		@Test
		@DisplayName("PATCH com content em branco retorna 400")
		void patchBlankContentReturns400() throws Exception {
			final var result = mockMvc.perform(patch(Routes.NOTE + "/" + BRUNO_PUBLIC_ID)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "content": "" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andReturn();
			assertBadRequestSingleProperty(result, "content", "must not be blank");
		}

		@Test
		@DisplayName("PATCH com content nulo retorna 400")
		void patchNullContentReturns400() throws Exception {
			final var result = mockMvc.perform(patch(Routes.NOTE + "/" + BRUNO_PUBLIC_ID)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "content": null }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andReturn();
			assertBadRequestSingleProperty(result, "content", "must not be blank");
		}

		@Test
		@DisplayName("PATCH com content acima de 1000 caracteres retorna 400")
		void patchTooLongContentReturns400() throws Exception {
			final var body = "{\"content\":\"" + "a".repeat(Content.MAX_SIZE + 1) + "\"}";
			final var result = mockMvc.perform(patch(Routes.NOTE + "/" + BRUNO_PUBLIC_ID)
					.contentType(MediaType.APPLICATION_JSON)
					.content(body)
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andReturn();
			assertBadRequestSingleProperty(result, "content", "at most");
		}

		@Test
		@DisplayName("PATCH inexistente retorna 404")
		void patchMissingReturns404() throws Exception {
			final var result = mockMvc.perform(patch(Routes.NOTE + "/" + UNKNOWN_ID)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PUBLIC" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertNoContentBody(result);
		}

		@Test
		@DisplayName("DELETE de nota de outro perfil retorna 403")
		void deleteForeignNoteReturns403() throws Exception {
			final var natalia = IntegrationAuth.withSecurityAndBearer(webApplicationContext, NATALIA_ID);
			final var result = natalia.perform(delete(Routes.NOTE + "/" + BRUNO_PUBLIC_ID)
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isForbidden())
					.andReturn();
			final JsonNode n = objectMapper.readTree(responseBodyUtf8(result));
			assertThat(jsonObjectKeys(n)).containsExactly("id");
			assertThat(n.get("id").get(0).asText()).contains("authenticated profile");
			assertThat(noteRepository.findById(BRUNO_PUBLIC_ID)).isPresent();
		}

		@Test
		@DisplayName("DELETE de nota alheia por quem inclui MASTER retorna 204")
		void deleteForeignNoteByMasterReturns204() throws Exception {
			final var result = mockMvc.perform(delete(Routes.NOTE + "/" + BRUNO_PUBLIC_ID)
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNoContent())
					.andReturn();
			assertThat(result.getResponse().getContentAsByteArray()).as("corpo 204").isEmpty();
			entityManager.flush();
			entityManager.clear();
			assertThat(noteRepository.findById(BRUNO_PUBLIC_ID)).isEmpty();
			assertThat(noteRepository.findById(ALICE_SUBNOTE_BRUNO_PUBLIC_ID)).isEmpty();
			assertThat(noteRepository.findById(NATALIA_SUBNOTE_BRUNO_PROTECTED_ID)).isEmpty();
		}

		@Test
		@DisplayName("DELETE PROTECTED retorna 204")
		void deleteProtectedReturns204() throws Exception {
			mockMvc.perform(delete(Routes.NOTE + "/" + ALICE_PROTECTED_ID))
					.andExpect(status().isNoContent());
			assertThat(noteRepository.findById(ALICE_PROTECTED_ID)).isEmpty();
		}

		@Test
		@DisplayName("DELETE inexistente retorna 404")
		void deleteMissingReturns404() throws Exception {
			final var result = mockMvc.perform(delete(Routes.NOTE + "/" + UNKNOWN_ID))
					.andExpect(status().isNotFound())
					.andReturn();
			assertNoContentBody(result);
		}

		@Test
		@DisplayName("DELETE de subnota em /notes retorna 404")
		void deleteSubnoteOnNotesReturns404() throws Exception {
			final var result = mockMvc.perform(delete(Routes.NOTE + "/" + ALICE_SUBNOTE_PUBLIC_ONE_ID)
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertNoContentBody(result);
			assertThat(noteRepository.findById(ALICE_SUBNOTE_PUBLIC_ONE_ID)).isPresent();
		}

		@Test
		@DisplayName("DELETE da nota pai apaga as subnotas")
		void deleteParentRemovesSubnotes() throws Exception {
			mockMvc.perform(delete(Routes.NOTE + "/" + ALICE_PUBLIC_ONE_ID))
					.andExpect(status().isNoContent());
			entityManager.flush();
			entityManager.clear();
			assertThat(noteRepository.findById(ALICE_PUBLIC_ONE_ID)).isEmpty();
			assertThat(noteRepository.findById(ALICE_SUBNOTE_PUBLIC_ONE_ID)).isEmpty();
			assertThat(noteRepository.findById(BRUNO_SUBNOTE_ALICE_PUBLIC_ID)).isEmpty();
		}

		@Test
		@DisplayName("PUT de subnota em /notes retorna 404")
		void putSubnoteOnNotesReturns404() throws Exception {
			final var result = mockMvc.perform(put(Routes.NOTE + "/" + ALICE_SUBNOTE_PUBLIC_ONE_ID)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PRIVATE", "content": "x" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertNoContentBody(result);
		}
	}

	@Nested
	@Transactional
	@DisplayName("Visibilidade de leitura")
	class ReadVisibility {

		@Test
		@DisplayName("PUBLIC entre dois perfis sem bloqueio e sem hide omite hide")
		void publicNoteIsVisibleWithoutHide() throws Exception {
			final var natalia = bearer(RelationshipSettlementFixture.NATALIA_ID);
			final var otavio = bearer(RelationshipSettlementFixture.OTAVIO_ID);
			final JsonNode created = postNote(natalia, "PUBLIC", "Natalia public");
			assertNoteWithoutHide(created);
			final var id = UUID.fromString(created.get("id").asText());

			final MvcResult result = otavio.perform(get(Routes.NOTE + "/" + id).accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode body = objectMapper.readTree(responseBodyUtf8(result));
			assertNoteWithoutHide(body);
			assertThat(body.get("content").asText()).isEqualTo("Natalia public");
			assertThat(noteRepository.findById(id).orElseThrow().isHide()).isFalse();
		}

		@Test
		@DisplayName("PROTECTED fica visível ao originId com ACCEPTED e hide falso")
		void protectedNoteIsVisibleToAcceptedOrigin() throws Exception {
			final var patricia = bearer(RelationshipSettlementFixture.PATRICIA_ID);
			final var otavio = bearer(RelationshipSettlementFixture.OTAVIO_ID);
			final var id = noteId(postNote(patricia, "PROTECTED", "Patricia protected"));

			final MvcResult result = otavio.perform(get(Routes.NOTE + "/" + id).accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			assertNoteWithoutHide(objectMapper.readTree(responseBodyUtf8(result)));
		}

		@Test
		@DisplayName("PROTECTED fica oculta sem o par da seção de visibilidade")
		void protectedNoteStaysHiddenWithoutAcceptedPair() throws Exception {
			final var patricia = bearer(RelationshipSettlementFixture.PATRICIA_ID);
			final var otavio = bearer(RelationshipSettlementFixture.OTAVIO_ID);
			final var daniel = bearer(ProfileSettlementFixture.DANIEL_ID);
			final var protectedId = noteId(postNote(patricia, "PROTECTED", "Patricia protected"));
			final var oppositeId = noteId(postNote(otavio, "PROTECTED", "Otavio protected"));

			assertNotFound(daniel, protectedId);
			assertNotFound(patricia, oppositeId);

			final var pair = entityManager.find(
					RelationshipJpaEntity.class,
					new RelationshipId(
							RelationshipSettlementFixture.OTAVIO_ID,
							RelationshipSettlementFixture.PATRICIA_ID));
			pair.setHide(true);
			entityManager.flush();
			entityManager.clear();
			assertNotFound(otavio, protectedId);
		}

		@Test
		@DisplayName("PRIVATE fica visível só ao autor e a quem inclui MASTER")
		void privateNoteIsVisibleOnlyToAuthorAndMaster() throws Exception {
			final var natalia = bearer(RelationshipSettlementFixture.NATALIA_ID);
			final var otavio = bearer(RelationshipSettlementFixture.OTAVIO_ID);
			final JsonNode created = postNote(natalia, "PRIVATE", "Natalia private");
			final var id = noteId(created);
			assertNoteWithoutHide(created);

			assertNotFound(otavio, id);
			final MvcResult own = natalia.perform(get(Routes.NOTE + "/" + id).accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			assertNoteWithoutHide(objectMapper.readTree(responseBodyUtf8(own)));
			final MvcResult master = mockMvc.perform(get(Routes.NOTE + "/" + id).accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode body = objectMapper.readTree(responseBodyUtf8(master));
			assertNoteKeys(body);
			assertThat(body.get("hide").booleanValue()).isFalse();
		}

		@Test
		@DisplayName("o autor lê e grava a própria nota com hide verdadeiro")
		void authorReadsAndWritesHiddenNote() throws Exception {
			final var carla = bearer(CARLA_ID);
			final JsonNode created = postNote(carla, "PUBLIC", "Carla public");
			final var id = noteId(created);
			assertNoteWithoutHide(created);
			assertThat(noteRepository.findById(id).orElseThrow().isHide()).isTrue();

			final MvcResult own = carla.perform(get(Routes.NOTE + "/" + id).accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			assertNoteWithoutHide(objectMapper.readTree(responseBodyUtf8(own)));
			final MvcResult updated = carla.perform(put(Routes.NOTE + "/" + id)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PRIVATE", "content": "Carla privated" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			assertNoteWithoutHide(objectMapper.readTree(responseBodyUtf8(updated)));
			assertThat(noteRepository.findById(id).orElseThrow().isHide()).isTrue();
			assertThat(noteRepository.findById(id).orElseThrow().getContent()).isEqualTo("Carla privated");

			final MvcResult master = mockMvc.perform(get(Routes.NOTE + "/" + id).accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode body = objectMapper.readTree(responseBodyUtf8(master));
			assertThat(body.get("hide").booleanValue()).isTrue();
			assertThat(body.get("type").asText()).isEqualTo("PRIVATE");
		}

		@Test
		@DisplayName("hide verdadeiro esconde qualquer type de quem não inclui MASTER")
		void hiddenNoteIsInvisibleToForeignReader() throws Exception {
			final var carla = bearer(CARLA_ID);
			final var natalia = bearer(RelationshipSettlementFixture.NATALIA_ID);
			final var publicId = noteId(postNote(carla, "PUBLIC", "Carla public"));
			final var protectedId = noteId(postNote(carla, "PROTECTED", "Carla protected"));
			final var privateId = noteId(postNote(carla, "PRIVATE", "Carla private"));

			assertNotFound(natalia, publicId);
			assertNotFound(natalia, protectedId);
			assertNotFound(natalia, privateId);
			final var list = natalia.perform(get(Routes.NOTE)
					.param("profileId", CARLA_ID.toString())
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertNoContentBody(list);
		}

		@Test
		@DisplayName("os dois extremos de BLOCKED não veem a nota alheia")
		void blockedPairHidesNotesBothWays() throws Exception {
			final var patricia = bearer(RelationshipSettlementFixture.PATRICIA_ID);
			final var natalia = bearer(RelationshipSettlementFixture.NATALIA_ID);
			final var patriciaId = noteId(postNote(patricia, "PUBLIC", "Patricia public"));
			final var nataliaId = noteId(postNote(natalia, "PUBLIC", "Natalia public"));

			assertNotFound(natalia, patriciaId);
			assertNotFound(patricia, nataliaId);
			patricia.perform(get(Routes.NOTE + "/" + patriciaId).accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk());
			natalia.perform(get(Routes.NOTE + "/" + nataliaId).accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk());
			final MvcResult master = mockMvc.perform(get(Routes.NOTE + "/" + patriciaId).accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			assertThat(objectMapper.readTree(responseBodyUtf8(master)).get("hide").booleanValue()).isFalse();
		}

		@Test
		@DisplayName("escrita de nota visível e alheia responde 403 inclusive para MASTER")
		void visibleForeignWriteReturns403() throws Exception {
			final var natalia = bearer(RelationshipSettlementFixture.NATALIA_ID);
			final var otavio = bearer(RelationshipSettlementFixture.OTAVIO_ID);
			final var id = noteId(postNote(natalia, "PUBLIC", "Natalia public"));

			assertForbidden(otavio.perform(put(Routes.NOTE + "/" + id)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PRIVATE", "content": "Otavio" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isForbidden())
					.andReturn());
			assertForbidden(otavio.perform(patch(Routes.NOTE + "/" + id)
					.contentType(MediaType.APPLICATION_JSON)
					.content("{}")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isForbidden())
					.andReturn());
			assertForbidden(otavio.perform(delete(Routes.NOTE + "/" + id).accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isForbidden())
					.andReturn());
			assertForbidden(mockMvc.perform(put(Routes.NOTE + "/" + id)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PRIVATE", "content": "Alice" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isForbidden())
					.andReturn());
			assertThat(noteRepository.findById(id).orElseThrow().getContent()).isEqualTo("Natalia public");
		}

		@Test
		@DisplayName("escrita de nota invisível ou ausente responde 404 sem corpo")
		void invisibleOrMissingWriteReturns404() throws Exception {
			final var patricia = bearer(RelationshipSettlementFixture.PATRICIA_ID);
			final var natalia = bearer(RelationshipSettlementFixture.NATALIA_ID);
			final var otavio = bearer(RelationshipSettlementFixture.OTAVIO_ID);
			final var blockedId = noteId(postNote(patricia, "PUBLIC", "Patricia public"));
			final var privateId = noteId(postNote(otavio, "PRIVATE", "Otavio private"));

			assertNotFoundWrite(natalia, blockedId);
			assertNotFoundWrite(natalia, privateId);
			final var missing = natalia.perform(put(Routes.NOTE + "/" + UNKNOWN_ID)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PUBLIC", "content": "x" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertNoContentBody(missing);
			assertThat(noteRepository.findById(blockedId)).isPresent();
			assertThat(noteRepository.findById(privateId)).isPresent();
		}

		@Test
		@DisplayName("hide extra no corpo não altera o valor gravado")
		void extraHideIsIgnored() throws Exception {
			final var natalia = bearer(RelationshipSettlementFixture.NATALIA_ID);
			final var carla = bearer(CARLA_ID);
			final JsonNode writer = postRaw(natalia, """
					{ "type": "PUBLIC", "content": "Natalia", "hide": true }
					""");
			final JsonNode reader = postRaw(carla, """
					{ "type": "PUBLIC", "content": "Carla", "hide": false }
					""");

			assertNoteWithoutHide(writer);
			assertNoteWithoutHide(reader);
			assertThat(noteRepository.findById(noteId(writer)).orElseThrow().isHide()).isFalse();
			assertThat(noteRepository.findById(noteId(reader)).orElseThrow().isHide()).isTrue();
		}

		@Test
		@DisplayName("a lista e as contagens usam o conjunto visível")
		void listUsesVisibleSet() throws Exception {
			final var natalia = bearer(RelationshipSettlementFixture.NATALIA_ID);
			final MvcResult page = natalia.perform(get(Routes.NOTE).accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode root = objectMapper.readTree(responseBodyUtf8(page));
			assertThat(root.get("content").size()).isEqualTo(3);
			assertNoteWithoutHide(root.get("content").get(0));
			assertThat(root.get("content").get(0).get("id").asText()).isEqualTo(ALICE_PUBLIC_ONE_ID.toString());
			assertThat(root.get("content").get(1).get("id").asText()).isEqualTo(ALICE_PUBLIC_TWO_ID.toString());
			assertThat(root.get("content").get(2).get("id").asText()).isEqualTo(BRUNO_PUBLIC_ID.toString());

			final MvcResult cursor = natalia.perform(get(Routes.NOTE)
					.param("lastSeenId", ALICE_PUBLIC_ONE_ID.toString())
					.param("limit", "1")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode limited = objectMapper.readTree(responseBodyUtf8(cursor));
			assertThat(limited.get("content").size()).isEqualTo(1);
			assertThat(limited.get("content").get(0).get("id").asText()).isEqualTo(ALICE_PUBLIC_TWO_ID.toString());
			assertThat(limited.get("precedingElements").asLong()).isEqualTo(1);
			assertThat(limited.get("followingElements").asLong()).isEqualTo(1);

			final MvcResult alice = natalia.perform(get(Routes.NOTE)
					.param("profileId", ALICE_ID.toString())
					.param("type", "PUBLIC")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			assertThat(objectMapper.readTree(responseBodyUtf8(alice)).get("content").size()).isEqualTo(2);
			final var empty = natalia.perform(get(Routes.NOTE)
					.param("profileId", ALICE_ID.toString())
					.param("type", "PRIVATE")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertNoContentBody(empty);
		}

		@Test
		@DisplayName("o gatilho grava hide na entrada e na saída de READER")
		void triggerHidesNotesWhenProfileEntersAndLeavesReader() throws Exception {
			final var natalia = bearer(RelationshipSettlementFixture.NATALIA_ID);
			final var id = noteId(postNote(natalia, "PUBLIC", "Natalia public"));
			assertThat(noteRepository.findById(id).orElseThrow().isHide()).isFalse();

			changeType(RelationshipSettlementFixture.NATALIA_ID, Profile.Type.READER);
			assertThat(noteRepository.findById(id).orElseThrow().isHide()).isTrue();

			changeType(RelationshipSettlementFixture.NATALIA_ID, Profile.Type.WRITER);
			assertThat(noteRepository.findById(id).orElseThrow().isHide()).isFalse();
		}

		@Test
		@DisplayName("troca entre MASTER e WRITER não altera hide")
		void typeSwapBetweenMasterAndWriterKeepsHide() throws Exception {
			final var natalia = bearer(RelationshipSettlementFixture.NATALIA_ID);
			final var id = noteId(postNote(natalia, "PUBLIC", "Natalia public"));

			changeType(RelationshipSettlementFixture.NATALIA_ID, Profile.Type.MASTER);
			assertThat(noteRepository.findById(id).orElseThrow().isHide()).isFalse();
			changeType(RelationshipSettlementFixture.NATALIA_ID, Profile.Type.WRITER);
			assertThat(noteRepository.findById(id).orElseThrow().isHide()).isFalse();

			setHide(id, true);
			changeType(RelationshipSettlementFixture.NATALIA_ID, Profile.Type.MASTER);
			assertThat(noteRepository.findById(id).orElseThrow().isHide()).isTrue();
			changeType(RelationshipSettlementFixture.NATALIA_ID, Profile.Type.WRITER);
			assertThat(noteRepository.findById(id).orElseThrow().isHide()).isTrue();
		}

		private MockMvc bearer(final UUID profileId) {
			return IntegrationAuth.withSecurityAndBearer(webApplicationContext, profileId);
		}

		private JsonNode postNote(final MockMvc caller, final String type, final String content) throws Exception {
			return postRaw(caller, "{\"type\":\"" + type + "\",\"content\":\"" + content + "\"}");
		}

		private JsonNode postRaw(final MockMvc caller, final String body) throws Exception {
			final MvcResult result = caller.perform(post(Routes.NOTE)
					.contentType(MediaType.APPLICATION_JSON)
					.content(body)
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			return objectMapper.readTree(responseBodyUtf8(result));
		}

		private UUID noteId(final JsonNode node) {
			return UUID.fromString(node.get("id").asText());
		}

		private void assertNotFound(final MockMvc caller, final UUID id) throws Exception {
			final var result = caller.perform(get(Routes.NOTE + "/" + id).accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertNoContentBody(result);
		}

		private void assertForbidden(final MvcResult result) throws Exception {
			final JsonNode body = objectMapper.readTree(responseBodyUtf8(result));
			assertThat(jsonObjectKeys(body)).containsExactly("id");
		}

		private void assertNotFoundWrite(final MockMvc caller, final UUID id) throws Exception {
			final var put = caller.perform(put(Routes.NOTE + "/" + id)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PRIVATE", "content": "alheia" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertNoContentBody(put);
			final var patched = caller.perform(patch(Routes.NOTE + "/" + id)
					.contentType(MediaType.APPLICATION_JSON)
					.content("{}")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertNoContentBody(patched);
			final var deleted = caller.perform(delete(Routes.NOTE + "/" + id).accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertNoContentBody(deleted);
		}

		private void changeType(final UUID profileId, final Profile.Type type) {
			final var profile = entityManager.find(ProfileJpaEntity.class, profileId);
			if (type == Profile.Type.MASTER) {
				profile.setTwoFactor(true);
			}
			profile.setType(type);
			entityManager.flush();
			entityManager.clear();
		}

		private void setHide(final UUID noteId, final boolean hide) {
			final var note = entityManager.find(NoteJpaEntity.class, noteId);
			note.setHide(hide);
			entityManager.flush();
			entityManager.clear();
		}
	}

}
