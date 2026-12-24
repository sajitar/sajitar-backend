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
import com.sajitar.backend.domain.model.relationship.Relationship;
import com.sajitar.backend.domain.port.note.NoteRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.relationship.RelationshipRepository;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.constraints.NotNull;

@ExtendWith(MockitoExtension.class)
@DisplayName("GetNoteUseCase")
class GetNoteUseCaseTest {

    @Mock
    private NoteRepository notes;

    @Mock
    private ProfileRepository profiles;

    @Mock
    private RelationshipRepository relationships;

    private GetNoteUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new GetNoteUseCase(notes, profiles, relationships, NoteUseCaseFixture.VALIDATOR);
    }

    @Test
    @DisplayName("Nota ausente devolve vazio antes dos fatos de visibilidade")
    void returnsEmptyWhenMissing() {
        when(notes.findById(NoteUseCaseFixture.ID)).thenReturn(Optional.empty());

        assertThat(useCase.execute(NoteUseCaseFixture.ID, NoteUseCaseFixture.VIEWER_ID)).isEmpty();
        verify(notes).findById(NoteUseCaseFixture.ID);
        verify(profiles, never()).findById(any());
        verify(relationships, never()).findByPair(any(), any());
        verify(relationships, never()).blocks(any(), any());
    }

    @Test
    @DisplayName("Subnota responde vazio em /notes")
    void subnoteReturnsEmpty() {
        final var existing = NoteUseCaseFixture.persistedSubnote();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));

        assertThat(useCase.execute(existing.id(), existing.profileId())).isEmpty();
        verify(profiles, never()).findById(any());
        verify(relationships, never()).findByPair(any(), any());
    }

    @Test
    @DisplayName("O autor vê a própria nota com hide e bloqueio")
    void authorSeesOwnHiddenBlockedNote() {
        final var existing = NoteUseCaseFixture.persisted(Note.Type.PRIVATE, true);
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(relationships.blocks(existing.profileId(), existing.profileId())).thenReturn(true);

        final var visible = useCase.execute(existing.id(), existing.profileId()).orElseThrow();

        assertThat(visible.note()).isEqualTo(existing);
        assertThat(visible.master()).isFalse();
    }

    @Test
    @DisplayName("Quem inclui MASTER vê nota alheia oculta")
    void masterSeesForeignHiddenNote() {
        final var existing = NoteUseCaseFixture.persisted(Note.Type.PRIVATE, true);
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(profiles.findById(NoteUseCaseFixture.VIEWER_ID))
                .thenReturn(Optional.of(NoteUseCaseFixture.profile(Profile.Type.MASTER)));
        when(relationships.blocks(existing.profileId(), NoteUseCaseFixture.VIEWER_ID)).thenReturn(true);

        final var visible = useCase.execute(existing.id(), NoteUseCaseFixture.VIEWER_ID).orElseThrow();

        assertThat(visible.note()).isEqualTo(existing);
        assertThat(visible.master()).isTrue();
        verify(relationships, never()).blocks(NoteUseCaseFixture.VIEWER_ID, existing.profileId());
    }

    @Test
    @DisplayName("Perfil ausente não inclui MASTER e ainda vê PUBLIC")
    void missingProfileSeesPublicNote() {
        final var existing = NoteUseCaseFixture.persistedPublic();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(profiles.findById(NoteUseCaseFixture.VIEWER_ID)).thenReturn(Optional.empty());

        final var visible = useCase.execute(existing.id(), NoteUseCaseFixture.VIEWER_ID).orElseThrow();

        assertThat(visible.master()).isFalse();
        assertThat(visible.note()).isEqualTo(existing);
    }

    @Test
    @DisplayName("WRITER vê PUBLIC sem hide e sem bloqueio")
    void writerSeesPublicNote() {
        final var existing = NoteUseCaseFixture.persistedPublic();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(profiles.findById(NoteUseCaseFixture.VIEWER_ID))
                .thenReturn(Optional.of(NoteUseCaseFixture.profile(Profile.Type.WRITER)));

        final var visible = useCase.execute(existing.id(), NoteUseCaseFixture.VIEWER_ID).orElseThrow();

        assertThat(visible.master()).isFalse();
        assertThat(visible.note().type()).isEqualTo(Note.Type.PUBLIC);
    }

    @Test
    @DisplayName("PRIVATE alheia fica oculta para quem não inclui MASTER")
    void privateNoteIsHidden() {
        final var existing = NoteUseCaseFixture.persisted(Note.Type.PRIVATE, false);
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));

        assertThat(useCase.execute(existing.id(), NoteUseCaseFixture.VIEWER_ID)).isEmpty();
    }

    @Test
    @DisplayName("hide verdadeiro oculta PUBLIC alheia")
    void hiddenPublicNoteIsHidden() {
        final var existing = NoteUseCaseFixture.persisted(Note.Type.PUBLIC, true);
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));

        assertThat(useCase.execute(existing.id(), NoteUseCaseFixture.VIEWER_ID)).isEmpty();
    }

    @Test
    @DisplayName("Bloqueio da origem para o viewer oculta PUBLIC")
    void blockFromAuthorHidesPublicNote() {
        final var existing = NoteUseCaseFixture.persistedPublic();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(relationships.blocks(existing.profileId(), NoteUseCaseFixture.VIEWER_ID)).thenReturn(true);

        assertThat(useCase.execute(existing.id(), NoteUseCaseFixture.VIEWER_ID)).isEmpty();
        verify(relationships, never()).blocks(NoteUseCaseFixture.VIEWER_ID, existing.profileId());
    }

    @Test
    @DisplayName("Bloqueio do viewer para o autor oculta PUBLIC")
    void blockFromViewerHidesPublicNote() {
        final var existing = NoteUseCaseFixture.persistedPublic();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(relationships.blocks(existing.profileId(), NoteUseCaseFixture.VIEWER_ID)).thenReturn(false);
        when(relationships.blocks(NoteUseCaseFixture.VIEWER_ID, existing.profileId())).thenReturn(true);

        assertThat(useCase.execute(existing.id(), NoteUseCaseFixture.VIEWER_ID)).isEmpty();
    }

    @Test
    @DisplayName("PROTECTED fica visível com ACCEPTED e hide falso do vínculo")
    void protectedNoteIsVisibleWithAcceptedPair() {
        final var existing = NoteUseCaseFixture.persistedProtected();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(relationships.findByPair(NoteUseCaseFixture.VIEWER_ID, existing.profileId())).thenReturn(Optional.of(
                new Relationship(
                        NoteUseCaseFixture.VIEWER_ID,
                        existing.profileId(),
                        Relationship.Type.ACCEPTED,
                        false)));

        final var visible = useCase.execute(existing.id(), NoteUseCaseFixture.VIEWER_ID).orElseThrow();

        assertThat(visible.note()).isEqualTo(existing);
        assertThat(visible.master()).isFalse();
    }

    @Test
    @DisplayName("PROTECTED fica oculta quando o ACCEPTED tem hide verdadeiro")
    void protectedNoteHidesWhenRelationshipHideIsTrue() {
        final var existing = NoteUseCaseFixture.persistedProtected();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(relationships.findByPair(NoteUseCaseFixture.VIEWER_ID, existing.profileId())).thenReturn(Optional.of(
                new Relationship(
                        NoteUseCaseFixture.VIEWER_ID,
                        existing.profileId(),
                        Relationship.Type.ACCEPTED,
                        true)));

        assertThat(useCase.execute(existing.id(), NoteUseCaseFixture.VIEWER_ID)).isEmpty();
    }

    @Test
    @DisplayName("PROTECTED fica oculta com par PENDING")
    void protectedNoteHidesWhenPairIsPending() {
        final var existing = NoteUseCaseFixture.persistedProtected();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));
        when(relationships.findByPair(NoteUseCaseFixture.VIEWER_ID, existing.profileId())).thenReturn(Optional.of(
                new Relationship(
                        NoteUseCaseFixture.VIEWER_ID,
                        existing.profileId(),
                        Relationship.Type.PENDING,
                        false)));

        assertThat(useCase.execute(existing.id(), NoteUseCaseFixture.VIEWER_ID)).isEmpty();
    }

    @Test
    @DisplayName("ACCEPTED no sentido oposto não reabre PROTECTED")
    void oppositeAcceptedPairDoesNotOpenProtectedNote() {
        final var existing = NoteUseCaseFixture.persistedProtected();
        when(notes.findById(existing.id())).thenReturn(Optional.of(existing));

        assertThat(useCase.execute(existing.id(), NoteUseCaseFixture.VIEWER_ID)).isEmpty();
        verify(relationships).findByPair(NoteUseCaseFixture.VIEWER_ID, existing.profileId());
        verify(relationships, never()).findByPair(existing.profileId(), NoteUseCaseFixture.VIEWER_ID);
    }

    @Test
    @DisplayName("Id nulo: não chama o repositório")
    void rejectsNullId() {
        final var thrown = catchThrowable(() -> useCase.execute(null, NoteUseCaseFixture.VIEWER_ID));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        final var violation = ((ConstraintViolationException) thrown).getConstraintViolations().iterator().next();
        assertThat(violation.getConstraintDescriptor().getAnnotation().annotationType()).isEqualTo(NotNull.class);
        verify(notes, never()).findById(any(UUID.class));
        verify(profiles, never()).findById(any());
    }

}
