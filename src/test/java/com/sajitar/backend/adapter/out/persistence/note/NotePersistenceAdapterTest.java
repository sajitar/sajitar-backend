package com.sajitar.backend.adapter.out.persistence.note;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.sajitar.backend.domain.model.note.Note;
import com.sajitar.backend.domain.port.note.NotePageCriteria;

@ExtendWith(MockitoExtension.class)
@DisplayName("NotePersistenceAdapter")
class NotePersistenceAdapterTest {

    private static final UUID VIEWER_ID = UUID.fromString("0198d979-b161-7000-58c8-f0adba7416cd");

    @Mock
    private NoteJpaRepository jpa;

    private NotePersistenceAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new NotePersistenceAdapter(jpa);
    }

    @Test
    @DisplayName("save, find e delete delegam ao JPA")
    void delegatesCrud() {
        final var domain = new Note(
                UUID.fromString("019c3000-a111-7000-8000-111111111111"),
                UUID.fromString("01989bad-6161-7000-0ae9-f440b10578ec"),
                null,
                Note.Type.PUBLIC,
                "Alice public one",
                false,
                false);
        final var entity = NotePersistenceMapper.toEntity(domain);
        when(jpa.save(any(NoteJpaEntity.class))).thenReturn(entity);
        when(jpa.findById(domain.id())).thenReturn(Optional.of(entity));

        assertThat(adapter.save(domain).id()).isEqualTo(domain.id());
        assertThat(adapter.save(domain).hide()).isFalse();
        assertThat(adapter.findById(domain.id())).contains(domain);
        adapter.deleteById(domain.id());
        verify(jpa).deleteById(domain.id());
    }

    @Test
    @DisplayName("findPage sem type repassa viewer e master")
    void findPageWithoutTypeFilter() {
        final var profileId = UUID.fromString("01989bad-6161-7000-0ae9-f440b10578ec");
        final var lastSeenId = UUID.fromString("019c3000-a111-7000-8000-111111111111");
        when(jpa.findPageByProfileId(profileId, VIEWER_ID, false, 10)).thenReturn(List.of());
        when(jpa.findPageByProfileIdAfter(profileId, lastSeenId, VIEWER_ID, false, 2)).thenReturn(List.of());
        when(jpa.findPageByProfileIdDescending(profileId, VIEWER_ID, true, 10)).thenReturn(List.of());
        when(jpa.findPageByProfileIdDescendingAfter(profileId, lastSeenId, VIEWER_ID, true, 2)).thenReturn(List.of());

        assertThat(adapter.findPage(criteria(profileId, null, null, 10, false, false))).isEmpty();
        assertThat(adapter.findPage(criteria(profileId, null, lastSeenId, 2, false, false))).isEmpty();
        assertThat(adapter.findPage(criteria(profileId, null, null, 10, true, true))).isEmpty();
        assertThat(adapter.findPage(criteria(profileId, null, lastSeenId, 2, true, true))).isEmpty();
        verify(jpa).findPageByProfileId(profileId, VIEWER_ID, false, 10);
        verify(jpa).findPageByProfileIdAfter(profileId, lastSeenId, VIEWER_ID, false, 2);
        verify(jpa).findPageByProfileIdDescending(profileId, VIEWER_ID, true, 10);
        verify(jpa).findPageByProfileIdDescendingAfter(profileId, lastSeenId, VIEWER_ID, true, 2);
    }

    @Test
    @DisplayName("findPage com type repassa viewer e master")
    void findPageWithTypeFilter() {
        final var profileId = UUID.fromString("01989bad-6161-7000-0ae9-f440b10578ec");
        final var lastSeenId = UUID.fromString("019c3000-a111-7000-8000-111111111111");
        when(jpa.findPageByProfileIdAndType(profileId, Note.Type.PUBLIC.name(), VIEWER_ID, false, 10))
                .thenReturn(List.of());
        when(jpa.findPageByProfileIdAndTypeAfter(
                profileId, Note.Type.PUBLIC.name(), lastSeenId, VIEWER_ID, false, 2)).thenReturn(List.of());
        when(jpa.findPageByProfileIdAndTypeDescending(profileId, Note.Type.PRIVATE.name(), VIEWER_ID, true, 10))
                .thenReturn(List.of());
        when(jpa.findPageByProfileIdAndTypeDescendingAfter(
                profileId, Note.Type.PROTECTED.name(), lastSeenId, VIEWER_ID, true, 2)).thenReturn(List.of());

        assertThat(adapter.findPage(criteria(profileId, Note.Type.PUBLIC, null, 10, false, false))).isEmpty();
        assertThat(adapter.findPage(criteria(profileId, Note.Type.PUBLIC, lastSeenId, 2, false, false))).isEmpty();
        assertThat(adapter.findPage(criteria(profileId, Note.Type.PRIVATE, null, 10, true, true))).isEmpty();
        assertThat(adapter.findPage(criteria(profileId, Note.Type.PROTECTED, lastSeenId, 2, true, true))).isEmpty();
        verify(jpa).findPageByProfileIdAndType(profileId, Note.Type.PUBLIC.name(), VIEWER_ID, false, 10);
        verify(jpa).findPageByProfileIdAndTypeAfter(profileId, Note.Type.PUBLIC.name(), lastSeenId, VIEWER_ID, false, 2);
        verify(jpa).findPageByProfileIdAndTypeDescending(profileId, Note.Type.PRIVATE.name(), VIEWER_ID, true, 10);
        verify(jpa).findPageByProfileIdAndTypeDescendingAfter(
                profileId, Note.Type.PROTECTED.name(), lastSeenId, VIEWER_ID, true, 2);
    }

    @Test
    @DisplayName("countAfterCursor repassa viewer e master")
    void countAfterCursorDirections() {
        final var profileId = UUID.fromString("01989bad-6161-7000-0ae9-f440b10578ec");
        final var lastSeenId = UUID.fromString("019c3000-a111-7000-8000-111111111111");
        when(jpa.countByProfileIdAndIdAfter(profileId, lastSeenId, VIEWER_ID, false)).thenReturn(2L);
        when(jpa.countByProfileIdAndIdBefore(profileId, lastSeenId, VIEWER_ID, true)).thenReturn(1L);
        when(jpa.countByProfileIdAndTypeAndIdAfter(profileId, Note.Type.PUBLIC.name(), lastSeenId, VIEWER_ID, false))
                .thenReturn(3L);
        when(jpa.countByProfileIdAndTypeAndIdBefore(
                profileId, Note.Type.PROTECTED.name(), lastSeenId, VIEWER_ID, true)).thenReturn(4L);

        assertThat(adapter.countAfterCursor(criteria(profileId, null, null, 10, false, false))).isZero();
        assertThat(adapter.countAfterCursor(criteria(profileId, null, lastSeenId, 10, false, false))).isEqualTo(2L);
        assertThat(adapter.countAfterCursor(criteria(profileId, null, lastSeenId, 10, true, true))).isEqualTo(1L);
        assertThat(adapter.countAfterCursor(criteria(profileId, Note.Type.PUBLIC, lastSeenId, 10, false, false)))
                .isEqualTo(3L);
        assertThat(adapter.countAfterCursor(criteria(profileId, Note.Type.PROTECTED, lastSeenId, 10, true, true)))
                .isEqualTo(4L);
        verify(jpa).countByProfileIdAndIdAfter(profileId, lastSeenId, VIEWER_ID, false);
        verify(jpa).countByProfileIdAndIdBefore(profileId, lastSeenId, VIEWER_ID, true);
        verify(jpa).countByProfileIdAndTypeAndIdAfter(profileId, Note.Type.PUBLIC.name(), lastSeenId, VIEWER_ID, false);
        verify(jpa).countByProfileIdAndTypeAndIdBefore(
                profileId, Note.Type.PROTECTED.name(), lastSeenId, VIEWER_ID, true);
    }

    @Test
    @DisplayName("findPage sem profileId nem type repassa viewer e master")
    void findPageWithoutProfileFilterOrTypeFilter() {
        final var lastSeenId = UUID.fromString("019c3000-a111-7000-8000-111111111111");
        when(jpa.findPage(VIEWER_ID, false, 10)).thenReturn(List.of());
        when(jpa.findPageAfter(lastSeenId, VIEWER_ID, false, 2)).thenReturn(List.of());
        when(jpa.findPageDescending(VIEWER_ID, true, 10)).thenReturn(List.of());
        when(jpa.findPageDescendingAfter(lastSeenId, VIEWER_ID, true, 2)).thenReturn(List.of());

        assertThat(adapter.findPage(criteria(null, null, null, 10, false, false))).isEmpty();
        assertThat(adapter.findPage(criteria(null, null, lastSeenId, 2, false, false))).isEmpty();
        assertThat(adapter.findPage(criteria(null, null, null, 10, true, true))).isEmpty();
        assertThat(adapter.findPage(criteria(null, null, lastSeenId, 2, true, true))).isEmpty();
        verify(jpa).findPage(VIEWER_ID, false, 10);
        verify(jpa).findPageAfter(lastSeenId, VIEWER_ID, false, 2);
        verify(jpa).findPageDescending(VIEWER_ID, true, 10);
        verify(jpa).findPageDescendingAfter(lastSeenId, VIEWER_ID, true, 2);
    }

    @Test
    @DisplayName("findPage sem profileId com type repassa viewer e master")
    void findPageWithoutProfileFilterWithTypeFilter() {
        final var lastSeenId = UUID.fromString("019c3000-a111-7000-8000-111111111111");
        when(jpa.findPageByType(Note.Type.PUBLIC.name(), VIEWER_ID, false, 10)).thenReturn(List.of());
        when(jpa.findPageByTypeAfter(Note.Type.PUBLIC.name(), lastSeenId, VIEWER_ID, false, 2)).thenReturn(List.of());
        when(jpa.findPageByTypeDescending(Note.Type.PRIVATE.name(), VIEWER_ID, true, 10)).thenReturn(List.of());
        when(jpa.findPageByTypeDescendingAfter(Note.Type.PROTECTED.name(), lastSeenId, VIEWER_ID, true, 2))
                .thenReturn(List.of());

        assertThat(adapter.findPage(criteria(null, Note.Type.PUBLIC, null, 10, false, false))).isEmpty();
        assertThat(adapter.findPage(criteria(null, Note.Type.PUBLIC, lastSeenId, 2, false, false))).isEmpty();
        assertThat(adapter.findPage(criteria(null, Note.Type.PRIVATE, null, 10, true, true))).isEmpty();
        assertThat(adapter.findPage(criteria(null, Note.Type.PROTECTED, lastSeenId, 2, true, true))).isEmpty();
        verify(jpa).findPageByType(Note.Type.PUBLIC.name(), VIEWER_ID, false, 10);
        verify(jpa).findPageByTypeAfter(Note.Type.PUBLIC.name(), lastSeenId, VIEWER_ID, false, 2);
        verify(jpa).findPageByTypeDescending(Note.Type.PRIVATE.name(), VIEWER_ID, true, 10);
        verify(jpa).findPageByTypeDescendingAfter(Note.Type.PROTECTED.name(), lastSeenId, VIEWER_ID, true, 2);
    }

    @Test
    @DisplayName("countAfterCursor sem profileId repassa viewer e master")
    void countAfterCursorWithoutProfileFilter() {
        final var lastSeenId = UUID.fromString("019c3000-a111-7000-8000-111111111111");
        when(jpa.countByIdAfter(lastSeenId, VIEWER_ID, false)).thenReturn(2L);
        when(jpa.countByIdBefore(lastSeenId, VIEWER_ID, true)).thenReturn(1L);
        when(jpa.countByTypeAndIdAfter(Note.Type.PUBLIC.name(), lastSeenId, VIEWER_ID, false)).thenReturn(3L);
        when(jpa.countByTypeAndIdBefore(Note.Type.PROTECTED.name(), lastSeenId, VIEWER_ID, true)).thenReturn(4L);

        assertThat(adapter.countAfterCursor(criteria(null, null, null, 10, false, false))).isZero();
        assertThat(adapter.countAfterCursor(criteria(null, null, lastSeenId, 10, false, false))).isEqualTo(2L);
        assertThat(adapter.countAfterCursor(criteria(null, null, lastSeenId, 10, true, true))).isEqualTo(1L);
        assertThat(adapter.countAfterCursor(criteria(null, Note.Type.PUBLIC, lastSeenId, 10, false, false)))
                .isEqualTo(3L);
        assertThat(adapter.countAfterCursor(criteria(null, Note.Type.PROTECTED, lastSeenId, 10, true, true)))
                .isEqualTo(4L);
        verify(jpa).countByIdAfter(lastSeenId, VIEWER_ID, false);
        verify(jpa).countByIdBefore(lastSeenId, VIEWER_ID, true);
        verify(jpa).countByTypeAndIdAfter(Note.Type.PUBLIC.name(), lastSeenId, VIEWER_ID, false);
        verify(jpa).countByTypeAndIdBefore(Note.Type.PROTECTED.name(), lastSeenId, VIEWER_ID, true);
    }

    @Test
    @DisplayName("findSubnotePage sem type repassa noteId, viewer e master")
    void findSubnotePageWithoutTypeFilter() {
        final var profileId = UUID.fromString("01989bad-6161-7000-0ae9-f440b10578ec");
        final var noteId = UUID.fromString("019c3000-a111-7000-8000-111111111111");
        final var lastSeenId = UUID.fromString("019c3000-a211-7000-8000-aaaaaaaaaaaa");
        when(jpa.findSubnotePageByProfileId(profileId, noteId, VIEWER_ID, false, 10)).thenReturn(List.of());
        when(jpa.findSubnotePageByProfileIdAfter(profileId, noteId, lastSeenId, VIEWER_ID, false, 2))
                .thenReturn(List.of());
        when(jpa.findSubnotePageByProfileIdDescending(profileId, noteId, VIEWER_ID, true, 10)).thenReturn(List.of());
        when(jpa.findSubnotePageByProfileIdDescendingAfter(profileId, noteId, lastSeenId, VIEWER_ID, true, 2))
                .thenReturn(List.of());

        assertThat(adapter.findSubnotePage(subnoteCriteria(profileId, noteId, null, null, 10, false, false))).isEmpty();
        assertThat(adapter.findSubnotePage(subnoteCriteria(profileId, noteId, null, lastSeenId, 2, false, false)))
                .isEmpty();
        assertThat(adapter.findSubnotePage(subnoteCriteria(profileId, noteId, null, null, 10, true, true))).isEmpty();
        assertThat(adapter.findSubnotePage(subnoteCriteria(profileId, noteId, null, lastSeenId, 2, true, true)))
                .isEmpty();
        verify(jpa).findSubnotePageByProfileId(profileId, noteId, VIEWER_ID, false, 10);
        verify(jpa).findSubnotePageByProfileIdAfter(profileId, noteId, lastSeenId, VIEWER_ID, false, 2);
        verify(jpa).findSubnotePageByProfileIdDescending(profileId, noteId, VIEWER_ID, true, 10);
        verify(jpa).findSubnotePageByProfileIdDescendingAfter(profileId, noteId, lastSeenId, VIEWER_ID, true, 2);
    }

    @Test
    @DisplayName("findSubnotePage com type repassa noteId, viewer e master")
    void findSubnotePageWithTypeFilter() {
        final var profileId = UUID.fromString("01989bad-6161-7000-0ae9-f440b10578ec");
        final var noteId = UUID.fromString("019c3000-a111-7000-8000-111111111111");
        final var lastSeenId = UUID.fromString("019c3000-a211-7000-8000-aaaaaaaaaaaa");
        when(jpa.findSubnotePageByProfileIdAndType(profileId, noteId, Note.Type.PUBLIC.name(), VIEWER_ID, false, 10))
                .thenReturn(List.of());
        when(jpa.findSubnotePageByProfileIdAndTypeAfter(
                profileId, noteId, Note.Type.PUBLIC.name(), lastSeenId, VIEWER_ID, false, 2)).thenReturn(List.of());
        when(jpa.findSubnotePageByProfileIdAndTypeDescending(
                profileId, noteId, Note.Type.PRIVATE.name(), VIEWER_ID, true, 10)).thenReturn(List.of());
        when(jpa.findSubnotePageByProfileIdAndTypeDescendingAfter(
                profileId, noteId, Note.Type.PROTECTED.name(), lastSeenId, VIEWER_ID, true, 2)).thenReturn(List.of());

        assertThat(adapter.findSubnotePage(
                subnoteCriteria(profileId, noteId, Note.Type.PUBLIC, null, 10, false, false))).isEmpty();
        assertThat(adapter.findSubnotePage(
                subnoteCriteria(profileId, noteId, Note.Type.PUBLIC, lastSeenId, 2, false, false))).isEmpty();
        assertThat(adapter.findSubnotePage(
                subnoteCriteria(profileId, noteId, Note.Type.PRIVATE, null, 10, true, true))).isEmpty();
        assertThat(adapter.findSubnotePage(
                subnoteCriteria(profileId, noteId, Note.Type.PROTECTED, lastSeenId, 2, true, true))).isEmpty();
        verify(jpa).findSubnotePageByProfileIdAndType(profileId, noteId, Note.Type.PUBLIC.name(), VIEWER_ID, false, 10);
        verify(jpa).findSubnotePageByProfileIdAndTypeAfter(
                profileId, noteId, Note.Type.PUBLIC.name(), lastSeenId, VIEWER_ID, false, 2);
        verify(jpa).findSubnotePageByProfileIdAndTypeDescending(
                profileId, noteId, Note.Type.PRIVATE.name(), VIEWER_ID, true, 10);
        verify(jpa).findSubnotePageByProfileIdAndTypeDescendingAfter(
                profileId, noteId, Note.Type.PROTECTED.name(), lastSeenId, VIEWER_ID, true, 2);
    }

    @Test
    @DisplayName("findSubnotePage sem profileId nem type repassa noteId")
    void findSubnotePageWithoutProfileFilterOrTypeFilter() {
        final var lastSeenId = UUID.fromString("019c3000-a211-7000-8000-aaaaaaaaaaaa");
        when(jpa.findSubnotePage(null, VIEWER_ID, false, 10)).thenReturn(List.of());
        when(jpa.findSubnotePageAfter(null, lastSeenId, VIEWER_ID, false, 2)).thenReturn(List.of());
        when(jpa.findSubnotePageDescending(null, VIEWER_ID, true, 10)).thenReturn(List.of());
        when(jpa.findSubnotePageDescendingAfter(null, lastSeenId, VIEWER_ID, true, 2)).thenReturn(List.of());

        assertThat(adapter.findSubnotePage(subnoteCriteria(null, null, null, null, 10, false, false))).isEmpty();
        assertThat(adapter.findSubnotePage(subnoteCriteria(null, null, null, lastSeenId, 2, false, false))).isEmpty();
        assertThat(adapter.findSubnotePage(subnoteCriteria(null, null, null, null, 10, true, true))).isEmpty();
        assertThat(adapter.findSubnotePage(subnoteCriteria(null, null, null, lastSeenId, 2, true, true))).isEmpty();
        verify(jpa).findSubnotePage(null, VIEWER_ID, false, 10);
        verify(jpa).findSubnotePageAfter(null, lastSeenId, VIEWER_ID, false, 2);
        verify(jpa).findSubnotePageDescending(null, VIEWER_ID, true, 10);
        verify(jpa).findSubnotePageDescendingAfter(null, lastSeenId, VIEWER_ID, true, 2);
    }

    @Test
    @DisplayName("findSubnotePage sem profileId com type repassa noteId")
    void findSubnotePageWithoutProfileFilterWithTypeFilter() {
        final var lastSeenId = UUID.fromString("019c3000-a211-7000-8000-aaaaaaaaaaaa");
        when(jpa.findSubnotePageByType(null, Note.Type.PUBLIC.name(), VIEWER_ID, false, 10)).thenReturn(List.of());
        when(jpa.findSubnotePageByTypeAfter(null, Note.Type.PUBLIC.name(), lastSeenId, VIEWER_ID, false, 2))
                .thenReturn(List.of());
        when(jpa.findSubnotePageByTypeDescending(null, Note.Type.PRIVATE.name(), VIEWER_ID, true, 10))
                .thenReturn(List.of());
        when(jpa.findSubnotePageByTypeDescendingAfter(null, Note.Type.PROTECTED.name(), lastSeenId, VIEWER_ID, true, 2))
                .thenReturn(List.of());

        assertThat(adapter.findSubnotePage(subnoteCriteria(null, null, Note.Type.PUBLIC, null, 10, false, false)))
                .isEmpty();
        assertThat(adapter.findSubnotePage(subnoteCriteria(null, null, Note.Type.PUBLIC, lastSeenId, 2, false, false)))
                .isEmpty();
        assertThat(adapter.findSubnotePage(subnoteCriteria(null, null, Note.Type.PRIVATE, null, 10, true, true)))
                .isEmpty();
        assertThat(adapter.findSubnotePage(
                subnoteCriteria(null, null, Note.Type.PROTECTED, lastSeenId, 2, true, true))).isEmpty();
        verify(jpa).findSubnotePageByType(null, Note.Type.PUBLIC.name(), VIEWER_ID, false, 10);
        verify(jpa).findSubnotePageByTypeAfter(null, Note.Type.PUBLIC.name(), lastSeenId, VIEWER_ID, false, 2);
        verify(jpa).findSubnotePageByTypeDescending(null, Note.Type.PRIVATE.name(), VIEWER_ID, true, 10);
        verify(jpa).findSubnotePageByTypeDescendingAfter(
                null, Note.Type.PROTECTED.name(), lastSeenId, VIEWER_ID, true, 2);
    }

    @Test
    @DisplayName("countSubnotesAfterCursor repassa noteId, viewer e master")
    void countSubnotesAfterCursorDirections() {
        final var profileId = UUID.fromString("01989bad-6161-7000-0ae9-f440b10578ec");
        final var noteId = UUID.fromString("019c3000-a111-7000-8000-111111111111");
        final var lastSeenId = UUID.fromString("019c3000-a211-7000-8000-aaaaaaaaaaaa");
        when(jpa.countSubnotesByProfileIdAndIdAfter(profileId, noteId, lastSeenId, VIEWER_ID, false)).thenReturn(2L);
        when(jpa.countSubnotesByProfileIdAndIdBefore(profileId, noteId, lastSeenId, VIEWER_ID, true)).thenReturn(1L);
        when(jpa.countSubnotesByProfileIdAndTypeAndIdAfter(
                profileId, noteId, Note.Type.PUBLIC.name(), lastSeenId, VIEWER_ID, false)).thenReturn(3L);
        when(jpa.countSubnotesByProfileIdAndTypeAndIdBefore(
                profileId, noteId, Note.Type.PROTECTED.name(), lastSeenId, VIEWER_ID, true)).thenReturn(4L);
        when(jpa.countSubnotesByIdAfter(null, lastSeenId, VIEWER_ID, false)).thenReturn(5L);
        when(jpa.countSubnotesByIdBefore(null, lastSeenId, VIEWER_ID, true)).thenReturn(6L);
        when(jpa.countSubnotesByTypeAndIdAfter(null, Note.Type.PUBLIC.name(), lastSeenId, VIEWER_ID, false))
                .thenReturn(7L);
        when(jpa.countSubnotesByTypeAndIdBefore(null, Note.Type.PROTECTED.name(), lastSeenId, VIEWER_ID, true))
                .thenReturn(8L);

        assertThat(adapter.countSubnotesAfterCursor(subnoteCriteria(profileId, noteId, null, null, 10, false, false)))
                .isZero();
        assertThat(adapter.countSubnotesAfterCursor(
                subnoteCriteria(profileId, noteId, null, lastSeenId, 10, false, false))).isEqualTo(2L);
        assertThat(adapter.countSubnotesAfterCursor(
                subnoteCriteria(profileId, noteId, null, lastSeenId, 10, true, true))).isEqualTo(1L);
        assertThat(adapter.countSubnotesAfterCursor(
                subnoteCriteria(profileId, noteId, Note.Type.PUBLIC, lastSeenId, 10, false, false))).isEqualTo(3L);
        assertThat(adapter.countSubnotesAfterCursor(
                subnoteCriteria(profileId, noteId, Note.Type.PROTECTED, lastSeenId, 10, true, true))).isEqualTo(4L);
        assertThat(adapter.countSubnotesAfterCursor(subnoteCriteria(null, null, null, lastSeenId, 10, false, false)))
                .isEqualTo(5L);
        assertThat(adapter.countSubnotesAfterCursor(subnoteCriteria(null, null, null, lastSeenId, 10, true, true)))
                .isEqualTo(6L);
        assertThat(adapter.countSubnotesAfterCursor(
                subnoteCriteria(null, null, Note.Type.PUBLIC, lastSeenId, 10, false, false))).isEqualTo(7L);
        assertThat(adapter.countSubnotesAfterCursor(
                subnoteCriteria(null, null, Note.Type.PROTECTED, lastSeenId, 10, true, true))).isEqualTo(8L);
    }

    private static NotePageCriteria criteria(
            final UUID profileId,
            final Note.Type type,
            final UUID lastSeenId,
            final int limit,
            final boolean reverse,
            final boolean master) {
        return new NotePageCriteria(profileId, null, type, lastSeenId, limit, reverse, VIEWER_ID, master, false);
    }

    private static NotePageCriteria subnoteCriteria(
            final UUID profileId,
            final UUID noteId,
            final Note.Type type,
            final UUID lastSeenId,
            final int limit,
            final boolean reverse,
            final boolean master) {
        return new NotePageCriteria(profileId, noteId, type, lastSeenId, limit, reverse, VIEWER_ID, master, true);
    }

}
