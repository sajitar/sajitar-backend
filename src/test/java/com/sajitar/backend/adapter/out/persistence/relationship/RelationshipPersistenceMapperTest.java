package com.sajitar.backend.adapter.out.persistence.relationship;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.sajitar.backend.domain.model.relationship.Relationship;

@DisplayName("RelationshipPersistenceMapper")
class RelationshipPersistenceMapperTest {

    @Test
    @DisplayName("toEntity e toDomain preservam o par, type e hide")
    void roundTrip() {
        final var domain = new Relationship(
                UUID.fromString("0198d979-b161-7000-58c8-f0adba7416cd"),
                UUID.fromString("0198dea0-0d61-7000-5742-4ff23951c1c6"),
                Relationship.Type.BLOCKED,
                true);

        final var entity = RelationshipPersistenceMapper.toEntity(domain);
        assertThat(entity.getOriginId()).isEqualTo(domain.originId());
        assertThat(entity.getTargetId()).isEqualTo(domain.targetId());
        assertThat(entity.getType()).isEqualTo(Relationship.Type.BLOCKED);
        assertThat(entity.isHide()).isTrue();

        final var back = RelationshipPersistenceMapper.toDomain(entity);
        assertThat(back).isEqualTo(domain);
        assertThat(back.type()).isEqualTo(domain.type());
        assertThat(back.hide()).isTrue();
    }

}
