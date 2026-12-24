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

import com.sajitar.backend.application.command.PatchValue;
import com.sajitar.backend.application.command.note.PatchSubnoteCommand;
import com.sajitar.backend.domain.exception.ForbiddenSubnoteException;
import com.sajitar.backend.domain.exception.SubnoteNotFoundException;
import com.sajitar.backend.domain.model.note.Note;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.port.note.NoteRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.relationship.RelationshipRepository;

import jakarta.validation.ConstraintViolationException;

@ExtendWith(MockitoExtension.class)
@DisplayName("PatchSubnoteUseCase")
class PatchSubnoteUseCaseTest {

    @Mock
    private NoteRepository notes;

    @Mock
    private ProfileRepository profiles;

    @Mock
    private RelationshipRepository relationships;

    private PatchSubnoteUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new PatchSubnoteUseCase(notes, profiles, relationships, NoteUseCaseFixture.VALIDATOR);
    }

    @Test
    @DisplayName("Atualiza o content e marca edited")
    void patchesContentAndMarksEdited() {
        final var existing = NoteUseCaseFixture.persistedSubnote();
        final var parent = NoteUseCaseFixture.persistedParent();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(notes.findById(parent.id())).thenReturn(Optional.of(parent));
        when(notes.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        final var saved = useCase.execute(
                new PatchSubnoteCommand(existing.id(), null, PatchValue.of("Texto parcial.")),
                NoteUseCaseFixture.PROFILE_ID);

        assertThat(saved.note().content()).isEqualTo("Texto parcial.");
        assertThat(saved.note().edited()).isTrue();
        assertThat(saved.note().noteId()).isEqualTo(existing.noteId());
    }

    @Test
    @DisplayName("Atualiza o type e marca edited")
    void patchesTypeAndMarksEdited() {
        final var existing = NoteUseCaseFixture.persistedSubnote();
        final var parent = NoteUseCaseFixture.persistedParent();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(notes.findById(parent.id())).thenReturn(Optional.of(parent));
        when(notes.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        final var saved = useCase.execute(
                new PatchSubnoteCommand(existing.id(), Note.Type.PROTECTED, null),
                NoteUseCaseFixture.PROFILE_ID);

        assertThat(saved.note().type()).isEqualTo(Note.Type.PROTECTED);
        assertThat(saved.note().edited()).isTrue();
    }

    @Test
    @DisplayName("Body vazio não persiste")
    void emptyPatchDoesNotSave() {
        final var existing = NoteUseCaseFixture.persistedSubnote();
        final var parent = NoteUseCaseFixture.persistedParent();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(notes.findById(parent.id())).thenReturn(Optional.of(parent));

        final var saved = useCase.execute(
                new PatchSubnoteCommand(existing.id(), null, null), NoteUseCaseFixture.PROFILE_ID);

        assertThat(saved.note()).isEqualTo(existing);
        verify(notes, never()).save(any());
    }

    @Test
    @DisplayName("Valores iguais não gravam")
    void sameValuesDoNotSave() {
        final var existing = NoteUseCaseFixture.persistedSubnote();
        final var parent = NoteUseCaseFixture.persistedParent();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(notes.findById(parent.id())).thenReturn(Optional.of(parent));

        final var saved = useCase.execute(
                new PatchSubnoteCommand(existing.id(), existing.type(), PatchValue.of(existing.content())),
                NoteUseCaseFixture.PROFILE_ID);

        assertThat(saved.note()).isEqualTo(existing);
        verify(notes, never()).save(any());
    }

    @Test
    @DisplayName("content nulo não consulta o repositório")
    void rejectsPresentNullContent() {
        final var thrown = catchThrowable(() -> useCase.execute(
                new PatchSubnoteCommand(NoteUseCaseFixture.SUBNOTE_ID, null, PatchValue.of(null)),
                NoteUseCaseFixture.PROFILE_ID));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        verify(notes, never()).findById(any());
    }

    @Test
    @DisplayName("MASTER vê a subnota alheia e recebe 403")
    void masterReceivesForbiddenOnForeignSubnote() {
        final var existing = NoteUseCaseFixture.persistedSubnote();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(profiles.findById(NoteUseCaseFixture.VIEWER_ID))
                .thenReturn(Optional.of(NoteUseCaseFixture.profile(Profile.Type.MASTER)));

        final var thrown = catchThrowable(() -> useCase.execute(
                new PatchSubnoteCommand(existing.id(), Note.Type.PRIVATE, null),
                NoteUseCaseFixture.VIEWER_ID));

        assertThat(thrown).isInstanceOf(ForbiddenSubnoteException.class);
        verify(notes, never()).save(any());
    }

    @Test
    @DisplayName("Pai ausente oculta a subnota do terceiro")
    void missingParentHidesFromThirdParty() {
        final var existing = NoteUseCaseFixture.persistedSubnote();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(notes.findById(existing.noteId())).thenReturn(Optional.empty());

        final var thrown = catchThrowable(() -> useCase.execute(
                new PatchSubnoteCommand(existing.id(), null, null), NoteUseCaseFixture.VIEWER_ID));

        assertThat(thrown).isInstanceOf(SubnoteNotFoundException.class);
        verify(notes, never()).save(any());
    }

    @Test
    @DisplayName("Autor da nota pai recebe 403")
    void parentAuthorReceivesForbidden() {
        final var existing = NoteUseCaseFixture.persistedSubnote(
                NoteUseCaseFixture.VIEWER_ID, Note.Type.PUBLIC, false);
        final var parent = NoteUseCaseFixture.persistedParent();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(notes.findById(parent.id())).thenReturn(Optional.of(parent));

        final var thrown = catchThrowable(() -> useCase.execute(
                new PatchSubnoteCommand(existing.id(), null, null), NoteUseCaseFixture.PROFILE_ID));

        assertThat(thrown).isInstanceOf(ForbiddenSubnoteException.class);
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
                new PatchSubnoteCommand(existing.id(), Note.Type.PRIVATE, null),
                NoteUseCaseFixture.PROFILE_ID));

        assertThat(thrown).isInstanceOf(ForbiddenSubnoteException.class);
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
                new PatchSubnoteCommand(existing.id(), null, null), NoteUseCaseFixture.VIEWER_ID));

        assertThat(thrown).isInstanceOf(SubnoteNotFoundException.class);
    }

    @Test
    @DisplayName("Nota raiz responde 404")
    void rootIsNotFound() {
        final var existing = NoteUseCaseFixture.persistedParent();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));

        final var thrown = catchThrowable(() -> useCase.execute(
                new PatchSubnoteCommand(existing.id(), null, null), NoteUseCaseFixture.PROFILE_ID));

        assertThat(thrown).isInstanceOf(SubnoteNotFoundException.class);
    }

    @Test
    @DisplayName("Id ausente responde 404")
    void missingIsNotFound() {
        when(notes.findById(NoteUseCaseFixture.SUBNOTE_ID)).thenReturn(Optional.empty());

        final var thrown = catchThrowable(() -> useCase.execute(
                new PatchSubnoteCommand(NoteUseCaseFixture.SUBNOTE_ID, null, null),
                NoteUseCaseFixture.PROFILE_ID));

        assertThat(thrown).isInstanceOf(SubnoteNotFoundException.class);
    }

    @Test
    @DisplayName("Pai ausente impede a edição do autor")
    void missingParentForbidsAuthor() {
        final var existing = NoteUseCaseFixture.persistedSubnote();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(notes.findById(existing.noteId())).thenReturn(Optional.empty());

        final var thrown = catchThrowable(() -> useCase.execute(
                new PatchSubnoteCommand(existing.id(), Note.Type.PRIVATE, null),
                NoteUseCaseFixture.PROFILE_ID));

        assertThat(thrown).isInstanceOf(ForbiddenSubnoteException.class);
    }

    @Test
    @DisplayName("hasChanges cobre type e content")
    void hasChangesSemantics() {
        assertThat(new PatchSubnoteCommand(NoteUseCaseFixture.SUBNOTE_ID, null, null).hasChanges()).isFalse();
        assertThat(new PatchSubnoteCommand(NoteUseCaseFixture.SUBNOTE_ID, Note.Type.PUBLIC, null).hasChanges())
                .isTrue();
        assertThat(new PatchSubnoteCommand(NoteUseCaseFixture.SUBNOTE_ID, null, PatchValue.of("x")).hasChanges())
                .isTrue();
    }

}
