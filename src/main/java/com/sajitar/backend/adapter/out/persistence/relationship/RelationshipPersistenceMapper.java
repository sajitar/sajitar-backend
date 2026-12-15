package com.sajitar.backend.adapter.out.persistence.relationship;

import com.sajitar.backend.domain.model.relationship.Relationship;

import lombok.experimental.UtilityClass;

@UtilityClass
final class RelationshipPersistenceMapper {

    static Relationship toDomain(final RelationshipJpaEntity entity) {
        return new Relationship(entity.getOriginId(), entity.getTargetId(), entity.getType(), entity.isHide());
    }

    static RelationshipJpaEntity toEntity(final Relationship relationship) {
        return RelationshipJpaEntity.builder()
                .originId(relationship.originId())
                .targetId(relationship.targetId())
                .type(relationship.type())
                .hide(relationship.hide())
                .build();
    }

}
