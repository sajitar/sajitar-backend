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

import com.sajitar.backend.application.command.note.DeleteNoteCommand;
import com.sajitar.backend.domain.exception.ForbiddenNoteException;
import com.sajitar.backend.domain.exception.NoteNotFoundException;
import com.sajitar.backend.domain.model.note.Note;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.port.note.NoteRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.relationship.RelationshipRepository;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.constraints.NotNull;

@ExtendWith(MockitoExtension.class)
@DisplayName("DeleteNoteUseCase")
class DeleteNoteUseCaseTest {

    @Mock
    private NoteRepository notes;

    @Mock
    private ProfileRepository profiles;

    @Mock
    private RelationshipRepository relationships;

    private DeleteNoteUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new DeleteNoteUseCase(notes, profiles, relationships, NoteUseCaseFixture.VALIDATOR);
    }

    @Test
    @DisplayName("Remove a nota")
    void deletesWhenPresent() {
        final var existing = NoteUseCaseFixture.persistedPublic();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));

        useCase.execute(new DeleteNoteCommand(existing.id()), NoteUseCaseFixture.PROFILE_ID);

        verify(notes).deleteById(existing.id());
    }

    @Test
    @DisplayName("Subnota responde 404 em /notes")
    void subnoteIsNotFound() {
        final var existing = NoteUseCaseFixture.persistedSubnote();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));

        final var thrown = catchThrowable(() -> useCase.execute(
                new DeleteNoteCommand(existing.id()), NoteUseCaseFixture.PROFILE_ID));

        assertThat(thrown).isInstanceOf(NoteNotFoundException.class);
        verify(notes, never()).deleteById(any());
        verify(profiles, never()).findById(any());
    }

    @Test
    @DisplayName("Autor remove a própria nota com hide verdadeiro")
    void authorDeletesHiddenNote() {
        final var existing = NoteUseCaseFixture.persisted(Note.Type.PRIVATE, true);
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));

        useCase.execute(new DeleteNoteCommand(existing.id()), NoteUseCaseFixture.PROFILE_ID);

        verify(notes).deleteById(existing.id());
    }

    @Test
    @DisplayName("Remove PROTECTED")
    void deletesProtected() {
        final var existing = NoteUseCaseFixture.persistedProtected();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));

        useCase.execute(new DeleteNoteCommand(existing.id()), NoteUseCaseFixture.PROFILE_ID);

        verify(notes).deleteById(existing.id());
    }

    @Test
    @DisplayName("Lança NoteNotFoundException quando o id não existe")
    void throwsWhenMissing() {
        when(notes.findById(NoteUseCaseFixture.ID)).thenReturn(Optional.empty());

        final var thrown = catchThrowable(() -> useCase.execute(
                new DeleteNoteCommand(NoteUseCaseFixture.ID), NoteUseCaseFixture.VIEWER_ID));

        assertThat(thrown).isInstanceOf(NoteNotFoundException.class);
        verify(notes, never()).deleteById(any());
        verify(profiles, never()).findById(any());
    }

    @Test
    @DisplayName("Nota invisível responde 404 antes do 403")
    void hiddenForeignNoteIsNotFound() {
        final var existing = NoteUseCaseFixture.persisted(Note.Type.PRIVATE, false);
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));

        final var thrown = catchThrowable(() -> useCase.execute(
                new DeleteNoteCommand(existing.id()), NoteUseCaseFixture.VIEWER_ID));

        assertThat(thrown).isInstanceOf(NoteNotFoundException.class);
        verify(notes, never()).deleteById(any());
    }

    @Test
    @DisplayName("Nota visível e alheia responde 403")
    void rejectsVisibleForeignNote() {
        final var existing = NoteUseCaseFixture.persistedPublic();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));

        final var thrown = catchThrowable(() -> useCase.execute(
                new DeleteNoteCommand(existing.id()), NoteUseCaseFixture.VIEWER_ID));

        assertThat(thrown).isInstanceOf(ForbiddenNoteException.class);
        verify(notes, never()).deleteById(any());
    }

    @Test
    @DisplayName("MASTER remove a nota alheia")
    void masterDeletesForeignNote() {
        final var existing = NoteUseCaseFixture.persistedPublic();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(profiles.findById(NoteUseCaseFixture.VIEWER_ID))
                .thenReturn(Optional.of(NoteUseCaseFixture.profile(Profile.Type.MASTER)));

        useCase.execute(new DeleteNoteCommand(existing.id()), NoteUseCaseFixture.VIEWER_ID);

        verify(notes).deleteById(existing.id());
    }

    @Test
    @DisplayName("MASTER remove a nota alheia com hide verdadeiro")
    void masterDeletesHiddenForeignNote() {
        final var existing = NoteUseCaseFixture.persisted(Note.Type.PUBLIC, true);
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(profiles.findById(NoteUseCaseFixture.VIEWER_ID))
                .thenReturn(Optional.of(NoteUseCaseFixture.profile(Profile.Type.MASTER)));

        useCase.execute(new DeleteNoteCommand(existing.id()), NoteUseCaseFixture.VIEWER_ID);

        verify(notes).deleteById(existing.id());
    }

    @Test
    @DisplayName("Id nulo: não consulta o repositório")
    void rejectsNullId() {
        final var thrown = catchThrowable(() -> useCase.execute(
                new DeleteNoteCommand(null), NoteUseCaseFixture.PROFILE_ID));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        final var violation = ((ConstraintViolationException) thrown).getConstraintViolations().iterator().next();
        assertThat(violation.getConstraintDescriptor().getAnnotation().annotationType()).isEqualTo(NotNull.class);
        verify(notes, never()).findById(any(UUID.class));
    }

}
