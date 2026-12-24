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
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.sajitar.backend.application.command.note.UpdateNoteCommand;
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
@DisplayName("UpdateNoteUseCase")
class UpdateNoteUseCaseTest {

    @Mock
    private NoteRepository notes;

    @Mock
    private ProfileRepository profiles;

    @Mock
    private RelationshipRepository relationships;

    private UpdateNoteUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new UpdateNoteUseCase(notes, profiles, relationships, NoteUseCaseFixture.VALIDATOR);
    }

    @Test
    @DisplayName("Troca de tipo persiste com o type novo e preserva hide")
    void appliesTypeChange() {
        final var existing = NoteUseCaseFixture.persistedPublic();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(notes.save(any(Note.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var saved = useCase.execute(
                new UpdateNoteCommand(existing.id(), Note.Type.PRIVATE, existing.content()),
                NoteUseCaseFixture.PROFILE_ID);

        assertThat(saved.master()).isFalse();
        assertThat(saved.note().id()).isEqualTo(existing.id());
        assertThat(saved.note().profileId()).isEqualTo(existing.profileId());
        assertThat(saved.note().type()).isEqualTo(Note.Type.PRIVATE);
        assertThat(saved.note().content()).isEqualTo(existing.content());
        assertThat(saved.note().hide()).isFalse();
        assertThat(saved.note().edited()).isTrue();
        final var captor = ArgumentCaptor.forClass(Note.class);
        verify(notes).save(captor.capture());
        assertThat(captor.getValue().id()).isEqualTo(existing.id());
        assertThat(captor.getValue().hide()).isFalse();
        assertThat(captor.getValue().edited()).isTrue();
    }

    @Test
    @DisplayName("Autor com hide verdadeiro grava e preserva hide")
    void authorKeepsHideTrue() {
        final var existing = NoteUseCaseFixture.persisted(Note.Type.PUBLIC, true);
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(profiles.findById(NoteUseCaseFixture.PROFILE_ID))
                .thenReturn(Optional.of(NoteUseCaseFixture.profile(Profile.Type.MASTER)));
        when(notes.save(any(Note.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var saved = useCase.execute(
                new UpdateNoteCommand(existing.id(), Note.Type.PRIVATE, "Texto novo."),
                NoteUseCaseFixture.PROFILE_ID);

        assertThat(saved.master()).isTrue();
        assertThat(saved.note().hide()).isTrue();
        assertThat(saved.note().type()).isEqualTo(Note.Type.PRIVATE);
        assertThat(saved.note().content()).isEqualTo("Texto novo.");
    }

    @Test
    @DisplayName("Troca só do content persiste o texto novo")
    void appliesContentChange() {
        final var existing = NoteUseCaseFixture.persistedPublic();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(notes.save(any(Note.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var saved = useCase.execute(
                new UpdateNoteCommand(existing.id(), existing.type(), "Texto novo."),
                NoteUseCaseFixture.PROFILE_ID);

        assertThat(saved.note().type()).isEqualTo(existing.type());
        assertThat(saved.note().content()).isEqualTo("Texto novo.");
        assertThat(saved.note().hide()).isFalse();
        verify(notes).save(any(Note.class));
    }

    @Test
    @DisplayName("Valores idênticos não persistem")
    void identicalValuesDoNotSave() {
        final var existing = NoteUseCaseFixture.persistedPublic();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));

        final var saved = useCase.execute(
                NoteUseCaseFixture.identicalUpdateCommand(), NoteUseCaseFixture.PROFILE_ID);

        assertThat(saved.note()).isEqualTo(existing);
        assertThat(saved.note().edited()).isFalse();
        verify(notes, never()).save(any());
    }

    @Test
    @DisplayName("Subnota responde 404 em /notes")
    void subnoteIsNotFound() {
        final var existing = NoteUseCaseFixture.persistedSubnote();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));

        final var thrown = catchThrowable(() -> useCase.execute(
                new UpdateNoteCommand(existing.id(), Note.Type.PRIVATE, "x"),
                NoteUseCaseFixture.PROFILE_ID));

        assertThat(thrown).isInstanceOf(NoteNotFoundException.class);
        verify(notes, never()).save(any());
        verify(profiles, never()).findById(any());
    }

    @Test
    @DisplayName("Lança NoteNotFoundException quando o id não existe")
    void throwsWhenMissing() {
        when(notes.findById(NoteUseCaseFixture.ID)).thenReturn(Optional.empty());

        final var thrown = catchThrowable(() -> useCase.execute(
                NoteUseCaseFixture.identicalUpdateCommand(),
                NoteUseCaseFixture.VIEWER_ID));

        assertThat(thrown).isInstanceOf(NoteNotFoundException.class);
        verify(notes, never()).save(any());
        verify(profiles, never()).findById(any());
    }

    @Test
    @DisplayName("Nota invisível responde 404 antes do 403")
    void hiddenForeignNoteIsNotFound() {
        final var existing = NoteUseCaseFixture.persisted(Note.Type.PRIVATE, false);
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));

        final var thrown = catchThrowable(() -> useCase.execute(
                NoteUseCaseFixture.identicalUpdateCommand(), NoteUseCaseFixture.VIEWER_ID));

        assertThat(thrown).isInstanceOf(NoteNotFoundException.class);
        verify(notes, never()).save(any());
    }

    @Test
    @DisplayName("Nota visível e alheia responde 403")
    void rejectsVisibleForeignNote() {
        final var existing = NoteUseCaseFixture.persistedPublic();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));

        final var thrown = catchThrowable(() -> useCase.execute(
                NoteUseCaseFixture.identicalUpdateCommand(), NoteUseCaseFixture.VIEWER_ID));

        assertThat(thrown).isInstanceOf(ForbiddenNoteException.class);
        verify(notes, never()).save(any());
    }

    @Test
    @DisplayName("MASTER vê a nota alheia e recebe 403")
    void masterReceivesForbiddenOnForeignNote() {
        final var existing = NoteUseCaseFixture.persisted(Note.Type.PRIVATE, true);
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(profiles.findById(NoteUseCaseFixture.VIEWER_ID))
                .thenReturn(Optional.of(NoteUseCaseFixture.profile(Profile.Type.MASTER)));

        final var thrown = catchThrowable(() -> useCase.execute(
                NoteUseCaseFixture.identicalUpdateCommand(), NoteUseCaseFixture.VIEWER_ID));

        assertThat(thrown).isInstanceOf(ForbiddenNoteException.class);
        verify(notes, never()).save(any());
    }

    @Test
    @DisplayName("type nulo: não consulta o repositório")
    void rejectsNullType() {
        final var thrown = catchThrowable(
                () -> useCase.execute(
                        new UpdateNoteCommand(NoteUseCaseFixture.ID, null, NoteUseCaseFixture.CONTENT),
                        NoteUseCaseFixture.PROFILE_ID));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        final var violation = ((ConstraintViolationException) thrown).getConstraintViolations().iterator().next();
        assertThat(violation.getConstraintDescriptor().getAnnotation().annotationType()).isEqualTo(NotNull.class);
        verify(notes, never()).findById(any());
    }

    @Test
    @DisplayName("content em branco: não consulta o repositório")
    void rejectsBlankContent() {
        final var thrown = catchThrowable(
                () -> useCase.execute(
                        new UpdateNoteCommand(NoteUseCaseFixture.ID, Note.Type.PUBLIC, ""),
                        NoteUseCaseFixture.PROFILE_ID));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        verify(notes, never()).findById(any());
    }

    @Test
    @DisplayName("content nulo: não consulta o repositório")
    void rejectsNullContent() {
        final var thrown = catchThrowable(
                () -> useCase.execute(
                        new UpdateNoteCommand(NoteUseCaseFixture.ID, Note.Type.PUBLIC, null),
                        NoteUseCaseFixture.PROFILE_ID));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        verify(notes, never()).findById(any());
    }

    @Test
    @DisplayName("Id nulo: não consulta o repositório")
    void rejectsNullId() {
        final var thrown = catchThrowable(
                () -> useCase.execute(
                        new UpdateNoteCommand(null, Note.Type.PUBLIC, NoteUseCaseFixture.CONTENT),
                        NoteUseCaseFixture.PROFILE_ID));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        final var violation = ((ConstraintViolationException) thrown).getConstraintViolations().iterator().next();
        assertThat(violation.getConstraintDescriptor().getAnnotation().annotationType()).isEqualTo(NotNull.class);
        verify(notes, never()).findById(any(UUID.class));
    }

}
