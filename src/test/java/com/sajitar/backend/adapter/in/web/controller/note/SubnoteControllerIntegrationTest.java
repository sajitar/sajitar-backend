package com.sajitar.backend.adapter.in.web.controller.note;

import static com.sajitar.backend.settlement.note.NoteSettlementFixture.ALICE_PRIVATED_ID;
import static com.sajitar.backend.settlement.note.NoteSettlementFixture.ALICE_PUBLIC_ONE_ID;
import static com.sajitar.backend.settlement.note.NoteSettlementFixture.ALICE_SUBNOTE_BRUNO_PUBLIC_ID;
import static com.sajitar.backend.settlement.note.NoteSettlementFixture.ALICE_SUBNOTE_PRIVATE_ID;
import static com.sajitar.backend.settlement.note.NoteSettlementFixture.ALICE_SUBNOTE_PUBLIC_ONE_ID;
import static com.sajitar.backend.settlement.note.NoteSettlementFixture.BRUNO_PUBLIC_ID;
import static com.sajitar.backend.settlement.note.NoteSettlementFixture.BRUNO_SUBNOTE_ALICE_PRIVATE_ID;
import static com.sajitar.backend.settlement.note.NoteSettlementFixture.BRUNO_SUBNOTE_ALICE_PUBLIC_ID;
import static com.sajitar.backend.settlement.note.NoteSettlementFixture.NATALIA_ID;
import static com.sajitar.backend.settlement.note.NoteSettlementFixture.NATALIA_SUBNOTE_ALICE_PUBLIC_ID;
import static com.sajitar.backend.settlement.note.NoteSettlementFixture.NATALIA_SUBNOTE_BRUNO_PROTECTED_ID;
import static com.sajitar.backend.settlement.profile.ProfileSettlementFixture.ALICE_ID;
import static com.sajitar.backend.settlement.profile.ProfileSettlementFixture.BRUNO_ID;
import static com.sajitar.backend.settlement.profile.ProfileSettlementFixture.CARLA_ID;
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
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.settlement.relationship.RelationshipSettlementFixture;

import jakarta.persistence.EntityManager;

/**
 * Integração do {@link SubnoteController} com a massa
 * {@code classpath:settlement/note.sql}.
 */
@SpringBootTest
@DisplayName("SubnoteController (integração HTTP + settlement)")
class SubnoteControllerIntegrationTest {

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

	private void assertSubnoteKeys(final JsonNode node) {
		assertThat(jsonObjectKeys(node)).containsExactlyInAnyOrder(
				"id", "profileId", "noteId", "type", "content", "edited", "hide");
	}

	private void assertSubnoteWithoutHide(final JsonNode node) {
		assertThat(jsonObjectKeys(node)).containsExactlyInAnyOrder(
				"id", "profileId", "noteId", "type", "content", "edited");
		assertThat(node.has("hide")).isFalse();
	}

	private MockMvc bearer(final UUID profileId) {
		return IntegrationAuth.withSecurityAndBearer(webApplicationContext, profileId);
	}

	@Nested
	@DisplayName("GET /subnotes/{id}")
	class GetById {

