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
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.sajitar.backend.application.command.note.CreateSubnoteCommand;
import com.sajitar.backend.domain.exception.ProfileUnavailableException;
import com.sajitar.backend.domain.exception.SubnoteNotFoundException;
import com.sajitar.backend.domain.model.note.Note;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.port.note.NoteRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.relationship.RelationshipRepository;

import jakarta.validation.ConstraintViolationException;

@ExtendWith(MockitoExtension.class)
@DisplayName("CreateSubnoteUseCase")
class CreateSubnoteUseCaseTest {

    @Mock
    private NoteRepository notes;

    @Mock
    private ProfileRepository profiles;

    @Mock
    private RelationshipRepository relationships;

    private CreateSubnoteUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new CreateSubnoteUseCase(notes, profiles, relationships, NoteUseCaseFixture.VALIDATOR);
    }

    @Test
    @DisplayName("READER grava hide verdadeiro, noteId e edited falso")
    void persistsForReader() {
        final var command = validCommand();
        when(profiles.findById(command.profileId())).thenReturn(Optional.of(NoteUseCaseFixture.availableProfile()));
        when(notes.findById(command.noteId())).thenReturn(Optional.of(NoteUseCaseFixture.persistedParent()));
        when(notes.save(any(Note.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var created = useCase.execute(command);

        assertThat(created.master()).isFalse();
        assertThat(created.note().noteId()).isEqualTo(command.noteId());
        assertThat(created.note().edited()).isFalse();
        assertThat(created.note().hide()).isTrue();
        final var captor = ArgumentCaptor.forClass(Note.class);
        verify(notes).save(captor.capture());
        assertThat(captor.getValue().profileId()).isEqualTo(command.profileId());
        assertThat(captor.getValue().noteId()).isEqualTo(command.noteId());
    }

    @Test
    @DisplayName("WRITER grava hide falso")
    void persistsHideFalseForWriter() {
        final var command = validCommand();
        when(profiles.findById(command.profileId()))
                .thenReturn(Optional.of(NoteUseCaseFixture.profile(Profile.Type.WRITER)));
        when(notes.findById(command.noteId())).thenReturn(Optional.of(NoteUseCaseFixture.persistedParent()));
        when(notes.save(any(Note.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(useCase.execute(command).note().hide()).isFalse();
    }

    @Test
    @DisplayName("MASTER grava hide falso e devolve a flag master")
    void persistsHideFalseForMaster() {
        final var command = validCommand();
        when(profiles.findById(command.profileId()))
                .thenReturn(Optional.of(NoteUseCaseFixture.profile(Profile.Type.MASTER)));
        when(notes.findById(command.noteId())).thenReturn(Optional.of(
                new Note(
                        NoteUseCaseFixture.PARENT_ID,
                        NoteUseCaseFixture.VIEWER_ID,
                        null,
                        Note.Type.PRIVATE,
                        NoteUseCaseFixture.CONTENT,
                        false,
                        false)));
        when(notes.save(any(Note.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var created = useCase.execute(command);

        assertThat(created.master()).isTrue();
        assertThat(created.note().hide()).isFalse();
    }

    @Test
    @DisplayName("Perfil inexistente lança ProfileUnavailableException")
    void throwsWhenProfileIsMissing() {
        final var command = validCommand();
        when(profiles.findById(command.profileId())).thenReturn(Optional.empty());

        final var thrown = catchThrowable(() -> useCase.execute(command));

        assertThat(thrown).isInstanceOf(ProfileUnavailableException.class);
        verify(notes, never()).save(any());
    }

    @Test
    @DisplayName("Nota pai ausente lança SubnoteNotFoundException")
    void throwsWhenParentIsMissing() {
        final var command = validCommand();
        when(profiles.findById(command.profileId())).thenReturn(Optional.of(NoteUseCaseFixture.availableProfile()));
        when(notes.findById(command.noteId())).thenReturn(Optional.empty());

        final var thrown = catchThrowable(() -> useCase.execute(command));

        assertThat(thrown).isInstanceOf(SubnoteNotFoundException.class);
        verify(notes, never()).save(any());
    }

    @Test
    @DisplayName("noteId de subnota lança SubnoteNotFoundException")
    void throwsWhenParentIsSubnote() {
        final var command = validCommand();
        when(profiles.findById(command.profileId())).thenReturn(Optional.of(NoteUseCaseFixture.availableProfile()));
        when(notes.findById(command.noteId())).thenReturn(Optional.of(NoteUseCaseFixture.persistedSubnote()));

        final var thrown = catchThrowable(() -> useCase.execute(command));

        assertThat(thrown).isInstanceOf(SubnoteNotFoundException.class);
        verify(notes, never()).save(any());
    }

    @Test
    @DisplayName("Nota pai invisível lança SubnoteNotFoundException")
    void throwsWhenParentIsInvisible() {
        final var command = new CreateSubnoteCommand(
                NoteUseCaseFixture.VIEWER_ID, NoteUseCaseFixture.PARENT_ID, Note.Type.PUBLIC, NoteUseCaseFixture.CONTENT);
        when(profiles.findById(command.profileId()))
                .thenReturn(Optional.of(NoteUseCaseFixture.profile(Profile.Type.WRITER)));
        when(notes.findById(command.noteId())).thenReturn(Optional.of(
                new Note(
                        NoteUseCaseFixture.PARENT_ID,
                        NoteUseCaseFixture.PROFILE_ID,
                        null,
                        Note.Type.PRIVATE,
                        NoteUseCaseFixture.CONTENT,
                        false,
                        false)));

        final var thrown = catchThrowable(() -> useCase.execute(command));

        assertThat(thrown).isInstanceOf(SubnoteNotFoundException.class);
        verify(notes, never()).save(any());
    }

    @Test
    @DisplayName("noteId nulo: não consulta repositórios")
    void rejectsNullNoteId() {
        final var thrown = catchThrowable(() -> useCase.execute(new CreateSubnoteCommand(
                NoteUseCaseFixture.PROFILE_ID, null, Note.Type.PUBLIC, NoteUseCaseFixture.CONTENT)));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        verify(profiles, never()).findById(any());
        verify(notes, never()).findById(any());
        verify(notes, never()).save(any());
    }

    @Test
    @DisplayName("content em branco: não consulta repositórios")
    void rejectsBlankContent() {
        final var thrown = catchThrowable(() -> useCase.execute(new CreateSubnoteCommand(
                NoteUseCaseFixture.PROFILE_ID, NoteUseCaseFixture.PARENT_ID, Note.Type.PUBLIC, "")));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        verify(profiles, never()).findById(any());
        verify(notes, never()).save(any());
    }

    private static CreateSubnoteCommand validCommand() {
        return new CreateSubnoteCommand(
                NoteUseCaseFixture.PROFILE_ID,
                NoteUseCaseFixture.PARENT_ID,
                Note.Type.PUBLIC,
                NoteUseCaseFixture.CONTENT);
    }

}
