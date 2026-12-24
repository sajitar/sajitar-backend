package com.sajitar.backend.adapter.out.persistence.note;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

import com.sajitar.backend.domain.model.note.Note;
import com.sajitar.backend.domain.port.note.NotePageCriteria;
import com.sajitar.backend.domain.port.note.NoteRepository;

import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
class NotePersistenceAdapter implements NoteRepository {

    private final NoteJpaRepository jpa;

    @Override
    public Note save(final Note note) {
        return NotePersistenceMapper.toDomain(jpa.save(NotePersistenceMapper.toEntity(note)));
    }

    @Override
    public Optional<Note> findById(final UUID id) {
        return jpa.findById(id).map(NotePersistenceMapper::toDomain);
    }

    @Override
    public void deleteById(final UUID id) {
        jpa.deleteById(id);
    }

    @Override
    public List<Note> findPage(final NotePageCriteria criteria) {
        return findEntities(criteria).stream().map(NotePersistenceMapper::toDomain).toList();
    }

    private List<NoteJpaEntity> findEntities(final NotePageCriteria criteria) {
        return criteria.hasProfileFilter() ? findEntitiesForProfile(criteria) : findEntitiesGlobal(criteria);
    }

    private List<NoteJpaEntity> findEntitiesForProfile(final NotePageCriteria criteria) {
        if (criteria.hasTypeFilter()) {
            final var type = criteria.type().name();
            if (criteria.reverse()) {
                return criteria.hasCursor()
                        ? jpa.findPageByProfileIdAndTypeDescendingAfter(
                                criteria.profileId(), type, criteria.lastSeenId(),
                                criteria.viewerId(), criteria.master(), criteria.limit())
                        : jpa.findPageByProfileIdAndTypeDescending(
                                criteria.profileId(), type, criteria.viewerId(), criteria.master(), criteria.limit());
            }
            return criteria.hasCursor()
                    ? jpa.findPageByProfileIdAndTypeAfter(
                            criteria.profileId(), type, criteria.lastSeenId(),
                            criteria.viewerId(), criteria.master(), criteria.limit())
                    : jpa.findPageByProfileIdAndType(
                            criteria.profileId(), type, criteria.viewerId(), criteria.master(), criteria.limit());
        }
        if (criteria.reverse()) {
            return criteria.hasCursor()
                    ? jpa.findPageByProfileIdDescendingAfter(
                            criteria.profileId(), criteria.lastSeenId(),
                            criteria.viewerId(), criteria.master(), criteria.limit())
                    : jpa.findPageByProfileIdDescending(
                            criteria.profileId(), criteria.viewerId(), criteria.master(), criteria.limit());
        }
        return criteria.hasCursor()
                ? jpa.findPageByProfileIdAfter(
                        criteria.profileId(), criteria.lastSeenId(),
                        criteria.viewerId(), criteria.master(), criteria.limit())
                : jpa.findPageByProfileId(
                        criteria.profileId(), criteria.viewerId(), criteria.master(), criteria.limit());
    }

    private List<NoteJpaEntity> findEntitiesGlobal(final NotePageCriteria criteria) {
        if (criteria.hasTypeFilter()) {
            final var type = criteria.type().name();
            if (criteria.reverse()) {
                return criteria.hasCursor()
                        ? jpa.findPageByTypeDescendingAfter(
                                type, criteria.lastSeenId(), criteria.viewerId(), criteria.master(), criteria.limit())
                        : jpa.findPageByTypeDescending(
                                type, criteria.viewerId(), criteria.master(), criteria.limit());
            }
            return criteria.hasCursor()
                    ? jpa.findPageByTypeAfter(
                            type, criteria.lastSeenId(), criteria.viewerId(), criteria.master(), criteria.limit())
                    : jpa.findPageByType(type, criteria.viewerId(), criteria.master(), criteria.limit());
        }
        if (criteria.reverse()) {
            return criteria.hasCursor()
                    ? jpa.findPageDescendingAfter(
                            criteria.lastSeenId(), criteria.viewerId(), criteria.master(), criteria.limit())
                    : jpa.findPageDescending(criteria.viewerId(), criteria.master(), criteria.limit());
        }
        return criteria.hasCursor()
                ? jpa.findPageAfter(criteria.lastSeenId(), criteria.viewerId(), criteria.master(), criteria.limit())
                : jpa.findPage(criteria.viewerId(), criteria.master(), criteria.limit());
    }

