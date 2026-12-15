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
        final var type = typeName(criteria);
        final var unfiltered = !criteria.hasTypeFilter();
        if (criteria.byOrigin()) {
            return criteria.reverse()
                    ? jpa.countOriginBefore(
                            criteria.originId(), criteria.cursor(), criteria.viewerId(), criteria.master(), unfiltered, type)
                    : jpa.countOriginAfter(
                            criteria.originId(), criteria.cursor(), criteria.viewerId(), criteria.master(), unfiltered, type);
        }
        return criteria.reverse()
                ? jpa.countTargetBefore(
                        criteria.targetId(), criteria.cursor(), criteria.viewerId(), criteria.master(), unfiltered, type)
                : jpa.countTargetAfter(
                        criteria.targetId(), criteria.cursor(), criteria.viewerId(), criteria.master(), unfiltered, type);
    }

    private List<RelationshipJpaEntity> findEntities(final RelationshipPageCriteria criteria) {
        final var type = typeName(criteria);
        final var unfiltered = !criteria.hasTypeFilter();
        if (criteria.byOrigin()) {
            if (criteria.reverse()) {
                return criteria.hasCursor()
                        ? jpa.findOriginDescendingAfter(
                                criteria.originId(), criteria.cursor(), criteria.viewerId(), criteria.master(),
                                unfiltered, type, criteria.limit())
                        : jpa.findOriginDescending(
                                criteria.originId(), criteria.viewerId(), criteria.master(), unfiltered, type,
                                criteria.limit());
            }
            return criteria.hasCursor()
                    ? jpa.findOriginAscendingAfter(
                            criteria.originId(), criteria.cursor(), criteria.viewerId(), criteria.master(),
                            unfiltered, type, criteria.limit())
                    : jpa.findOriginAscending(
                            criteria.originId(), criteria.viewerId(), criteria.master(), unfiltered, type,
                            criteria.limit());
        }
        if (criteria.reverse()) {
            return criteria.hasCursor()
                    ? jpa.findTargetDescendingAfter(
                            criteria.targetId(), criteria.cursor(), criteria.viewerId(), criteria.master(),
                            unfiltered, type, criteria.limit())
                    : jpa.findTargetDescending(
                            criteria.targetId(), criteria.viewerId(), criteria.master(), unfiltered, type,
                            criteria.limit());
        }
        return criteria.hasCursor()
                ? jpa.findTargetAscendingAfter(
                        criteria.targetId(), criteria.cursor(), criteria.viewerId(), criteria.master(),
                        unfiltered, type, criteria.limit())
                : jpa.findTargetAscending(
                        criteria.targetId(), criteria.viewerId(), criteria.master(), unfiltered, type, criteria.limit());
    }

    private static String typeName(final RelationshipPageCriteria criteria) {
        return criteria.hasTypeFilter() ? criteria.type().name() : Relationship.Type.PENDING.name();
    }

}