		@Test
		@DisplayName("200 com a subnota da Alice")
		void returns200WithAliceSubnote() throws Exception {
			final NoteJpaEntity expected = noteRepository.findById(ALICE_SUBNOTE_PUBLIC_ONE_ID).orElseThrow();
			final MvcResult result = mockMvc.perform(get(Routes.SUBNOTE + "/" + ALICE_SUBNOTE_PUBLIC_ONE_ID)
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
					.andReturn();
			final JsonNode n = objectMapper.readTree(responseBodyUtf8(result));
			assertSubnoteKeys(n);
			assertThat(n.get("id").asText()).isEqualTo(expected.getId().toString());
			assertThat(n.get("noteId").asText()).isEqualTo(ALICE_PUBLIC_ONE_ID.toString());
			assertThat(n.get("edited").booleanValue()).isFalse();
		}

		@Test
		@DisplayName("404 quando o id é de uma nota raiz")
		void returns404WhenIdIsRoot() throws Exception {
			final var result = mockMvc.perform(get(Routes.SUBNOTE + "/" + ALICE_PUBLIC_ONE_ID)
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertNoContentBody(result);
		}

		@Test
		@DisplayName("404 sem corpo quando a subnota não existe")
		void returns404WhenMissing() throws Exception {
			final var result = mockMvc.perform(get(Routes.SUBNOTE + "/" + UNKNOWN_ID).accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertNoContentBody(result);
		}

		@Test
		@DisplayName("400 quando o id na URL não é um UUID válido")
		void returns400WhenIdIsNotUuid() throws Exception {
			mockMvc.perform(get(Routes.SUBNOTE + "/nao-e-uuid").accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest());
		}
	}

	@Nested
	@DisplayName("GET /subnotes lista")
	class GetList {

		@Test
		@DisplayName("200 lista as subnotas da nota pai")
		void listsByNoteId() throws Exception {
			final MvcResult result = mockMvc.perform(get(Routes.SUBNOTE)
					.param("noteId", ALICE_PUBLIC_ONE_ID.toString())
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode root = objectMapper.readTree(responseBodyUtf8(result));
			assertThat(jsonObjectKeys(root)).containsExactlyInAnyOrder(
					"content", "precedingElements", "followingElements", "reverse");
			assertThat(root.get("content").size()).isEqualTo(3);
			assertThat(root.get("content").get(0).get("id").asText())
					.isEqualTo(ALICE_SUBNOTE_PUBLIC_ONE_ID.toString());
		}

		@Test
		@DisplayName("200 filtra type=PUBLIC")
		void listsPublicTypeFilter() throws Exception {
			final MvcResult result = mockMvc.perform(get(Routes.SUBNOTE)
					.param("noteId", ALICE_PUBLIC_ONE_ID.toString())
					.param("type", "PUBLIC")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode content = objectMapper.readTree(responseBodyUtf8(result)).get("content");
			assertThat(content.size()).isGreaterThan(0);
			assertThat(content.get(0).get("type").asText()).isEqualTo("PUBLIC");
		}

		@Test
		@DisplayName("404 quando a lista é vazia")
		void returns404WhenEmpty() throws Exception {
			final var result = mockMvc.perform(get(Routes.SUBNOTE)
					.param("profileId", CARLA_ID.toString())
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertNoContentBody(result);
		}

		@Test
		@DisplayName("400 quando noteId não é UUID")
		void returns400WhenNoteIdIsNotUuid() throws Exception {
			mockMvc.perform(get(Routes.SUBNOTE)
					.param("noteId", "nao-e-uuid")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest());
		}
	}

	@Nested
	@Transactional
	@DisplayName("POST/PUT/PATCH/DELETE /subnotes")
	class WriteSubnotes {

		@Test
		@DisplayName("POST cria subnota na nota pai visível")
		void postReturns200() throws Exception {
			final MvcResult result = mockMvc.perform(post(Routes.SUBNOTE)
					.param("noteId", ALICE_PUBLIC_ONE_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PUBLIC", "content": "Alice subnote extra", "noteId": "x", "edited": true }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode n = objectMapper.readTree(responseBodyUtf8(result));
			assertSubnoteKeys(n);
			assertThat(n.get("profileId").asText()).isEqualTo(ALICE_ID.toString());
			assertThat(n.get("noteId").asText()).isEqualTo(ALICE_PUBLIC_ONE_ID.toString());
			assertThat(n.get("edited").booleanValue()).isFalse();
			assertThat(n.get("hide").booleanValue()).isFalse();
		}

		@Test
		@DisplayName("POST sem noteId retorna 400")
		void postWithoutNoteIdReturns400() throws Exception {
			final var result = mockMvc.perform(post(Routes.SUBNOTE)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PUBLIC", "content": "x" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andReturn();
			final JsonNode n = objectMapper.readTree(responseBodyUtf8(result));
			assertThat(jsonObjectKeys(n)).contains("noteId");
		}

		@Test
		@DisplayName("POST com noteId de subnota retorna 404")
		void postOnSubnoteParentReturns404() throws Exception {
			final var result = mockMvc.perform(post(Routes.SUBNOTE)
					.param("noteId", ALICE_SUBNOTE_PUBLIC_ONE_ID.toString())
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
		@DisplayName("POST com nota pai ausente retorna 404")
		void postMissingParentReturns404() throws Exception {
			final var result = mockMvc.perform(post(Routes.SUBNOTE)
					.param("noteId", UNKNOWN_ID.toString())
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
		@DisplayName("PUT da autora marca edited")
		void putAuthorMarksEdited() throws Exception {
			final MvcResult result = mockMvc.perform(put(Routes.SUBNOTE + "/" + ALICE_SUBNOTE_PUBLIC_ONE_ID)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PROTECTED", "content": "Alice subnote edited" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode n = objectMapper.readTree(responseBodyUtf8(result));
			assertThat(n.get("edited").booleanValue()).isTrue();
			assertThat(n.get("noteId").asText()).isEqualTo(ALICE_PUBLIC_ONE_ID.toString());
			assertThat(noteRepository.findById(ALICE_SUBNOTE_PUBLIC_ONE_ID).orElseThrow().isEdited()).isTrue();
		}

		@Test
		@DisplayName("PUT idêntico não marca edited")
		void putIdenticalKeepsEdited() throws Exception {
			final MvcResult result = mockMvc.perform(put(Routes.SUBNOTE + "/" + ALICE_SUBNOTE_PUBLIC_ONE_ID)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PUBLIC", "content": "Alice subnote on public one" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode n = objectMapper.readTree(responseBodyUtf8(result));
			assertThat(n.get("edited").booleanValue()).isFalse();
		}

		@Test
		@DisplayName("PUT da subnota alheia retorna 403 inclusive MASTER")
		void putForeignReturns403() throws Exception {
			final var result = mockMvc.perform(put(Routes.SUBNOTE + "/" + BRUNO_SUBNOTE_ALICE_PUBLIC_ID)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PRIVATE", "content": "x" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isForbidden())
					.andReturn();
			final JsonNode n = objectMapper.readTree(responseBodyUtf8(result));
			assertThat(jsonObjectKeys(n)).containsExactly("id");
		}

		@Test
		@DisplayName("PATCH da autora marca edited")
		void patchAuthorMarksEdited() throws Exception {
			final MvcResult result = mockMvc.perform(patch(Routes.SUBNOTE + "/" + ALICE_SUBNOTE_PUBLIC_ONE_ID)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "content": "Alice subnote patched" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			assertThat(objectMapper.readTree(responseBodyUtf8(result)).get("edited").booleanValue()).isTrue();
		}

		@Test
		@DisplayName("PATCH do type da autora marca edited")
		void patchAuthorTypeMarksEdited() throws Exception {
			final MvcResult result = mockMvc.perform(patch(Routes.SUBNOTE + "/" + ALICE_SUBNOTE_PUBLIC_ONE_ID)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PROTECTED" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode n = objectMapper.readTree(responseBodyUtf8(result));
			assertThat(n.get("type").asText()).isEqualTo("PROTECTED");
			assertThat(n.get("edited").booleanValue()).isTrue();
		}

		@Test
		@DisplayName("DELETE da autora retorna 204")
		void deleteAuthorReturns204() throws Exception {
			mockMvc.perform(delete(Routes.SUBNOTE + "/" + ALICE_SUBNOTE_PUBLIC_ONE_ID))
					.andExpect(status().isNoContent());
			assertThat(noteRepository.findById(ALICE_SUBNOTE_PUBLIC_ONE_ID)).isEmpty();
		}

		@Test
		@DisplayName("DELETE da autora da nota pai retorna 204")
		void deleteParentAuthorReturns204() throws Exception {
			mockMvc.perform(delete(Routes.SUBNOTE + "/" + BRUNO_SUBNOTE_ALICE_PUBLIC_ID))
					.andExpect(status().isNoContent());
			assertThat(noteRepository.findById(BRUNO_SUBNOTE_ALICE_PUBLIC_ID)).isEmpty();
		}

		@Test
		@DisplayName("DELETE inexistente retorna 404")
		void deleteMissingReturns404() throws Exception {
			final var result = mockMvc.perform(delete(Routes.SUBNOTE + "/" + UNKNOWN_ID))
					.andExpect(status().isNotFound())
					.andReturn();
			assertNoContentBody(result);
		}
	}

	@Nested
	@Transactional
	@DisplayName("Visibilidade e escrita da subnota")
	class Visibility {

		@Test
		@DisplayName("Terceiro vê a subnota pela interseção e omite hide")
		void thirdPartySeesByIntersection() throws Exception {
			final var natalia = bearer(NATALIA_ID);
			final MvcResult result = natalia.perform(get(Routes.SUBNOTE + "/" + ALICE_SUBNOTE_PUBLIC_ONE_ID)
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			assertSubnoteWithoutHide(objectMapper.readTree(responseBodyUtf8(result)));
		}

		@Test
		@DisplayName("Terceiro não vê a subnota quando a nota pai é PRIVATE")
		void thirdPartyMissesWhenParentPrivate() throws Exception {
			final var natalia = bearer(NATALIA_ID);
			final var result = natalia.perform(get(Routes.SUBNOTE + "/" + BRUNO_SUBNOTE_ALICE_PRIVATE_ID)
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertNoContentBody(result);
		}

		@Test
		@DisplayName("Autor da subnota vê a própria linha com a nota pai PRIVATE")
		void authorSeesOwnWhenParentPrivate() throws Exception {
			final var bruno = bearer(BRUNO_ID);
			bruno.perform(get(Routes.SUBNOTE + "/" + BRUNO_SUBNOTE_ALICE_PRIVATE_ID)
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk());
		}

		@Test
		@DisplayName("Autor da nota pai vê a subnota da nota PRIVATE")
		void parentAuthorSeesSubnoteOnPrivate() throws Exception {
			mockMvc.perform(get(Routes.SUBNOTE + "/" + BRUNO_SUBNOTE_ALICE_PRIVATE_ID)
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk());
			mockMvc.perform(get(Routes.SUBNOTE + "/" + ALICE_SUBNOTE_PRIVATE_ID)
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk());
		}

		@Test
		@DisplayName("Autor da subnota com a nota pai invisível recebe 403 no PUT")
		void authorPutWhenParentInvisibleReturns403() throws Exception {
			final var natalia = bearer(NATALIA_ID);
			final MvcResult created = natalia.perform(post(Routes.SUBNOTE)
					.param("noteId", ALICE_PUBLIC_ONE_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PUBLIC", "content": "Natalia on Alice public" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final var id = objectMapper.readTree(responseBodyUtf8(created)).get("id").asText();
			mockMvc.perform(put(Routes.NOTE + "/" + ALICE_PUBLIC_ONE_ID)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PRIVATE", "content": "Alice public one" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk());
			natalia.perform(get(Routes.SUBNOTE + "/" + id).accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk());
			final var result = natalia.perform(put(Routes.SUBNOTE + "/" + id)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PRIVATE", "content": "x" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isForbidden())
					.andReturn();
			final JsonNode n = objectMapper.readTree(responseBodyUtf8(result));
			assertThat(jsonObjectKeys(n)).containsExactly("id");
		}

		@Test
		@DisplayName("Autor da subnota exclui a própria linha com a nota pai invisível")
		void authorDeletesWhenParentInvisible() throws Exception {
			final var natalia = bearer(NATALIA_ID);
			final MvcResult created = natalia.perform(post(Routes.SUBNOTE)
					.param("noteId", ALICE_PUBLIC_ONE_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PUBLIC", "content": "Natalia deletes later" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final var id = objectMapper.readTree(responseBodyUtf8(created)).get("id").asText();
			mockMvc.perform(put(Routes.NOTE + "/" + ALICE_PUBLIC_ONE_ID)
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PRIVATE", "content": "Alice public one" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk());
			natalia.perform(delete(Routes.SUBNOTE + "/" + id))
					.andExpect(status().isNoContent());
		}

		@Test
		@DisplayName("Terceiro que vê a subnota recebe 403 no DELETE")
		void thirdPartyDeleteReturns403() throws Exception {
			final var natalia = bearer(NATALIA_ID);
			final var result = natalia.perform(delete(Routes.SUBNOTE + "/" + ALICE_SUBNOTE_PUBLIC_ONE_ID)
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isForbidden())
					.andReturn();
			assertThat(jsonObjectKeys(objectMapper.readTree(responseBodyUtf8(result)))).containsExactly("id");
		}

		@Test
		@DisplayName("POST em nota pai invisível retorna 404")
		void postInvisibleParentReturns404() throws Exception {
			final var natalia = bearer(NATALIA_ID);
			final var result = natalia.perform(post(Routes.SUBNOTE)
					.param("noteId", ALICE_PRIVATED_ID.toString())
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
		@DisplayName("READER grava hide verdadeiro")
		void readerPersistsHideTrue() throws Exception {
			final var carla = bearer(CARLA_ID);
			final var profile = entityManager.find(ProfileJpaEntity.class, CARLA_ID);
			profile.setType(Profile.Type.WRITER);
			entityManager.flush();
			entityManager.clear();
			final MvcResult created = carla.perform(post(Routes.SUBNOTE)
					.param("noteId", BRUNO_PUBLIC_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PUBLIC", "content": "Carla writer subnote" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			assertSubnoteWithoutHide(objectMapper.readTree(responseBodyUtf8(created)));
			final var reader = entityManager.find(ProfileJpaEntity.class, CARLA_ID);
			reader.setType(Profile.Type.READER);
			entityManager.flush();
			entityManager.clear();
			final MvcResult hidden = carla.perform(post(Routes.SUBNOTE)
					.param("noteId", BRUNO_PUBLIC_ID.toString())
					.contentType(MediaType.APPLICATION_JSON)
					.content("""
							{ "type": "PUBLIC", "content": "Carla reader subnote" }
							""")
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final var id = UUID.fromString(objectMapper.readTree(responseBodyUtf8(hidden)).get("id").asText());
			assertThat(noteRepository.findById(id).orElseThrow().isHide()).isTrue();
		}

		@Test
		@DisplayName("PROTECTED sem ACCEPTED fica oculta ao terceiro")
		void protectedSubnoteHiddenWithoutAccepted() throws Exception {
			final var otavio = bearer(RelationshipSettlementFixture.OTAVIO_ID);
			final var result = otavio.perform(get(Routes.SUBNOTE + "/" + NATALIA_SUBNOTE_BRUNO_PROTECTED_ID)
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isNotFound())
					.andReturn();
			assertNoContentBody(result);
		}

		@Test
		@DisplayName("GET sem Bearer responde 401")
		void getWithoutBearerReturns401() throws Exception {
			final MockMvc anonymous = IntegrationAuth.withSecurity(webApplicationContext);
			anonymous.perform(get(Routes.SUBNOTE + "/" + NATALIA_SUBNOTE_ALICE_PUBLIC_ID)
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isUnauthorized());
		}

		@Test
		@DisplayName("lista da Natalia inclui a própria subnota e omite a da nota PRIVATE")
		void nataliaListOmitsPrivateParent() throws Exception {
			final var natalia = bearer(NATALIA_ID);
			final MvcResult result = natalia.perform(get(Routes.SUBNOTE)
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk())
					.andReturn();
			final JsonNode content = objectMapper.readTree(responseBodyUtf8(result)).get("content");
			final var ids = new HashSet<String>();
			content.forEach(node -> ids.add(node.get("id").asText()));
			assertThat(ids).contains(NATALIA_SUBNOTE_ALICE_PUBLIC_ID.toString());
			assertThat(ids).contains(ALICE_SUBNOTE_PUBLIC_ONE_ID.toString());
			assertThat(ids).doesNotContain(BRUNO_SUBNOTE_ALICE_PRIVATE_ID.toString());
			assertThat(ids).doesNotContain(ALICE_SUBNOTE_PRIVATE_ID.toString());
			assertSubnoteWithoutHide(content.get(0));
		}

		@Test
		@DisplayName("Alice MASTER vê a subnota da nota PRIVATE")
		void masterSeesPrivateParentSubnote() throws Exception {
			mockMvc.perform(get(Routes.SUBNOTE + "/" + ALICE_SUBNOTE_BRUNO_PUBLIC_ID)
					.accept(MediaType.APPLICATION_JSON))
					.andExpect(status().isOk());
		}
	}

}