    @Override
    public long countAfterCursor(final NotePageCriteria criteria) {
        if (!criteria.hasCursor()) {
            return 0L;
        }
        return criteria.hasProfileFilter() ? countAfterCursorForProfile(criteria) : countAfterCursorGlobal(criteria);
    }

    private long countAfterCursorForProfile(final NotePageCriteria criteria) {
        if (criteria.hasTypeFilter()) {
            final var type = criteria.type().name();
            return criteria.reverse()
                    ? jpa.countByProfileIdAndTypeAndIdBefore(
                            criteria.profileId(), type, criteria.lastSeenId(), criteria.viewerId(), criteria.master())
                    : jpa.countByProfileIdAndTypeAndIdAfter(
                            criteria.profileId(), type, criteria.lastSeenId(), criteria.viewerId(), criteria.master());
        }
        return criteria.reverse()
                ? jpa.countByProfileIdAndIdBefore(
                        criteria.profileId(), criteria.lastSeenId(), criteria.viewerId(), criteria.master())
                : jpa.countByProfileIdAndIdAfter(
                        criteria.profileId(), criteria.lastSeenId(), criteria.viewerId(), criteria.master());
    }

    private long countAfterCursorGlobal(final NotePageCriteria criteria) {
        if (criteria.hasTypeFilter()) {
            final var type = criteria.type().name();
            return criteria.reverse()
                    ? jpa.countByTypeAndIdBefore(type, criteria.lastSeenId(), criteria.viewerId(), criteria.master())
                    : jpa.countByTypeAndIdAfter(type, criteria.lastSeenId(), criteria.viewerId(), criteria.master());
        }
        return criteria.reverse()
                ? jpa.countByIdBefore(criteria.lastSeenId(), criteria.viewerId(), criteria.master())
                : jpa.countByIdAfter(criteria.lastSeenId(), criteria.viewerId(), criteria.master());
    }

    @Override
    public List<Note> findSubnotePage(final NotePageCriteria criteria) {
        return findSubnoteEntities(criteria).stream().map(NotePersistenceMapper::toDomain).toList();
    }

    private List<NoteJpaEntity> findSubnoteEntities(final NotePageCriteria criteria) {
        return criteria.hasProfileFilter()
                ? findSubnoteEntitiesForProfile(criteria)
                : findSubnoteEntitiesGlobal(criteria);
    }

    private List<NoteJpaEntity> findSubnoteEntitiesForProfile(final NotePageCriteria criteria) {
        if (criteria.hasTypeFilter()) {
            final var type = criteria.type().name();
            if (criteria.reverse()) {
                return criteria.hasCursor()
                        ? jpa.findSubnotePageByProfileIdAndTypeDescendingAfter(
                                criteria.profileId(), criteria.noteId(), type, criteria.lastSeenId(),
                                criteria.viewerId(), criteria.master(), criteria.limit())
                        : jpa.findSubnotePageByProfileIdAndTypeDescending(
                                criteria.profileId(), criteria.noteId(), type,
                                criteria.viewerId(), criteria.master(), criteria.limit());
            }
            return criteria.hasCursor()
                    ? jpa.findSubnotePageByProfileIdAndTypeAfter(
                            criteria.profileId(), criteria.noteId(), type, criteria.lastSeenId(),
                            criteria.viewerId(), criteria.master(), criteria.limit())
                    : jpa.findSubnotePageByProfileIdAndType(
                            criteria.profileId(), criteria.noteId(), type,
                            criteria.viewerId(), criteria.master(), criteria.limit());
        }
        if (criteria.reverse()) {
            return criteria.hasCursor()
                    ? jpa.findSubnotePageByProfileIdDescendingAfter(
                            criteria.profileId(), criteria.noteId(), criteria.lastSeenId(),
                            criteria.viewerId(), criteria.master(), criteria.limit())
                    : jpa.findSubnotePageByProfileIdDescending(
                            criteria.profileId(), criteria.noteId(),
                            criteria.viewerId(), criteria.master(), criteria.limit());
        }
        return criteria.hasCursor()
                ? jpa.findSubnotePageByProfileIdAfter(
                        criteria.profileId(), criteria.noteId(), criteria.lastSeenId(),
                        criteria.viewerId(), criteria.master(), criteria.limit())
                : jpa.findSubnotePageByProfileId(
                        criteria.profileId(), criteria.noteId(),
                        criteria.viewerId(), criteria.master(), criteria.limit());
    }

