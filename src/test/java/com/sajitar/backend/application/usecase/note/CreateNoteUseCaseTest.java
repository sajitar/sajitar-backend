package com.sajitar.backend.application.usecase.note;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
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

import com.sajitar.backend.application.command.note.CreateNoteCommand;
import com.sajitar.backend.domain.exception.ProfileUnavailableException;
import com.sajitar.backend.domain.model.note.Note;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.port.note.NoteRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.constraints.NotNull;

@ExtendWith(MockitoExtension.class)
@DisplayName("CreateNoteUseCase")
class CreateNoteUseCaseTest {

    @Mock
    private NoteRepository notes;

    @Mock
    private ProfileRepository profiles;

    private CreateNoteUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new CreateNoteUseCase(notes, profiles, NoteUseCaseFixture.VALIDATOR);
    }

    @Test
    @DisplayName("READER grava hide verdadeiro e omite a flag master")
    void persistsPublicForReader() {
        final var command = NoteUseCaseFixture.validCreateCommand();
        when(profiles.findById(command.profileId())).thenReturn(Optional.of(NoteUseCaseFixture.availableProfile()));
        when(notes.save(any(Note.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var created = useCase.execute(command);

        assertThat(created.master()).isFalse();
        assertThat(created.note().type()).isEqualTo(Note.Type.PUBLIC);
        assertThat(created.note().profileId()).isEqualTo(command.profileId());
        assertThat(created.note().content()).isEqualTo(command.content());
        assertThat(created.note().hide()).isTrue();
        assertThat(created.note().noteId()).isNull();
        assertThat(created.note().edited()).isFalse();
        final var captor = ArgumentCaptor.forClass(Note.class);
        verify(notes).save(captor.capture());
        assertThat(captor.getValue().profileId()).isEqualTo(command.profileId());
        assertThat(captor.getValue().hide()).isTrue();
        assertThat(captor.getValue().id()).isNotNull();
        verify(notes, never()).findById(any());
    }

    @Test
    @DisplayName("WRITER grava hide falso")
    void persistsHideFalseForWriter() {
        final var command = NoteUseCaseFixture.validCreateCommand();
        when(profiles.findById(command.profileId()))
                .thenReturn(Optional.of(NoteUseCaseFixture.profile(Profile.Type.WRITER)));
        when(notes.save(any(Note.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var created = useCase.execute(command);

        assertThat(created.master()).isFalse();
        assertThat(created.note().hide()).isFalse();
    }

    @Test
    @DisplayName("MASTER grava hide falso e devolve a flag master")
    void persistsHideFalseForMaster() {
        final var command = NoteUseCaseFixture.validCreateCommand();
        when(profiles.findById(command.profileId()))
                .thenReturn(Optional.of(NoteUseCaseFixture.profile(Profile.Type.MASTER)));
        when(notes.save(any(Note.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var created = useCase.execute(command);

        assertThat(created.master()).isTrue();
        assertThat(created.note().hide()).isFalse();
    }

    @Test
    @DisplayName("Persiste segunda nota PUBLIC do mesmo perfil")
    void persistsSecondPublicForSameProfile() {
        final var command = NoteUseCaseFixture.validCreateCommand();
        when(profiles.findById(command.profileId())).thenReturn(Optional.of(NoteUseCaseFixture.availableProfile()));
        when(notes.save(any(Note.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var first = useCase.execute(command).note();
        final var second = useCase.execute(command).note();

        assertThat(first.type()).isEqualTo(Note.Type.PUBLIC);
        assertThat(first.hide()).isTrue();
        assertThat(second.type()).isEqualTo(Note.Type.PUBLIC);
        assertThat(second.hide()).isTrue();
        verify(notes, times(2)).save(any(Note.class));
    }

    @Test
    @DisplayName("Persiste PROTECTED quando o perfil existe")
    void persistsProtected() {
        final var command = new CreateNoteCommand(
                NoteUseCaseFixture.PROFILE_ID, Note.Type.PROTECTED, "Protegida.");
        when(profiles.findById(command.profileId())).thenReturn(Optional.of(NoteUseCaseFixture.availableProfile()));
        when(notes.save(any(Note.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var saved = useCase.execute(command).note();

        assertThat(saved.type()).isEqualTo(Note.Type.PROTECTED);
        assertThat(saved.content()).isEqualTo("Protegida.");
        assertThat(saved.hide()).isTrue();
    }

    @Test
    @DisplayName("Perfil inexistente lança ProfileUnavailableException")
    void throwsWhenProfileIsMissing() {
        final var command = NoteUseCaseFixture.validCreateCommand();
        when(profiles.findById(command.profileId())).thenReturn(Optional.empty());

        final var thrown = catchThrowable(() -> useCase.execute(command));

        assertThat(thrown).isInstanceOf(ProfileUnavailableException.class);
        verify(notes, never()).save(any());
    }

    @Test
    @DisplayName("profileId nulo: não consulta repositórios")
    void rejectsNullProfileId() {
        final var thrown = catchThrowable(
                () -> useCase.execute(
                        new CreateNoteCommand(null, Note.Type.PUBLIC, NoteUseCaseFixture.CONTENT)));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        final var violation = ((ConstraintViolationException) thrown).getConstraintViolations().iterator().next();
        assertThat(violation.getConstraintDescriptor().getAnnotation().annotationType()).isEqualTo(NotNull.class);
        verify(profiles, never()).findById(any());
        verify(notes, never()).save(any());
    }

    @Test
    @DisplayName("type nulo: não consulta repositórios")
    void rejectsNullType() {
        final var thrown = catchThrowable(
                () -> useCase.execute(
                        new CreateNoteCommand(NoteUseCaseFixture.PROFILE_ID, null, NoteUseCaseFixture.CONTENT)));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        verify(profiles, never()).findById(any());
        verify(notes, never()).save(any());
    }

    @Test
    @DisplayName("content em branco: não consulta repositórios")
    void rejectsBlankContent() {
        final var thrown = catchThrowable(
                () -> useCase.execute(
                        new CreateNoteCommand(NoteUseCaseFixture.PROFILE_ID, Note.Type.PUBLIC, "")));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        verify(profiles, never()).findById(any());
        verify(notes, never()).save(any());
    }

    @Test
    @DisplayName("content nulo: não consulta repositórios")
    void rejectsNullContent() {
        final var thrown = catchThrowable(
                () -> useCase.execute(
                        new CreateNoteCommand(NoteUseCaseFixture.PROFILE_ID, Note.Type.PUBLIC, null)));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        verify(profiles, never()).findById(any());
        verify(notes, never()).save(any());
    }

}
