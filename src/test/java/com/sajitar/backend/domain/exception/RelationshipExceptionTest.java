package com.sajitar.backend.domain.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Exceções de Relationship")
class RelationshipExceptionTest {

    @Test
    @DisplayName("ausente e duplicado guardam mapa vazio")
    void notFoundAndDuplicateKeepEmptyContent() {
        assertThat(new RelationshipNotFoundException().content()).isEmpty();
        assertThat(new DuplicateRelationshipException().content()).isEmpty();
    }

    @Test
    @DisplayName("não verificado aponta o extremo que tem o checker")
    void unverifiedNamesTheUncheckedEnd() {
        assertThat(UnverifiedRelationshipException.of(true, false).content()).containsOnlyKeys("originId");
        assertThat(UnverifiedRelationshipException.of(false, true).content()).containsOnlyKeys("targetId");
        assertThat(UnverifiedRelationshipException.of(true, true).content()).containsOnlyKeys("originId", "targetId");
        assertThat(UnverifiedRelationshipException.of(false, false).content()).isEmpty();
        assertThat(UnverifiedRelationshipException.of(true, false).content().get("originId"))
                .containsExactly(UnverifiedRelationshipException.MESSAGE_KEY);
    }

    @Test
    @DisplayName("READER aponta originId e quem não é extremo aponta os dois ids")
    void forbiddenNamesTheCaller() {
        assertThat(ForbiddenRelationshipException.reader().content()).containsOnlyKeys("originId");
        assertThat(ForbiddenRelationshipException.reader().content().get("originId"))
                .containsExactly(ForbiddenRelationshipException.ORIGIN_KEY);
        assertThat(ForbiddenRelationshipException.notEndpoint().content()).containsOnlyKeys("originId", "targetId");
        assertThat(ForbiddenRelationshipException.notEndpoint().content().get("targetId"))
                .containsExactly(ForbiddenRelationshipException.ENDS_KEY);
    }

    @Test
    @DisplayName("bloqueio de MASTER aponta targetId")
    void blockNamesTheTarget() {
        assertThat(new ForbiddenRelationshipBlockException().content()).containsOnlyKeys("targetId");
        assertThat(new ForbiddenRelationshipBlockException().content().get("targetId"))
                .containsExactly(ForbiddenRelationshipBlockException.MESSAGE_KEY);
    }

}