    private List<NoteJpaEntity> findSubnoteEntitiesGlobal(final NotePageCriteria criteria) {
        if (criteria.hasTypeFilter()) {
            final var type = criteria.type().name();
            if (criteria.reverse()) {
                return criteria.hasCursor()
                        ? jpa.findSubnotePageByTypeDescendingAfter(
                                criteria.noteId(), type, criteria.lastSeenId(),
                                criteria.viewerId(), criteria.master(), criteria.limit())
                        : jpa.findSubnotePageByTypeDescending(
                                criteria.noteId(), type, criteria.viewerId(), criteria.master(), criteria.limit());
            }
            return criteria.hasCursor()
                    ? jpa.findSubnotePageByTypeAfter(
                            criteria.noteId(), type, criteria.lastSeenId(),
                            criteria.viewerId(), criteria.master(), criteria.limit())
                    : jpa.findSubnotePageByType(
                            criteria.noteId(), type, criteria.viewerId(), criteria.master(), criteria.limit());
        }
        if (criteria.reverse()) {
            return criteria.hasCursor()
                    ? jpa.findSubnotePageDescendingAfter(
                            criteria.noteId(), criteria.lastSeenId(),
                            criteria.viewerId(), criteria.master(), criteria.limit())
                    : jpa.findSubnotePageDescending(
                            criteria.noteId(), criteria.viewerId(), criteria.master(), criteria.limit());
        }
        return criteria.hasCursor()
                ? jpa.findSubnotePageAfter(
                        criteria.noteId(), criteria.lastSeenId(),
                        criteria.viewerId(), criteria.master(), criteria.limit())
                : jpa.findSubnotePage(criteria.noteId(), criteria.viewerId(), criteria.master(), criteria.limit());
    }

    @Override
    public long countSubnotesAfterCursor(final NotePageCriteria criteria) {
        if (!criteria.hasCursor()) {
            return 0L;
        }
        return criteria.hasProfileFilter()
                ? countSubnotesAfterCursorForProfile(criteria)
                : countSubnotesAfterCursorGlobal(criteria);
    }

    private long countSubnotesAfterCursorForProfile(final NotePageCriteria criteria) {
        if (criteria.hasTypeFilter()) {
            final var type = criteria.type().name();
            return criteria.reverse()
                    ? jpa.countSubnotesByProfileIdAndTypeAndIdBefore(
                            criteria.profileId(), criteria.noteId(), type, criteria.lastSeenId(),
                            criteria.viewerId(), criteria.master())
                    : jpa.countSubnotesByProfileIdAndTypeAndIdAfter(
                            criteria.profileId(), criteria.noteId(), type, criteria.lastSeenId(),
                            criteria.viewerId(), criteria.master());
        }
        return criteria.reverse()
                ? jpa.countSubnotesByProfileIdAndIdBefore(
                        criteria.profileId(), criteria.noteId(), criteria.lastSeenId(),
                        criteria.viewerId(), criteria.master())
                : jpa.countSubnotesByProfileIdAndIdAfter(
                        criteria.profileId(), criteria.noteId(), criteria.lastSeenId(),
                        criteria.viewerId(), criteria.master());
    }

    private long countSubnotesAfterCursorGlobal(final NotePageCriteria criteria) {
        if (criteria.hasTypeFilter()) {
            final var type = criteria.type().name();
            return criteria.reverse()
                    ? jpa.countSubnotesByTypeAndIdBefore(
                            criteria.noteId(), type, criteria.lastSeenId(), criteria.viewerId(), criteria.master())
                    : jpa.countSubnotesByTypeAndIdAfter(
                            criteria.noteId(), type, criteria.lastSeenId(), criteria.viewerId(), criteria.master());
        }
        return criteria.reverse()
                ? jpa.countSubnotesByIdBefore(
                        criteria.noteId(), criteria.lastSeenId(), criteria.viewerId(), criteria.master())
                : jpa.countSubnotesByIdAfter(
                        criteria.noteId(), criteria.lastSeenId(), criteria.viewerId(), criteria.master());
    }

}
