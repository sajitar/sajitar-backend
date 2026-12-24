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

import com.sajitar.backend.application.command.note.UpdateSubnoteCommand;
import com.sajitar.backend.domain.exception.ForbiddenSubnoteException;
import com.sajitar.backend.domain.exception.SubnoteNotFoundException;
import com.sajitar.backend.domain.model.note.Note;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.port.note.NoteRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.relationship.RelationshipRepository;

import jakarta.validation.ConstraintViolationException;

@ExtendWith(MockitoExtension.class)
@DisplayName("UpdateSubnoteUseCase")
class UpdateSubnoteUseCaseTest {

    @Mock
    private NoteRepository notes;

    @Mock
    private ProfileRepository profiles;

    @Mock
    private RelationshipRepository relationships;

    private UpdateSubnoteUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new UpdateSubnoteUseCase(notes, profiles, relationships, NoteUseCaseFixture.VALIDATOR);
    }

    @Test
    @DisplayName("Mudança real grava e marca edited")
    void appliesChangeAndMarksEdited() {
        final var existing = NoteUseCaseFixture.persistedSubnote();
        final var parent = NoteUseCaseFixture.persistedParent();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(notes.findById(parent.id())).thenReturn(Optional.of(parent));
        when(notes.save(any(Note.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var saved = useCase.execute(
                new UpdateSubnoteCommand(existing.id(), Note.Type.PRIVATE, "Texto novo."),
                NoteUseCaseFixture.PROFILE_ID);

        assertThat(saved.note().type()).isEqualTo(Note.Type.PRIVATE);
        assertThat(saved.note().content()).isEqualTo("Texto novo.");
        assertThat(saved.note().edited()).isTrue();
        assertThat(saved.note().noteId()).isEqualTo(existing.noteId());
        verify(notes).save(any(Note.class));
    }

    @Test
    @DisplayName("Troca só do content persiste o texto novo")
    void appliesContentChange() {
        final var existing = NoteUseCaseFixture.persistedSubnote();
        final var parent = NoteUseCaseFixture.persistedParent();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(notes.findById(parent.id())).thenReturn(Optional.of(parent));
        when(notes.save(any(Note.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var saved = useCase.execute(
                new UpdateSubnoteCommand(existing.id(), existing.type(), "Texto novo."),
                NoteUseCaseFixture.PROFILE_ID);

        assertThat(saved.note().content()).isEqualTo("Texto novo.");
        assertThat(saved.note().edited()).isTrue();
        verify(notes).save(any(Note.class));
    }

    @Test
    @DisplayName("Valores idênticos não persistem")
    void identicalValuesDoNotSave() {
        final var existing = NoteUseCaseFixture.persistedSubnote();
        final var parent = NoteUseCaseFixture.persistedParent();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(notes.findById(parent.id())).thenReturn(Optional.of(parent));

        final var saved = useCase.execute(
                new UpdateSubnoteCommand(existing.id(), existing.type(), existing.content()),
                NoteUseCaseFixture.PROFILE_ID);

        assertThat(saved.note()).isEqualTo(existing);
        assertThat(saved.note().edited()).isFalse();
        verify(notes, never()).save(any());
    }

    @Test
    @DisplayName("Autor com a nota pai invisível responde 403")
    void authorWithInvisibleParentIsForbidden() {
        final var existing = NoteUseCaseFixture.persistedSubnote();
        final var parent = new Note(
                NoteUseCaseFixture.PARENT_ID,
                NoteUseCaseFixture.VIEWER_ID,
                null,
                Note.Type.PRIVATE,
                NoteUseCaseFixture.CONTENT,
                false,
                false);
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(notes.findById(parent.id())).thenReturn(Optional.of(parent));

        final var thrown = catchThrowable(() -> useCase.execute(
                new UpdateSubnoteCommand(existing.id(), Note.Type.PRIVATE, "x"),
                NoteUseCaseFixture.PROFILE_ID));

        assertThat(thrown).isInstanceOf(ForbiddenSubnoteException.class);
        verify(notes, never()).save(any());
    }

    @Test
    @DisplayName("Autor da nota pai recebe 403 na subnota alheia")
    void parentAuthorReceivesForbidden() {
        final var existing = NoteUseCaseFixture.persistedSubnote(
                NoteUseCaseFixture.VIEWER_ID, Note.Type.PUBLIC, false);
        final var parent = NoteUseCaseFixture.persistedParent();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(notes.findById(parent.id())).thenReturn(Optional.of(parent));

        final var thrown = catchThrowable(() -> useCase.execute(
                new UpdateSubnoteCommand(existing.id(), Note.Type.PRIVATE, "x"),
                NoteUseCaseFixture.PROFILE_ID));

        assertThat(thrown).isInstanceOf(ForbiddenSubnoteException.class);
        verify(notes, never()).save(any());
    }

    @Test
    @DisplayName("MASTER vê a subnota alheia e recebe 403")
    void masterReceivesForbiddenOnForeignSubnote() {
        final var existing = NoteUseCaseFixture.persistedSubnote();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(profiles.findById(NoteUseCaseFixture.VIEWER_ID))
                .thenReturn(Optional.of(NoteUseCaseFixture.profile(Profile.Type.MASTER)));

        final var thrown = catchThrowable(() -> useCase.execute(
                new UpdateSubnoteCommand(existing.id(), Note.Type.PRIVATE, "x"),
                NoteUseCaseFixture.VIEWER_ID));

        assertThat(thrown).isInstanceOf(ForbiddenSubnoteException.class);
        verify(notes, never()).save(any());
    }

    @Test
    @DisplayName("Subnota invisível responde 404")
    void invisibleSubnoteIsNotFound() {
        final var existing = NoteUseCaseFixture.persistedSubnote(
                NoteUseCaseFixture.PROFILE_ID, Note.Type.PRIVATE, false);
        final var parent = NoteUseCaseFixture.persistedParent();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(notes.findById(parent.id())).thenReturn(Optional.of(parent));

        final var thrown = catchThrowable(() -> useCase.execute(
                new UpdateSubnoteCommand(existing.id(), Note.Type.PUBLIC, "x"),
                NoteUseCaseFixture.VIEWER_ID));

        assertThat(thrown).isInstanceOf(SubnoteNotFoundException.class);
        verify(notes, never()).save(any());
    }

    @Test
    @DisplayName("Nota raiz responde 404")
    void rootIsNotFound() {
        final var existing = NoteUseCaseFixture.persistedParent();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));

        final var thrown = catchThrowable(() -> useCase.execute(
                new UpdateSubnoteCommand(existing.id(), Note.Type.PUBLIC, "x"),
                NoteUseCaseFixture.PROFILE_ID));

        assertThat(thrown).isInstanceOf(SubnoteNotFoundException.class);
        verify(profiles, never()).findById(any());
    }

    @Test
    @DisplayName("Id ausente responde 404")
    void missingIsNotFound() {
        when(notes.findById(NoteUseCaseFixture.SUBNOTE_ID)).thenReturn(Optional.empty());

        final var thrown = catchThrowable(() -> useCase.execute(
                new UpdateSubnoteCommand(NoteUseCaseFixture.SUBNOTE_ID, Note.Type.PUBLIC, "x"),
                NoteUseCaseFixture.PROFILE_ID));

        assertThat(thrown).isInstanceOf(SubnoteNotFoundException.class);
    }

    @Test
    @DisplayName("Pai ausente oculta a subnota do terceiro")
    void missingParentHidesFromThirdParty() {
        final var existing = NoteUseCaseFixture.persistedSubnote();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(notes.findById(existing.noteId())).thenReturn(Optional.empty());

        final var thrown = catchThrowable(() -> useCase.execute(
                new UpdateSubnoteCommand(existing.id(), Note.Type.PRIVATE, "x"),
                NoteUseCaseFixture.VIEWER_ID));

        assertThat(thrown).isInstanceOf(SubnoteNotFoundException.class);
        verify(notes, never()).save(any());
    }

    @Test
    @DisplayName("Pai ausente impede a edição do autor")
    void missingParentForbidsAuthor() {
        final var existing = NoteUseCaseFixture.persistedSubnote();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(notes.findById(existing.noteId())).thenReturn(Optional.empty());

        final var thrown = catchThrowable(() -> useCase.execute(
                new UpdateSubnoteCommand(existing.id(), Note.Type.PRIVATE, "x"),
                NoteUseCaseFixture.PROFILE_ID));

        assertThat(thrown).isInstanceOf(ForbiddenSubnoteException.class);
    }

    @Test
    @DisplayName("type nulo: não consulta o repositório")
    void rejectsNullType() {
        final var thrown = catchThrowable(() -> useCase.execute(
                new UpdateSubnoteCommand(NoteUseCaseFixture.SUBNOTE_ID, null, NoteUseCaseFixture.CONTENT),
                NoteUseCaseFixture.PROFILE_ID));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        verify(notes, never()).findById(any(UUID.class));
    }

}
