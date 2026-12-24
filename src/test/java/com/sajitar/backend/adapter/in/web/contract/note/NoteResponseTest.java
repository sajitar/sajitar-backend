package com.sajitar.backend.adapter.in.web.contract.note;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.sajitar.backend.application.page.Page;
import com.sajitar.backend.domain.model.note.Note;

import tools.jackson.databind.json.JsonMapper;

@DisplayName("NoteResponse")
class NoteResponseTest {

    @Test
    @DisplayName("MASTER recebe hide verdadeiro e falso")
    void masterReceivesHide() throws Exception {
        final var hidden = note(true);
        final var shown = note(false);
        final var mapper = JsonMapper.builder().build();

        final var hiddenResponse = NoteResponse.from(hidden, true);
        final var shownResponse = NoteResponse.from(shown, true);

        assertThat(hiddenResponse.hide()).isTrue();
        assertThat(shownResponse.hide()).isFalse();
        assertThat(hiddenResponse.id()).isEqualTo(hidden.id());
        assertThat(hiddenResponse.profileId()).isEqualTo(hidden.profileId());
        assertThat(hiddenResponse.type()).isEqualTo(Note.Type.PUBLIC);
        assertThat(hiddenResponse.content()).isEqualTo("Uma nota.");
        assertThat(hiddenResponse.edited()).isFalse();
        assertThat(mapper.readTree(mapper.writeValueAsString(hiddenResponse)).get("hide").booleanValue()).isTrue();
        assertThat(mapper.readTree(mapper.writeValueAsString(shownResponse)).get("hide").booleanValue()).isFalse();
    }

    @Test
    @DisplayName("Quem não inclui MASTER omite hide")
    void nonMasterOmitsHide() throws Exception {
        final var response = NoteResponse.from(note(true), false);
        final var mapper = JsonMapper.builder().build();

        assertThat(response.hide()).isNull();
        assertThat(mapper.readTree(mapper.writeValueAsString(response)).has("hide")).isFalse();
    }

    @Test
    @DisplayName("página copia content, metadados e a flag master")
    void pageFromCopiesPage() throws Exception {
        final var note = Note.create(
                UUID.fromString("01989bad-6161-7000-0ae9-f440b10578ec"),
                Note.Type.PROTECTED,
                "Protegida.",
                true);
        final var masterPage = NotePageResponse.from(new Page<>(List.of(note), 1, 2, false), true);
        final var readerPage = NotePageResponse.from(new Page<>(List.of(note), 1, 2, false), false);
        final var mapper = JsonMapper.builder().build();

        assertThat(masterPage.content()).hasSize(1);
        assertThat(masterPage.content().getFirst().id()).isEqualTo(note.id());
        assertThat(masterPage.content().getFirst().type()).isEqualTo(Note.Type.PROTECTED);
        assertThat(masterPage.content().getFirst().content()).isEqualTo("Protegida.");
        assertThat(masterPage.content().getFirst().hide()).isTrue();
        assertThat(masterPage.precedingElements()).isEqualTo(1);
        assertThat(masterPage.followingElements()).isEqualTo(2);
        assertThat(masterPage.reverse()).isFalse();
        assertThat(readerPage.content().getFirst().hide()).isNull();
        assertThat(mapper.readTree(mapper.writeValueAsString(readerPage)).get("content").get(0).has("hide"))
                .isFalse();
    }

    private static Note note(final boolean hide) {
        return new Note(
                UUID.fromString("550e8400-e29b-41d4-a716-446655440000"),
                UUID.fromString("01989bad-6161-7000-0ae9-f440b10578ec"),
                null,
                Note.Type.PUBLIC,
                "Uma nota.",
                false,
                hide);
    }

}
