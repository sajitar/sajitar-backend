package com.sajitar.backend.domain.port.profile;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.model.relationship.Relationship;

@DisplayName("RelatedProfilePageCriteria")
class RelatedProfilePageCriteriaTest {

    private static final UUID CONTEXT = UUID.fromString("550e8400-e29b-41d4-a716-446655440088");

    private static final UUID VIEWER = UUID.fromString("550e8400-e29b-41d4-a716-446655440099");

    @Test
    @DisplayName("filtros e cursores cobrem nulo, em branco e preenchido")
    void filterAndCursorFlags() {
        final var id = UUID.randomUUID();
        assertThat(criteria(null, null, null, null).hasNameFilter()).isFalse();
        assertThat(criteria("   ", null, null, null).hasNameFilter()).isFalse();
        assertThat(criteria("Silva", null, null, null).hasNameFilter()).isTrue();

        assertThat(criteria(null, null, null, null).hasNickFilter()).isFalse();
        assertThat(criteria(null, "   ", null, null).hasNickFilter()).isFalse();
        assertThat(criteria(null, "ada", null, null).hasNickFilter()).isTrue();

        assertThat(criteria(null, null, null, id).hasCursor()).isFalse();
        assertThat(criteria(null, null, "   ", id).hasCursor()).isFalse();
        assertThat(criteria(null, null, "Maria Silva", null).hasCursor()).isFalse();
        assertThat(criteria(null, null, "Maria Silva", id).hasCursor()).isTrue();

        assertThat(nick(null, id).hasNickCursor()).isFalse();
        assertThat(nick("   ", id).hasNickCursor()).isFalse();
        assertThat(nick("ada", null).hasNickCursor()).isFalse();
        assertThat(nick("ada", id).hasNickCursor()).isTrue();
    }

    @Test
    @DisplayName("withCursor preserva o vínculo e troca o par de nome")
    void withCursorPreservesRelationship() {
        final var id = UUID.randomUUID();
        final var next = criteria("Silva", "ada", "Maria", null).withCursor("Otavio Pires", id, true);

        assertThat(next.contextId()).isEqualTo(CONTEXT);
        assertThat(next.contextAsOrigin()).isFalse();
        assertThat(next.relationshipType()).isEqualTo(Relationship.Type.ACCEPTED);
        assertThat(next.profileType()).isEqualTo(Profile.Type.WRITER);
        assertThat(next.nameContains()).isEqualTo("Silva");
        assertThat(next.nickContains()).isEqualTo("ada");
        assertThat(next.exact()).isTrue();
        assertThat(next.lastSeenName()).isEqualTo("Otavio Pires");
        assertThat(next.lastSeenNick()).isEqualTo("Maria");
        assertThat(next.lastSeenId()).isEqualTo(id);
        assertThat(next.limit()).isEqualTo(10);
        assertThat(next.reverse()).isTrue();
        assertThat(next.includeUnverified()).isTrue();
        assertThat(next.includeReaders()).isFalse();
        assertThat(next.viewerProfileId()).isEqualTo(VIEWER);
    }

    @Test
    @DisplayName("withNickCursor preserva o nome e troca o par de nick")
    void withNickCursorPreservesNameCursor() {
        final var id = UUID.randomUUID();
        final var next = criteria("Silva", "ada", "Maria Silva", id).withNickCursor("ada.lovelace", id, false);

        assertThat(next.contextAsOrigin()).isFalse();
        assertThat(next.relationshipType()).isEqualTo(Relationship.Type.ACCEPTED);
        assertThat(next.profileType()).isEqualTo(Profile.Type.WRITER);
        assertThat(next.nameContains()).isEqualTo("Silva");
        assertThat(next.exact()).isTrue();
        assertThat(next.lastSeenName()).isEqualTo("Maria Silva");
        assertThat(next.lastSeenNick()).isEqualTo("ada.lovelace");
        assertThat(next.lastSeenId()).isEqualTo(id);
        assertThat(next.reverse()).isFalse();
        assertThat(next.includeUnverified()).isTrue();
        assertThat(next.includeReaders()).isFalse();
        assertThat(next.viewerProfileId()).isEqualTo(VIEWER);
        assertThat(next.limit()).isEqualTo(10);
        assertThat(next.contextId()).isEqualTo(CONTEXT);
        assertThat(next.nickContains()).isEqualTo("ada");
    }

    private static RelatedProfilePageCriteria criteria(
            final String name,
            final String nick,
            final String lastSeenName,
            final UUID lastSeenId) {
        return new RelatedProfilePageCriteria(
                CONTEXT,
                false,
                Relationship.Type.ACCEPTED,
                Profile.Type.WRITER,
                name,
                nick,
                true,
                lastSeenName,
                "Maria",
                lastSeenId,
                10,
                false,
                true,
                false,
                VIEWER);
    }

    private static RelatedProfilePageCriteria nick(final String lastSeenNick, final UUID lastSeenId) {
        return new RelatedProfilePageCriteria(
                CONTEXT,
                true,
                null,
                null,
                null,
                "ada",
                false,
                null,
                lastSeenNick,
                lastSeenId,
                10,
                false,
                false,
                false,
                VIEWER);
    }

}
