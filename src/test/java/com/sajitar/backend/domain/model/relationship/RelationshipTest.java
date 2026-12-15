package com.sajitar.backend.domain.model.relationship;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.sajitar.backend.domain.exception.InvalidRelationshipTypeException;

@DisplayName("Relationship (agregado)")
class RelationshipTest {

    private static final UUID ORIGIN = UUID.fromString("0198d979-b161-7000-58c8-f0adba7416cd");

    private static final UUID TARGET = UUID.fromString("0198dea0-0d61-7000-5742-4ff23951c1c6");

    private static final UUID OTHER = UUID.fromString("0198e8ec-c561-7000-04a7-63e9b10b1266");

    @Test
    @DisplayName("create preserva o par, grava o type e nasce com hide falso")
    void createKeepsPairWithoutGeneratedId() {
        final var created = Relationship.create(ORIGIN, TARGET, Relationship.Type.PENDING);

        assertThat(created.originId()).isEqualTo(ORIGIN);
        assertThat(created.targetId()).isEqualTo(TARGET);
        assertThat(created.type()).isEqualTo(Relationship.Type.PENDING);
        assertThat(created.hide()).isFalse();
    }

    @Test
    @DisplayName("criação recusa originId igual a targetId")
    void createRejectsSameEnds() {
        final var thrown = catchThrowable(() -> Relationship.create(ORIGIN, ORIGIN, Relationship.Type.PENDING));

        assertThat(thrown).isInstanceOf(IllegalArgumentException.class);
        assertThat(new Relationship(null, TARGET, Relationship.Type.PENDING, false).originId()).isNull();
    }

    @Test
    @DisplayName("withType copia o par e hide")
    void withTypeCopiesPairAndHide() {
        final var original = new Relationship(ORIGIN, TARGET, Relationship.Type.PENDING, true);
        final var updated = original.withType(Relationship.Type.BLOCKED);

        assertThat(updated.originId()).isEqualTo(ORIGIN);
        assertThat(updated.targetId()).isEqualTo(TARGET);
        assertThat(updated.hide()).isTrue();
        assertThat(updated.type()).isEqualTo(Relationship.Type.BLOCKED);
    }

    @Test
    @DisplayName("equals e hashCode usam só o par")
    void equalsAndHashCodeUseThePair() {
        final var pending = new Relationship(ORIGIN, TARGET, Relationship.Type.PENDING, false);
        final var blocked = new Relationship(ORIGIN, TARGET, Relationship.Type.BLOCKED, true);
        final var other = new Relationship(ORIGIN, OTHER, Relationship.Type.PENDING, false);
        final var otherOrigin = new Relationship(OTHER, TARGET, Relationship.Type.PENDING, false);

        assertThat(pending).isEqualTo(blocked).isNotEqualTo(other).isNotEqualTo(otherOrigin)
                .isNotEqualTo("par").isNotEqualTo(null);
        assertThat(pending.hashCode()).isEqualTo(blocked.hashCode());
    }

    @Test
    @DisplayName("sortId usa targetId na lista da origem e originId na lista do alvo")
    void sortIdFollowsTheListSide() {
        final var relationship = Relationship.create(ORIGIN, TARGET, Relationship.Type.ACCEPTED);

        assertThat(relationship.sortId(true)).isEqualTo(TARGET);
        assertThat(relationship.sortId(false)).isEqualTo(ORIGIN);
    }

    @Test
    @DisplayName("MASTER vê hide e BLOCKED")
    void masterSeesHiddenAndBlocked() {
        final var hidden = new Relationship(ORIGIN, TARGET, Relationship.Type.BLOCKED, true);

        assertThat(hidden.visibleTo(TARGET, true)).isTrue();
    }

    @Test
    @DisplayName("hide verdadeiro fica oculto para quem não é MASTER")
    void hiddenIsInvisibleToNonMaster() {
        final var hidden = new Relationship(ORIGIN, TARGET, Relationship.Type.ACCEPTED, true);

        assertThat(hidden.visibleTo(ORIGIN, false)).isFalse();
        assertThat(hidden.visibleTo(TARGET, false)).isFalse();
    }

    @Test
    @DisplayName("parte bloqueada não vê o BLOCKED e a origem vê")
    void blockedPartyDoesNotSeeTheBlock() {
        final var blocked = Relationship.create(ORIGIN, TARGET, Relationship.Type.BLOCKED);

        assertThat(blocked.visibleTo(TARGET, false)).isFalse();
        assertThat(blocked.visibleTo(ORIGIN, false)).isTrue();
    }

    @Test
    @DisplayName("extremo vê PENDING e ACCEPTED")
    void endpointSeesPendingAndAccepted() {
        final var pending = Relationship.create(ORIGIN, TARGET, Relationship.Type.PENDING);
        final var accepted = Relationship.create(ORIGIN, TARGET, Relationship.Type.ACCEPTED);

        assertThat(pending.visibleTo(TARGET, false)).isTrue();
        assertThat(accepted.visibleTo(ORIGIN, false)).isTrue();
    }

    @Test
    @DisplayName("terceiro vê ACCEPTED com hide falso e não vê PENDING nem BLOCKED")
    void thirdPartySeesOnlyAccepted() {
        assertThat(Relationship.create(ORIGIN, TARGET, Relationship.Type.ACCEPTED).visibleTo(OTHER, false)).isTrue();
        assertThat(Relationship.create(ORIGIN, TARGET, Relationship.Type.PENDING).visibleTo(OTHER, false)).isFalse();
        assertThat(Relationship.create(ORIGIN, TARGET, Relationship.Type.BLOCKED).visibleTo(OTHER, false)).isFalse();
    }

    @ParameterizedTest
    @EnumSource(Relationship.Type.class)
    @DisplayName("Type.parse aceita o nome do enum")
    void parseAcceptsEnumName(final Relationship.Type expected) {
        assertThat(Relationship.Type.parse(expected.name())).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = { "SECRET", "FRIEND", "", "0" })
    @DisplayName("Type.parse rejeita nomes desconhecidos")
    void parseRejectsUnknownNames(final String raw) {
        final var thrown = catchThrowable(() -> Relationship.Type.parse(raw));

        assertThat(thrown).isInstanceOf(InvalidRelationshipTypeException.class);
        final var invalid = (InvalidRelationshipTypeException) thrown;
        assertThat(invalid.rejectedValue()).isEqualTo(raw);
        assertThat(invalid.messageKey()).isEqualTo(InvalidRelationshipTypeException.NOT_FOUND_KEY);
        assertThat(invalid.content()).containsOnlyKeys("type");
    }

    @Test
    @DisplayName("Type.parse rejeita nulo")
    void parseRejectsNull() {
        final var thrown = catchThrowable(() -> Relationship.Type.parse(null));

        assertThat(thrown).isInstanceOf(InvalidRelationshipTypeException.class);
        assertThat(((InvalidRelationshipTypeException) thrown).rejectedValue()).isEqualTo("null");
    }

    @Test
    @DisplayName("transição ilegal guarda a chave de type rejeitado")
    void rejectedTransitionKeepsItsKey() {
        final var invalid = InvalidRelationshipTypeException.rejected("PENDING");

        assertThat(invalid.messageKey()).isEqualTo(InvalidRelationshipTypeException.REJECTED_KEY);
        assertThat(invalid.rejectedValue()).isEqualTo("PENDING");
        assertThat(invalid.content().get("type")).containsExactly(InvalidRelationshipTypeException.REJECTED_KEY);
    }

}
