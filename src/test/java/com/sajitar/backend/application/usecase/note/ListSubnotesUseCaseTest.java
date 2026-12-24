package com.sajitar.backend.application.usecase.note;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.sajitar.backend.application.query.note.ListSubnotesQuery;
import com.sajitar.backend.domain.model.note.Note;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.port.note.NotePageCriteria;
import com.sajitar.backend.domain.port.note.NoteRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.validation.Limit;

import jakarta.validation.ConstraintViolationException;

@ExtendWith(MockitoExtension.class)
@DisplayName("ListSubnotesUseCase")
class ListSubnotesUseCaseTest {

    @Mock
    private NoteRepository notes;

    @Mock
    private ProfileRepository profiles;

    private ListSubnotesUseCase useCase;

    @BeforeAll
    static void configureValidation() {
        Limit.LimitValidator.configure(100);
    }

    @BeforeEach
    void setUp() {
        useCase = new ListSubnotesUseCase(notes, profiles, NoteUseCaseFixture.VALIDATOR);
    }

    @Test
    @DisplayName("Primeira página: conta apenas following")
    void firstPageCountsOnlyFollowing() {
        final var first = NoteUseCaseFixture.persistedSubnote();
        when(notes.findSubnotePage(any(NotePageCriteria.class))).thenReturn(List.of(first));
        when(notes.countSubnotesAfterCursor(any(NotePageCriteria.class))).thenReturn(2L);

        final var listed = useCase.execute(
                new ListSubnotesQuery(
                        NoteUseCaseFixture.PARENT_ID, NoteUseCaseFixture.PROFILE_ID, null, null, 10, false),
                NoteUseCaseFixture.PROFILE_ID);

        assertThat(listed.page().content()).containsExactly(first);
        assertThat(listed.page().precedingElements()).isZero();
        assertThat(listed.page().followingElements()).isEqualTo(2L);
        verify(notes).findSubnotePage(criteria(NoteUseCaseFixture.PARENT_ID, NoteUseCaseFixture.PROFILE_ID, null, null, 10, false));
        verify(notes).countSubnotesAfterCursor(
                criteria(NoteUseCaseFixture.PARENT_ID, NoteUseCaseFixture.PROFILE_ID, null, first.id(), 10, false));
    }

    @Test
    @DisplayName("Continuação de cursor: calcula preceding e following")
    void continuationCountsPrecedingAndFollowing() {
        final var first = NoteUseCaseFixture.persistedSubnote();
        when(notes.findSubnotePage(any(NotePageCriteria.class))).thenReturn(List.of(first));
        when(notes.countSubnotesAfterCursor(any(NotePageCriteria.class))).thenReturn(1L, 3L);

        final var listed = useCase.execute(
                new ListSubnotesQuery(null, null, Note.Type.PUBLIC, NoteUseCaseFixture.SUBNOTE_ID, 2, false),
                NoteUseCaseFixture.PROFILE_ID);

        assertThat(listed.page().followingElements()).isEqualTo(1L);
        assertThat(listed.page().precedingElements()).isEqualTo(3L);
        verify(notes, times(2)).countSubnotesAfterCursor(any(NotePageCriteria.class));
        assertThat(new ListSubnotesQuery(null, null, null, NoteUseCaseFixture.SUBNOTE_ID, 2, false).hasCursor())
                .isTrue();
        assertThat(new ListSubnotesQuery(null, null, null, null, 2, false).hasCursor()).isFalse();
    }

    @Test
    @DisplayName("Continuação reverse: preceding na direção oposta")
    void continuationReverseCountsPrecedingOpposite() {
        final var first = NoteUseCaseFixture.persistedSubnote();
        when(notes.findSubnotePage(any(NotePageCriteria.class))).thenReturn(List.of(first));
        when(notes.countSubnotesAfterCursor(any(NotePageCriteria.class))).thenReturn(0L, 1L);

        final var listed = useCase.execute(
                new ListSubnotesQuery(null, null, null, NoteUseCaseFixture.SUBNOTE_ID, 2, true),
                NoteUseCaseFixture.PROFILE_ID);

        assertThat(listed.page().followingElements()).isZero();
        assertThat(listed.page().precedingElements()).isEqualTo(1L);
        assertThat(listed.page().reverse()).isTrue();
    }

    @Test
    @DisplayName("Página vazia não conta cursores")
    void emptyPageDoesNotCount() {
        when(notes.findSubnotePage(any(NotePageCriteria.class))).thenReturn(List.of());

        final var listed = useCase.execute(
                new ListSubnotesQuery(null, null, null, NoteUseCaseFixture.SUBNOTE_ID, 2, true),
                NoteUseCaseFixture.PROFILE_ID);

        assertThat(listed.page().isEmpty()).isTrue();
        verify(notes, never()).countSubnotesAfterCursor(any());
    }

    @Test
    @DisplayName("Quem inclui MASTER repassa a flag ao critério")
    void masterFlagReachesCriteria() {
        final var first = NoteUseCaseFixture.persistedSubnote();
        when(profiles.findById(NoteUseCaseFixture.VIEWER_ID))
                .thenReturn(Optional.of(NoteUseCaseFixture.profile(Profile.Type.MASTER)));
        when(notes.findSubnotePage(any(NotePageCriteria.class))).thenReturn(List.of(first));
        when(notes.countSubnotesAfterCursor(any(NotePageCriteria.class))).thenReturn(0L);

        final var listed = useCase.execute(
                new ListSubnotesQuery(null, null, null, null, 10, false), NoteUseCaseFixture.VIEWER_ID);

        assertThat(listed.master()).isTrue();
        verify(notes).findSubnotePage(new NotePageCriteria(
                null, null, null, null, 10, false, NoteUseCaseFixture.VIEWER_ID, true, true));
    }

    @Test
    @DisplayName("limit inválido: não consulta o repositório")
    void rejectsInvalidLimit() {
        final var thrown = catchThrowable(() -> useCase.execute(
                new ListSubnotesQuery(null, null, null, null, 0, false),
                NoteUseCaseFixture.PROFILE_ID));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        verify(notes, never()).findSubnotePage(any());
    }

    private static NotePageCriteria criteria(
            final UUID noteId,
            final UUID profileId,
            final Note.Type type,
            final UUID lastSeenId,
            final int limit,
            final boolean reverse) {
        return new NotePageCriteria(
                profileId, noteId, type, lastSeenId, limit, reverse, NoteUseCaseFixture.PROFILE_ID, false, true);
    }

}
