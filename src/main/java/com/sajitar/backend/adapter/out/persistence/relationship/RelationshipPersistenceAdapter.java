package com.sajitar.backend.adapter.out.persistence.relationship;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

import com.sajitar.backend.domain.model.relationship.Relationship;
import com.sajitar.backend.domain.port.relationship.RelationshipPageCriteria;
import com.sajitar.backend.domain.port.relationship.RelationshipRepository;

import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
class RelationshipPersistenceAdapter implements RelationshipRepository {

    private final RelationshipJpaRepository jpa;

    @Override
    public Relationship save(final Relationship relationship) {
        return RelationshipPersistenceMapper.toDomain(jpa.save(RelationshipPersistenceMapper.toEntity(relationship)));
    }

    @Override
    public Optional<Relationship> findByPair(final UUID originId, final UUID targetId) {
        return jpa.findById(new RelationshipId(originId, targetId)).map(RelationshipPersistenceMapper::toDomain);
    }

    @Override
    public void deleteByPair(final UUID originId, final UUID targetId) {
        jpa.deleteById(new RelationshipId(originId, targetId));
    }

    @Override
    public boolean blocks(final UUID originId, final UUID targetId) {
        return jpa.countBlocked(originId, targetId) > 0L;
    }

    @Override
    public List<Relationship> findPage(final RelationshipPageCriteria criteria) {
        return findEntities(criteria).stream().map(RelationshipPersistenceMapper::toDomain).toList();
    }

    @Override
    public long countAfterCursor(final RelationshipPageCriteria criteria) {
        if (!criteria.hasCursor()) {
            return 0L;
        }
        return criteria.byOrigin() ? countOrigin(criteria) : countTarget(criteria);
    }

    private long countOrigin(final RelationshipPageCriteria criteria) {
        if (criteria.hasTypeFilter()) {
            final var type = criteria.type().name();
            return criteria.reverse()
                    ? jpa.countOriginBeforeByType(
                            criteria.originId(), criteria.cursor(), criteria.viewerId(), criteria.master(), type)
                    : jpa.countOriginAfterByType(
                            criteria.originId(), criteria.cursor(), criteria.viewerId(), criteria.master(), type);
        }
        return criteria.reverse()
                ? jpa.countOriginBefore(criteria.originId(), criteria.cursor(), criteria.viewerId(), criteria.master())
                : jpa.countOriginAfter(criteria.originId(), criteria.cursor(), criteria.viewerId(), criteria.master());
    }

    private long countTarget(final RelationshipPageCriteria criteria) {
        if (criteria.hasTypeFilter()) {
            final var type = criteria.type().name();
            return criteria.reverse()
                    ? jpa.countTargetBeforeByType(
                            criteria.targetId(), criteria.cursor(), criteria.viewerId(), criteria.master(), type)
                    : jpa.countTargetAfterByType(
                            criteria.targetId(), criteria.cursor(), criteria.viewerId(), criteria.master(), type);
        }
        return criteria.reverse()
                ? jpa.countTargetBefore(criteria.targetId(), criteria.cursor(), criteria.viewerId(), criteria.master())
                : jpa.countTargetAfter(criteria.targetId(), criteria.cursor(), criteria.viewerId(), criteria.master());
    }

    private List<RelationshipJpaEntity> findEntities(final RelationshipPageCriteria criteria) {
        if (criteria.byOrigin()) {
            return criteria.hasTypeFilter() ? findOriginByType(criteria) : findOrigin(criteria);
        }
        return criteria.hasTypeFilter() ? findTargetByType(criteria) : findTarget(criteria);
    }

    private List<RelationshipJpaEntity> findOrigin(final RelationshipPageCriteria criteria) {
        if (criteria.reverse()) {
            return criteria.hasCursor()
                    ? jpa.findOriginDescendingAfter(
                            criteria.originId(), criteria.cursor(), criteria.viewerId(), criteria.master(),
                            criteria.limit())
                    : jpa.findOriginDescending(
                            criteria.originId(), criteria.viewerId(), criteria.master(), criteria.limit());
        }
        return criteria.hasCursor()
                ? jpa.findOriginAscendingAfter(
                        criteria.originId(), criteria.cursor(), criteria.viewerId(), criteria.master(),
                        criteria.limit())
                : jpa.findOriginAscending(
                        criteria.originId(), criteria.viewerId(), criteria.master(), criteria.limit());
    }

    private List<RelationshipJpaEntity> findOriginByType(final RelationshipPageCriteria criteria) {
        final var type = criteria.type().name();
        if (criteria.reverse()) {
            return criteria.hasCursor()
                    ? jpa.findOriginDescendingAfterByType(
                            criteria.originId(), criteria.cursor(), criteria.viewerId(), criteria.master(), type,
                            criteria.limit())
                    : jpa.findOriginDescendingByType(
                            criteria.originId(), criteria.viewerId(), criteria.master(), type, criteria.limit());
        }
        return criteria.hasCursor()
                ? jpa.findOriginAscendingAfterByType(
                        criteria.originId(), criteria.cursor(), criteria.viewerId(), criteria.master(), type,
                        criteria.limit())
                : jpa.findOriginAscendingByType(
                        criteria.originId(), criteria.viewerId(), criteria.master(), type, criteria.limit());
    }

    private List<RelationshipJpaEntity> findTarget(final RelationshipPageCriteria criteria) {
        if (criteria.reverse()) {
            return criteria.hasCursor()
                    ? jpa.findTargetDescendingAfter(
                            criteria.targetId(), criteria.cursor(), criteria.viewerId(), criteria.master(),
                            criteria.limit())
                    : jpa.findTargetDescending(
                            criteria.targetId(), criteria.viewerId(), criteria.master(), criteria.limit());
        }
        return criteria.hasCursor()
                ? jpa.findTargetAscendingAfter(
                        criteria.targetId(), criteria.cursor(), criteria.viewerId(), criteria.master(),
                        criteria.limit())
                : jpa.findTargetAscending(
                        criteria.targetId(), criteria.viewerId(), criteria.master(), criteria.limit());
    }

    private List<RelationshipJpaEntity> findTargetByType(final RelationshipPageCriteria criteria) {
        final var type = criteria.type().name();
        if (criteria.reverse()) {
            return criteria.hasCursor()
                    ? jpa.findTargetDescendingAfterByType(
                            criteria.targetId(), criteria.cursor(), criteria.viewerId(), criteria.master(), type,
                            criteria.limit())
                    : jpa.findTargetDescendingByType(
                            criteria.targetId(), criteria.viewerId(), criteria.master(), type, criteria.limit());
        }
        return criteria.hasCursor()
                ? jpa.findTargetAscendingAfterByType(
                        criteria.targetId(), criteria.cursor(), criteria.viewerId(), criteria.master(), type,
                        criteria.limit())
                : jpa.findTargetAscendingByType(
                        criteria.targetId(), criteria.viewerId(), criteria.master(), type, criteria.limit());
    }

}
