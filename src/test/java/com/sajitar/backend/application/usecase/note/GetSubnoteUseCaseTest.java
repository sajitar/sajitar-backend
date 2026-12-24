package com.sajitar.backend.application.usecase.note;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.sajitar.backend.domain.model.note.Note;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.port.note.NoteRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.relationship.RelationshipRepository;

import jakarta.validation.ConstraintViolationException;

@ExtendWith(MockitoExtension.class)
@DisplayName("GetSubnoteUseCase")
class GetSubnoteUseCaseTest {

    @Mock
    private NoteRepository notes;

    @Mock
    private ProfileRepository profiles;

    @Mock
    private RelationshipRepository relationships;

    private GetSubnoteUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new GetSubnoteUseCase(notes, profiles, relationships, NoteUseCaseFixture.VALIDATOR);
    }

    @Test
    @DisplayName("Subnota ausente devolve vazio")
    void returnsEmptyWhenMissing() {
        when(notes.findById(NoteUseCaseFixture.SUBNOTE_ID)).thenReturn(Optional.empty());

        assertThat(useCase.execute(NoteUseCaseFixture.SUBNOTE_ID, NoteUseCaseFixture.VIEWER_ID)).isEmpty();
        verify(profiles, never()).findById(any());
    }

    @Test
    @DisplayName("Nota raiz devolve vazio")
    void returnsEmptyWhenRoot() {
        final var root = NoteUseCaseFixture.persistedParent();
        when(notes.findById(root.id())).thenReturn(Optional.of(root));

        assertThat(useCase.execute(root.id(), NoteUseCaseFixture.PROFILE_ID)).isEmpty();
        verify(profiles, never()).findById(any());
    }

    @Test
    @DisplayName("O autor da subnota vê a própria linha")
    void authorSeesOwnSubnote() {
        final var existing = NoteUseCaseFixture.persistedSubnote();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));

        final var visible = useCase.execute(existing.id(), existing.profileId()).orElseThrow();

        assertThat(visible.note()).isEqualTo(existing);
        verify(notes, never()).findById(existing.noteId());
    }

    @Test
    @DisplayName("Quem inclui MASTER vê a subnota")
    void masterSeesSubnote() {
        final var existing = NoteUseCaseFixture.persistedSubnote(NoteUseCaseFixture.VIEWER_ID, Note.Type.PRIVATE, true);
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(profiles.findById(NoteUseCaseFixture.PROFILE_ID))
                .thenReturn(Optional.of(NoteUseCaseFixture.profile(Profile.Type.MASTER)));

        final var visible = useCase.execute(existing.id(), NoteUseCaseFixture.PROFILE_ID).orElseThrow();

        assertThat(visible.master()).isTrue();
        verify(notes, never()).findById(existing.noteId());
    }

    @Test
    @DisplayName("O autor da nota pai vê a subnota alheia")
    void parentAuthorSeesForeignSubnote() {
        final var existing = NoteUseCaseFixture.persistedSubnote(
                NoteUseCaseFixture.VIEWER_ID, Note.Type.PRIVATE, true);
        final var parent = NoteUseCaseFixture.persistedParent();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(notes.findById(parent.id())).thenReturn(Optional.of(parent));

        final var visible = useCase.execute(existing.id(), parent.profileId()).orElseThrow();

        assertThat(visible.note()).isEqualTo(existing);
    }

    @Test
    @DisplayName("O terceiro vê a subnota pela interseção")
    void thirdPartySeesByIntersection() {
        final var existing = NoteUseCaseFixture.persistedSubnote();
        final var parent = NoteUseCaseFixture.persistedParent();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(notes.findById(parent.id())).thenReturn(Optional.of(parent));

        final var visible = useCase.execute(existing.id(), NoteUseCaseFixture.VIEWER_ID).orElseThrow();

        assertThat(visible.note()).isEqualTo(existing);
        assertThat(visible.master()).isFalse();
    }

    @Test
    @DisplayName("O terceiro não vê quando a nota pai é PRIVATE")
    void thirdPartyMissesWhenParentIsPrivate() {
        final var existing = NoteUseCaseFixture.persistedSubnote();
        final var parent = new Note(
                NoteUseCaseFixture.PARENT_ID,
                NoteUseCaseFixture.PROFILE_ID,
                null,
                Note.Type.PRIVATE,
                NoteUseCaseFixture.CONTENT,
                false,
                false);
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(notes.findById(parent.id())).thenReturn(Optional.of(parent));

        assertThat(useCase.execute(existing.id(), NoteUseCaseFixture.VIEWER_ID)).isEmpty();
    }

    @Test
    @DisplayName("Pai ausente oculta a subnota do terceiro")
    void missingParentHidesFromThirdParty() {
        final var existing = NoteUseCaseFixture.persistedSubnote();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(notes.findById(existing.noteId())).thenReturn(Optional.empty());

        assertThat(useCase.execute(existing.id(), NoteUseCaseFixture.VIEWER_ID)).isEmpty();
    }

    @Test
    @DisplayName("Id nulo: não chama o repositório")
    void rejectsNullId() {
        final var thrown = catchThrowable(() -> useCase.execute(null, NoteUseCaseFixture.VIEWER_ID));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        verify(notes, never()).findById(any(UUID.class));
    }

}
