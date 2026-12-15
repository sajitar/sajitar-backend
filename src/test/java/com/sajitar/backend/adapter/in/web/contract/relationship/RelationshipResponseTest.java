package com.sajitar.backend.adapter.in.web.contract.relationship;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sajitar.backend.application.page.Page;
import com.sajitar.backend.domain.model.relationship.Relationship;

@DisplayName("RelationshipResponse")
class RelationshipResponseTest {

    private static final UUID ORIGIN = UUID.fromString("0198d979-b161-7000-58c8-f0adba7416cd");

    private static final UUID TARGET = UUID.fromString("0198dea0-0d61-7000-5742-4ff23951c1c6");

    private static final UUID OTHER = UUID.fromString("0198e8ec-c561-7000-04a7-63e9b10b1266");

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    @DisplayName("MASTER recebe type e hide, inclusive falso")
    void masterReceivesTypeAndHide() throws Exception {
        final var relationship = Relationship.create(ORIGIN, TARGET, Relationship.Type.PENDING);

        final var json = mapper.readTree(mapper.writeValueAsString(
                RelationshipResponse.from(relationship, OTHER, true)));

        assertThat(names(json)).containsExactly("originId", "targetId", "type", "hide");
        assertThat(json.get("hide").asBoolean()).isFalse();
        assertThat(json.get("type").asText()).isEqualTo("PENDING");
    }

    @Test
    @DisplayName("extremo recebe type e omite hide")
    void endpointOmitsHide() throws Exception {
        final var relationship = new Relationship(ORIGIN, TARGET, Relationship.Type.BLOCKED, true);

        final var json = mapper.readTree(mapper.writeValueAsString(
                RelationshipResponse.from(relationship, ORIGIN, false)));

        assertThat(names(json)).containsExactly("originId", "targetId", "type");
        assertThat(json.has("hide")).isFalse();
    }

    @Test
    @DisplayName("terceiro recebe só os ids")
    void thirdPartyReceivesOnlyIds() throws Exception {
        final var relationship = Relationship.create(ORIGIN, TARGET, Relationship.Type.ACCEPTED);

        final var json = mapper.readTree(mapper.writeValueAsString(
                RelationshipResponse.from(relationship, OTHER, false)));

        assertThat(names(json)).containsExactly("originId", "targetId");
    }

    @Test
    @DisplayName("página copia content e metadados")
    void pageCopiesMetadata() {
        final var relationship = Relationship.create(ORIGIN, TARGET, Relationship.Type.ACCEPTED);
        final var page = RelationshipPageResponse.from(new Page<>(List.of(relationship), 1, 2, true), OTHER, false);

        assertThat(page.precedingElements()).isEqualTo(1);
        assertThat(page.followingElements()).isEqualTo(2);
        assertThat(page.reverse()).isTrue();
        assertThat(page.content()).containsExactly(RelationshipResponse.from(relationship, OTHER, false));
    }

    private static List<String> names(final JsonNode node) {
        final var names = new ArrayList<String>();
        node.fieldNames().forEachRemaining(names::add);
        return names;
    }

}
