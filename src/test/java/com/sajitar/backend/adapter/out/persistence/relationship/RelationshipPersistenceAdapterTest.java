package com.sajitar.backend.adapter.out.persistence.relationship;

import static org.assertj.core.api.Assertions.assertThat;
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

import com.sajitar.backend.domain.model.relationship.Relationship;
import com.sajitar.backend.domain.port.relationship.RelationshipPageCriteria;

@ExtendWith(MockitoExtension.class)
@DisplayName("RelationshipPersistenceAdapter")
class RelationshipPersistenceAdapterTest {

    private static final UUID ORIGIN = UUID.fromString("0198d979-b161-7000-58c8-f0adba7416cd");

    private static final UUID TARGET = UUID.fromString("0198dea0-0d61-7000-5742-4ff23951c1c6");

    private static final UUID VIEWER = UUID.fromString("0198e8ec-c561-7000-04a7-63e9b10b1266");

    private static final UUID CURSOR = UUID.fromString("0198e3c6-6961-7000-f53a-5da3fd3a105f");

    @Mock
    private RelationshipJpaRepository jpa;

    private RelationshipPersistenceAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new RelationshipPersistenceAdapter(jpa);
    }

    @Test
    @DisplayName("save, find e delete delegam ao par")
    void delegatesCrud() {
        final var domain = Relationship.create(ORIGIN, TARGET, Relationship.Type.PENDING);
        final var entity = RelationshipPersistenceMapper.toEntity(domain);
        when(jpa.save(org.mockito.ArgumentMatchers.any(RelationshipJpaEntity.class))).thenReturn(entity);
        when(jpa.findById(new RelationshipId(ORIGIN, TARGET)))
                .thenReturn(Optional.of(entity))
                .thenReturn(Optional.empty());

        assertThat(adapter.save(domain)).isEqualTo(domain);
        assertThat(adapter.findByPair(ORIGIN, TARGET)).contains(domain);
        assertThat(adapter.findByPair(ORIGIN, TARGET)).isEmpty();
        adapter.deleteByPair(ORIGIN, TARGET);
        verify(jpa).deleteById(new RelationshipId(ORIGIN, TARGET));
    }

    @Test
    @DisplayName("blocks é verdadeiro só quando há par BLOCKED")
    void blocksWhenCountIsPositive() {
        when(jpa.countBlocked(ORIGIN, TARGET)).thenReturn(0L, 2L);

        assertThat(adapter.blocks(ORIGIN, TARGET)).isFalse();
        assertThat(adapter.blocks(ORIGIN, TARGET)).isTrue();
    }

    @Test
    @DisplayName("findPage cobre origem e alvo, com e sem cursor e type")
    void findPageCoversBothSides() {
        final var entity = RelationshipPersistenceMapper.toEntity(
                Relationship.create(ORIGIN, TARGET, Relationship.Type.ACCEPTED));
        when(jpa.findOriginAscending(ORIGIN, VIEWER, false, true, Relationship.Type.PENDING.name(), 10))
                .thenReturn(List.of(entity));
        when(jpa.findOriginAscendingAfter(
                ORIGIN, CURSOR, VIEWER, false, false, Relationship.Type.ACCEPTED.name(), 10))
                .thenReturn(List.of());
        when(jpa.findOriginDescending(ORIGIN, VIEWER, false, true, Relationship.Type.PENDING.name(), 10))
                .thenReturn(List.of());
        when(jpa.findOriginDescendingAfter(
                ORIGIN, CURSOR, VIEWER, false, true, Relationship.Type.PENDING.name(), 10))
                .thenReturn(List.of());
        when(jpa.findTargetAscending(TARGET, VIEWER, true, true, Relationship.Type.PENDING.name(), 10))
                .thenReturn(List.of());
        when(jpa.findTargetAscendingAfter(
                TARGET, CURSOR, VIEWER, true, false, Relationship.Type.BLOCKED.name(), 10))
                .thenReturn(List.of());
        when(jpa.findTargetDescending(TARGET, VIEWER, true, true, Relationship.Type.PENDING.name(), 10))
                .thenReturn(List.of());
        when(jpa.findTargetDescendingAfter(
                TARGET, CURSOR, VIEWER, true, true, Relationship.Type.PENDING.name(), 10))
                .thenReturn(List.of());

        assertThat(adapter.findPage(origin(null, null, false))).contains(entityToDomain(entity));
        assertThat(adapter.findPage(origin(Relationship.Type.ACCEPTED, CURSOR, false))).isEmpty();
        assertThat(adapter.findPage(origin(null, null, true))).isEmpty();
        assertThat(adapter.findPage(origin(null, CURSOR, true))).isEmpty();
        assertThat(adapter.findPage(target(null, null, false))).isEmpty();
        assertThat(adapter.findPage(target(Relationship.Type.BLOCKED, CURSOR, false))).isEmpty();
        assertThat(adapter.findPage(target(null, null, true))).isEmpty();
        assertThat(adapter.findPage(target(null, CURSOR, true))).isEmpty();
    }

    @Test
    @DisplayName("countAfterCursor cobre os dois sentidos e o cursor ausente")
    void countAfterCursorCoversDirections() {
        when(jpa.countOriginAfter(ORIGIN, CURSOR, VIEWER, false, true, Relationship.Type.PENDING.name()))
                .thenReturn(1L);
        when(jpa.countOriginBefore(ORIGIN, CURSOR, VIEWER, false, false, Relationship.Type.PENDING.name()))
                .thenReturn(2L);
        when(jpa.countTargetAfter(TARGET, CURSOR, VIEWER, true, true, Relationship.Type.PENDING.name()))
                .thenReturn(3L);
        when(jpa.countTargetBefore(TARGET, CURSOR, VIEWER, true, false, Relationship.Type.ACCEPTED.name()))
                .thenReturn(4L);

        assertThat(adapter.countAfterCursor(origin(null, null, false))).isZero();
        assertThat(adapter.countAfterCursor(origin(null, CURSOR, false))).isEqualTo(1L);
        assertThat(adapter.countAfterCursor(origin(Relationship.Type.PENDING, CURSOR, true))).isEqualTo(2L);
        assertThat(adapter.countAfterCursor(target(null, CURSOR, false))).isEqualTo(3L);
        assertThat(adapter.countAfterCursor(target(Relationship.Type.ACCEPTED, CURSOR, true))).isEqualTo(4L);
    }

    private static Relationship entityToDomain(final RelationshipJpaEntity entity) {
        return RelationshipPersistenceMapper.toDomain(entity);
    }

    private static RelationshipPageCriteria origin(
            final Relationship.Type type, final UUID cursor, final boolean reverse) {
        return new RelationshipPageCriteria(ORIGIN, null, type, cursor, 10, reverse, VIEWER, false);
    }

    private static RelationshipPageCriteria target(
            final Relationship.Type type, final UUID cursor, final boolean reverse) {
        return new RelationshipPageCriteria(null, TARGET, type, cursor, 10, reverse, VIEWER, true);
    }

}
