package com.sajitar.backend.adapter.in.web.contract.note;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.sajitar.backend.application.page.Page;
import com.sajitar.backend.domain.model.note.Note;

import tools.jackson.databind.json.JsonMapper;

@DisplayName("SubnoteResponse")
class SubnoteResponseTest {

    @Test
    @DisplayName("MASTER recebe hide e noteId")
    void masterReceivesHideAndNoteId() throws Exception {
        final var note = subnote(true);
        final var response = SubnoteResponse.from(note, true);
        final var mapper = JsonMapper.builder().build();

        assertThat(response.hide()).isTrue();
        assertThat(response.noteId()).isEqualTo(note.noteId());
        assertThat(response.edited()).isFalse();
        assertThat(mapper.readTree(mapper.writeValueAsString(response)).get("hide").booleanValue()).isTrue();
        assertThat(mapper.readTree(mapper.writeValueAsString(response)).has("noteId")).isTrue();
    }

    @Test
    @DisplayName("Quem não inclui MASTER omite hide")
    void nonMasterOmitsHide() throws Exception {
        final var response = SubnoteResponse.from(subnote(true), false);
        final var mapper = JsonMapper.builder().build();

        assertThat(response.hide()).isNull();
        assertThat(mapper.readTree(mapper.writeValueAsString(response)).has("hide")).isFalse();
        assertThat(mapper.readTree(mapper.writeValueAsString(response)).get("edited").booleanValue()).isFalse();
    }

    @Test
    @DisplayName("página copia content, metadados e a flag master")
    void pageFromCopiesPage() {
        final var note = Note.create(
                UUID.fromString("01989bad-6161-7000-0ae9-f440b10578ec"),
                UUID.fromString("019c3000-a111-7000-8000-111111111111"),
                Note.Type.PROTECTED,
                "Protegida.",
                true);
        final var masterPage = SubnotePageResponse.from(new Page<>(List.of(note), 1, 2, false), true);
        final var readerPage = SubnotePageResponse.from(new Page<>(List.of(note), 1, 2, false), false);

        assertThat(masterPage.content()).hasSize(1);
        assertThat(masterPage.content().getFirst().noteId()).isEqualTo(note.noteId());
        assertThat(masterPage.content().getFirst().hide()).isTrue();
        assertThat(readerPage.content().getFirst().hide()).isNull();
        assertThat(masterPage.precedingElements()).isEqualTo(1);
        assertThat(masterPage.followingElements()).isEqualTo(2);
        assertThat(masterPage.reverse()).isFalse();
    }

    private static Note subnote(final boolean hide) {
        return new Note(
                UUID.fromString("019c3000-a211-7000-8000-aaaaaaaaaaaa"),
                UUID.fromString("01989bad-6161-7000-0ae9-f440b10578ec"),
                UUID.fromString("019c3000-a111-7000-8000-111111111111"),
                Note.Type.PUBLIC,
                "Uma subnota.",
                false,
                hide);
    }

}
