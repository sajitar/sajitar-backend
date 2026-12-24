package com.sajitar.backend.application.usecase.note;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.sajitar.backend.application.command.note.DeleteSubnoteCommand;
import com.sajitar.backend.domain.exception.ForbiddenSubnoteException;
import com.sajitar.backend.domain.exception.SubnoteNotFoundException;
import com.sajitar.backend.domain.model.note.Note;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.port.note.NoteRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.relationship.RelationshipRepository;

import jakarta.validation.ConstraintViolationException;

@ExtendWith(MockitoExtension.class)
@DisplayName("DeleteSubnoteUseCase")
class DeleteSubnoteUseCaseTest {

    @Mock
    private NoteRepository notes;

    @Mock
    private ProfileRepository profiles;

    @Mock
    private RelationshipRepository relationships;

    private DeleteSubnoteUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new DeleteSubnoteUseCase(notes, profiles, relationships, NoteUseCaseFixture.VALIDATOR);
    }

    @Test
    @DisplayName("O autor remove a própria subnota")
    void authorDeletesOwn() {
        final var existing = NoteUseCaseFixture.persistedSubnote();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));

        useCase.execute(new DeleteSubnoteCommand(existing.id()), NoteUseCaseFixture.PROFILE_ID);

        verify(notes).deleteById(existing.id());
        verify(notes, never()).findById(existing.noteId());
    }

    @Test
    @DisplayName("O autor da nota pai remove a subnota alheia")
    void parentAuthorDeletesForeign() {
        final var existing = NoteUseCaseFixture.persistedSubnote(
                NoteUseCaseFixture.VIEWER_ID, Note.Type.PUBLIC, false);
        final var parent = NoteUseCaseFixture.persistedParent();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(notes.findById(parent.id())).thenReturn(Optional.of(parent));

        useCase.execute(new DeleteSubnoteCommand(existing.id()), NoteUseCaseFixture.PROFILE_ID);

        verify(notes).deleteById(existing.id());
    }

    @Test
    @DisplayName("MASTER remove a subnota")
    void masterDeletes() {
        final var existing = NoteUseCaseFixture.persistedSubnote();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(profiles.findById(NoteUseCaseFixture.VIEWER_ID))
                .thenReturn(Optional.of(NoteUseCaseFixture.profile(Profile.Type.MASTER)));

        useCase.execute(new DeleteSubnoteCommand(existing.id()), NoteUseCaseFixture.VIEWER_ID);

        verify(notes).deleteById(existing.id());
    }

    @Test
    @DisplayName("Terceiro que vê a subnota recebe 403")
    void thirdPartyReceivesForbidden() {
        final var existing = NoteUseCaseFixture.persistedSubnote();
        final var parent = NoteUseCaseFixture.persistedParent();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(notes.findById(parent.id())).thenReturn(Optional.of(parent));

        final var thrown = catchThrowable(() -> useCase.execute(
                new DeleteSubnoteCommand(existing.id()), NoteUseCaseFixture.VIEWER_ID));

        assertThat(thrown).isInstanceOf(ForbiddenSubnoteException.class);
        verify(notes, never()).deleteById(any());
    }

    @Test
    @DisplayName("Subnota invisível responde 404")
    void invisibleIsNotFound() {
        final var existing = NoteUseCaseFixture.persistedSubnote(
                NoteUseCaseFixture.PROFILE_ID, Note.Type.PRIVATE, false);
        final var parent = NoteUseCaseFixture.persistedParent();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(notes.findById(parent.id())).thenReturn(Optional.of(parent));

        final var thrown = catchThrowable(() -> useCase.execute(
                new DeleteSubnoteCommand(existing.id()), NoteUseCaseFixture.VIEWER_ID));

        assertThat(thrown).isInstanceOf(SubnoteNotFoundException.class);
        verify(notes, never()).deleteById(any());
    }

    @Test
    @DisplayName("Pai ausente oculta a subnota do terceiro")
    void missingParentHidesFromThirdParty() {
        final var existing = NoteUseCaseFixture.persistedSubnote();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(notes.findById(existing.noteId())).thenReturn(Optional.empty());

        final var thrown = catchThrowable(() -> useCase.execute(
                new DeleteSubnoteCommand(existing.id()), NoteUseCaseFixture.VIEWER_ID));

        assertThat(thrown).isInstanceOf(SubnoteNotFoundException.class);
    }

    @Test
    @DisplayName("PATCH vazio cobre hasChanges no comando de patch da subnota")
    void masterDeletesWithoutLoadingParent() {
        final var existing = NoteUseCaseFixture.persistedSubnote();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(profiles.findById(NoteUseCaseFixture.VIEWER_ID))
                .thenReturn(Optional.of(NoteUseCaseFixture.profile(Profile.Type.MASTER)));

        useCase.execute(new DeleteSubnoteCommand(existing.id()), NoteUseCaseFixture.VIEWER_ID);

        verify(notes).deleteById(existing.id());
        verify(notes, never()).findById(existing.noteId());
    }

    @Test
    @DisplayName("Nota raiz responde 404")
    void rootIsNotFound() {
        final var existing = NoteUseCaseFixture.persistedParent();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));

        final var thrown = catchThrowable(() -> useCase.execute(
                new DeleteSubnoteCommand(existing.id()), NoteUseCaseFixture.PROFILE_ID));

        assertThat(thrown).isInstanceOf(SubnoteNotFoundException.class);
        verify(notes, never()).deleteById(any());
    }

    @Test
    @DisplayName("Id ausente responde 404")
    void missingIsNotFound() {
        when(notes.findById(NoteUseCaseFixture.SUBNOTE_ID)).thenReturn(Optional.empty());

        final var thrown = catchThrowable(() -> useCase.execute(
                new DeleteSubnoteCommand(NoteUseCaseFixture.SUBNOTE_ID), NoteUseCaseFixture.PROFILE_ID));

        assertThat(thrown).isInstanceOf(SubnoteNotFoundException.class);
    }

    @Test
    @DisplayName("Id nulo: não consulta o repositório")
    void rejectsNullId() {
        final var thrown = catchThrowable(() -> useCase.execute(
                new DeleteSubnoteCommand(null), NoteUseCaseFixture.PROFILE_ID));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        verify(notes, never()).findById(any());
    }

}
