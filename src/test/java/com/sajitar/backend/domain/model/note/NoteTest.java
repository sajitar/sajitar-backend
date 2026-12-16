package com.sajitar.backend.domain.model.note;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.sajitar.backend.domain.exception.InvalidNoteTypeException;

@DisplayName("Note (agregado)")
class NoteTest {

    private static final UUID PROFILE_ID = UUID.fromString("01989bad-6161-7000-0ae9-f440b10578ec");

    private static final UUID VIEWER_ID = UUID.fromString("0198d979-b161-7000-58c8-f0adba7416cd");

    @Test
    @DisplayName("create gera id e preserva profileId, type, content e hide")
    void createGeneratesId() {
        final var created = Note.create(PROFILE_ID, Note.Type.PUBLIC, "Uma nota.", false);

        assertThat(created.id()).isNotNull();
        assertThat(created.profileId()).isEqualTo(PROFILE_ID);
        assertThat(created.type()).isEqualTo(Note.Type.PUBLIC);
        assertThat(created.content()).isEqualTo("Uma nota.");
        assertThat(created.hide()).isFalse();
    }

    @Test
    @DisplayName("withType copia id, profileId, content e hide")
    void withTypeCopiesRemainingFields() {
        final var original = Note.create(PROFILE_ID, Note.Type.PUBLIC, "Uma nota.", true);
        final var updated = original.withType(Note.Type.PRIVATE);

        assertThat(updated.id()).isEqualTo(original.id());
        assertThat(updated.profileId()).isEqualTo(original.profileId());
        assertThat(updated.content()).isEqualTo(original.content());
        assertThat(updated.hide()).isTrue();
        assertThat(updated.type()).isEqualTo(Note.Type.PRIVATE);
    }

    @Test
    @DisplayName("withContent copia id, profileId, type e hide")
    void withContentCopiesRemainingFields() {
        final var original = Note.create(PROFILE_ID, Note.Type.PUBLIC, "Uma nota.", true);
        final var updated = original.withContent("Outro texto.");

        assertThat(updated.id()).isEqualTo(original.id());
        assertThat(updated.profileId()).isEqualTo(original.profileId());
        assertThat(updated.type()).isEqualTo(original.type());
        assertThat(updated.hide()).isTrue();
        assertThat(updated.content()).isEqualTo("Outro texto.");
    }

    @Test
    @DisplayName("equals considera apenas o id e rejeita outros tipos")
    void equalsByIdOnly() {
        final var id = UUID.randomUUID();
        final var a = new Note(id, PROFILE_ID, Note.Type.PUBLIC, "a", false);
        final var b = new Note(id, UUID.randomUUID(), Note.Type.PRIVATE, "b", true);
        final var c = new Note(UUID.randomUUID(), PROFILE_ID, Note.Type.PUBLIC, "a", false);

        assertThat(a).isEqualTo(b).isNotEqualTo(c).isNotEqualTo("nao-e-note").isNotEqualTo(null);
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
    }

    @Test
    @DisplayName("o autor vê a própria nota antes de hide e do bloqueio")
    void authorSeesOwnNote() {
        final var note = new Note(UUID.randomUUID(), PROFILE_ID, Note.Type.PRIVATE, "a", true);

        assertThat(note.visibleTo(PROFILE_ID, false, false, true)).isTrue();
    }

    @Test
    @DisplayName("quem inclui MASTER vê a nota antes de hide e do bloqueio")
    void masterSeesAnyNote() {
        final var note = new Note(UUID.randomUUID(), PROFILE_ID, Note.Type.PRIVATE, "a", true);

        assertThat(note.visibleTo(VIEWER_ID, true, false, true)).isTrue();
    }

    @Test
    @DisplayName("hide verdadeiro oculta PUBLIC e PROTECTED de quem não é autor nem MASTER")
    void hideHidesForeignNote() {
        final var publicNote = new Note(UUID.randomUUID(), PROFILE_ID, Note.Type.PUBLIC, "a", true);
        final var protectedNote = new Note(UUID.randomUUID(), PROFILE_ID, Note.Type.PROTECTED, "a", true);

        assertThat(publicNote.visibleTo(VIEWER_ID, false, true, false)).isFalse();
        assertThat(protectedNote.visibleTo(VIEWER_ID, false, true, false)).isFalse();
    }

    @Test
    @DisplayName("BLOCKED em qualquer sentido oculta a nota alheia")
    void blockHidesForeignNote() {
        final var note = new Note(UUID.randomUUID(), PROFILE_ID, Note.Type.PUBLIC, "a", false);

        assertThat(note.visibleTo(VIEWER_ID, false, true, true)).isFalse();
    }

    @Test
    @DisplayName("PRIVATE fica oculta para quem não é o autor e não inclui MASTER")
    void privateNoteStaysHidden() {
        final var note = new Note(UUID.randomUUID(), PROFILE_ID, Note.Type.PRIVATE, "a", false);

        assertThat(note.visibleTo(VIEWER_ID, false, true, false)).isFalse();
    }

    @Test
    @DisplayName("PUBLIC sem hide e sem bloqueio fica visível")
    void publicNoteIsVisible() {
        final var note = new Note(UUID.randomUUID(), PROFILE_ID, Note.Type.PUBLIC, "a", false);

        assertThat(note.visibleTo(VIEWER_ID, false, false, false)).isTrue();
    }

    @Test
    @DisplayName("PROTECTED fica visível só com o par ACCEPTED informado")
    void protectedNoteFollowsAcceptedPair() {
        final var note = new Note(UUID.randomUUID(), PROFILE_ID, Note.Type.PROTECTED, "a", false);

        assertThat(note.visibleTo(VIEWER_ID, false, true, false)).isTrue();
        assertThat(note.visibleTo(VIEWER_ID, false, false, false)).isFalse();
    }

    @ParameterizedTest
    @EnumSource(Note.Type.class)
    @DisplayName("Type.parse aceita o nome do enum")
    void parseAcceptsEnumName(final Note.Type expected) {
        assertThat(Note.Type.parse(expected.name())).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = { "SECRET", "HIDDEN", "UNKNOWN", "", "0", "1", "2" })
    @DisplayName("Type.parse rejeita nomes desconhecidos")
    void parseRejectsUnknownNames(final String raw) {
        final var thrown = catchThrowable(() -> Note.Type.parse(raw));
        assertThat(thrown).isInstanceOf(InvalidNoteTypeException.class);
        assertThat(((InvalidNoteTypeException) thrown).rejectedValue()).isEqualTo(raw);
    }

    @Test
    @DisplayName("Type.parse rejeita nulo")
    void parseRejectsNull() {
        final var thrown = catchThrowable(() -> Note.Type.parse(null));
        assertThat(thrown).isInstanceOf(InvalidNoteTypeException.class);
        assertThat(((InvalidNoteTypeException) thrown).rejectedValue()).isEqualTo("null");
    }

}
