package com.sajitar.backend.domain.port.note;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.sajitar.backend.domain.model.note.Note;

@DisplayName("NotePageCriteria")
class NotePageCriteriaTest {

    private static final UUID VIEWER_ID = UUID.fromString("0198d979-b161-7000-58c8-f0adba7416cd");

    @Test
    @DisplayName("hasCursor é verdadeiro somente quando lastSeenId está preenchido")
    void hasCursorWhenLastSeenIdIsPresent() {
        final var profileId = UUID.randomUUID();
        final var lastSeenId = UUID.randomUUID();
        assertThat(criteria(profileId, null, null, 10, false).hasCursor()).isFalse();
        assertThat(criteria(profileId, Note.Type.PUBLIC, lastSeenId, 10, false).hasCursor()).isTrue();
    }

    @Test
    @DisplayName("hasTypeFilter é verdadeiro somente quando type está preenchido")
    void hasTypeFilterWhenTypeIsPresent() {
        final var profileId = UUID.randomUUID();
        assertThat(criteria(profileId, null, null, 10, false).hasTypeFilter()).isFalse();
        assertThat(criteria(profileId, Note.Type.PROTECTED, null, 10, false).hasTypeFilter()).isTrue();
    }

    @Test
    @DisplayName("hasProfileFilter é verdadeiro somente quando profileId está preenchido")
    void hasProfileFilterWhenProfileIdIsPresent() {
        final var profileId = UUID.randomUUID();
        assertThat(criteria(null, null, null, 10, false).hasProfileFilter()).isFalse();
        assertThat(criteria(profileId, null, null, 10, false).hasProfileFilter()).isTrue();
    }

    @Test
    @DisplayName("withCursor preserva perfil, type, limit, viewer e master")
    void withCursorReplacesIdAndReverse() {
        final var profileId = UUID.randomUUID();
        final var originalId = UUID.randomUUID();
        final var nextId = UUID.randomUUID();
        final var original = new NotePageCriteria(
                profileId, null, Note.Type.PUBLIC, originalId, 5, false, VIEWER_ID, true, false);
        final var next = original.withCursor(nextId, true);
        assertThat(next.profileId()).isEqualTo(profileId);
        assertThat(next.noteId()).isNull();
        assertThat(next.type()).isEqualTo(Note.Type.PUBLIC);
        assertThat(next.limit()).isEqualTo(5);
        assertThat(next.lastSeenId()).isEqualTo(nextId);
        assertThat(next.reverse()).isTrue();
        assertThat(next.viewerId()).isEqualTo(VIEWER_ID);
        assertThat(next.master()).isTrue();
        assertThat(next.subnote()).isFalse();
    }

    @Test
    @DisplayName("hasNoteFilter é verdadeiro somente quando noteId está preenchido")
    void hasNoteFilterWhenNoteIdIsPresent() {
        final var noteId = UUID.randomUUID();
        assertThat(criteria(null, null, null, 10, false).hasNoteFilter()).isFalse();
        assertThat(new NotePageCriteria(null, noteId, null, null, 10, false, VIEWER_ID, false, true).hasNoteFilter())
                .isTrue();
    }

    private static NotePageCriteria criteria(
            final UUID profileId,
            final Note.Type type,
            final UUID lastSeenId,
            final int limit,
            final boolean reverse) {
        return new NotePageCriteria(profileId, null, type, lastSeenId, limit, reverse, VIEWER_ID, false, false);
    }

}
