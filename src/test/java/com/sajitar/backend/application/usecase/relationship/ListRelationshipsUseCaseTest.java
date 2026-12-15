package com.sajitar.backend.application.usecase.relationship;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.sajitar.backend.application.query.relationship.ListRelationshipsQuery;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.model.relationship.Relationship;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.relationship.RelationshipPageCriteria;
import com.sajitar.backend.domain.port.relationship.RelationshipRepository;
import com.sajitar.backend.domain.validation.Limit;

import jakarta.validation.ConstraintViolationException;

@ExtendWith(MockitoExtension.class)
@DisplayName("ListRelationshipsUseCase")
class ListRelationshipsUseCaseTest {

    @Mock
    private RelationshipRepository relationships;

    @Mock
    private ProfileRepository profiles;

    private ListRelationshipsUseCase useCase;

    @BeforeAll
    static void configureValidation() {
        Limit.LimitValidator.configure(100);
    }

    @BeforeEach
    void setUp() {
        useCase = new ListRelationshipsUseCase(relationships, profiles, RelationshipUseCaseFixture.VALIDATOR);
    }

    @Test
    @DisplayName("lista da origem conta following e deixa preceding em zero")
    void originPageCountsFollowing() {
        final var row = RelationshipUseCaseFixture.pending();
        when(profiles.findById(RelationshipUseCaseFixture.ORIGIN))
                .thenReturn(java.util.Optional.of(RelationshipUseCaseFixture.profile(
                        RelationshipUseCaseFixture.ORIGIN, Profile.Type.WRITER)));
        when(relationships.findPage(any(RelationshipPageCriteria.class))).thenReturn(List.of(row));
        when(relationships.countAfterCursor(any(RelationshipPageCriteria.class))).thenReturn(2L);

        final var listed = useCase.execute(query(
                RelationshipUseCaseFixture.ORIGIN, null, null, false, RelationshipUseCaseFixture.ORIGIN));

        assertThat(listed.master()).isFalse();
        assertThat(listed.page().content()).containsExactly(row);
        assertThat(listed.page().precedingElements()).isZero();
        assertThat(listed.page().followingElements()).isEqualTo(2L);
        verify(relationships).countAfterCursor(new RelationshipPageCriteria(
                RelationshipUseCaseFixture.ORIGIN,
                null,
                null,
                row.targetId(),
                10,
                false,
                RelationshipUseCaseFixture.ORIGIN,
                false));
    }

    @Test
    @DisplayName("lista do alvo com cursor conta preceding no sentido oposto")
    void targetPageWithCursorCountsPreceding() {
        final var row = Relationship.create(
                RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET, Relationship.Type.ACCEPTED);
        final var cursor = UUID.fromString("0198e3c6-6961-7000-f53a-5da3fd3a105f");
        when(profiles.findById(RelationshipUseCaseFixture.TARGET))
                .thenReturn(java.util.Optional.of(RelationshipUseCaseFixture.profile(
                        RelationshipUseCaseFixture.TARGET, Profile.Type.MASTER)));
        when(relationships.findPage(any(RelationshipPageCriteria.class))).thenReturn(List.of(row));
        when(relationships.countAfterCursor(any(RelationshipPageCriteria.class))).thenReturn(1L, 4L);

        final var listed = useCase.execute(new ListRelationshipsQuery(
                null,
                RelationshipUseCaseFixture.TARGET,
                Relationship.Type.ACCEPTED,
                cursor,
                10,
                true,
                RelationshipUseCaseFixture.TARGET));

        assertThat(listed.master()).isTrue();
        assertThat(listed.page().reverse()).isTrue();
        assertThat(listed.page().followingElements()).isEqualTo(1L);
        assertThat(listed.page().precedingElements()).isEqualTo(4L);
        verify(relationships).countAfterCursor(new RelationshipPageCriteria(
                null,
                RelationshipUseCaseFixture.TARGET,
                Relationship.Type.ACCEPTED,
                row.originId(),
                10,
                true,
                RelationshipUseCaseFixture.TARGET,
                true));
        verify(relationships).countAfterCursor(new RelationshipPageCriteria(
                null,
                RelationshipUseCaseFixture.TARGET,
                Relationship.Type.ACCEPTED,
                row.originId(),
                10,
                false,
                RelationshipUseCaseFixture.TARGET,
                true));
    }

    @Test
    @DisplayName("página vazia não conta o cursor")
    void emptyPageSkipsCount() {
        when(profiles.findById(RelationshipUseCaseFixture.ORIGIN))
                .thenReturn(java.util.Optional.of(RelationshipUseCaseFixture.profile(
                        RelationshipUseCaseFixture.ORIGIN, Profile.Type.WRITER)));
        when(relationships.findPage(any(RelationshipPageCriteria.class))).thenReturn(List.of());

        final var listed = useCase.execute(query(
                RelationshipUseCaseFixture.ORIGIN, null, null, true, RelationshipUseCaseFixture.ORIGIN));

        assertThat(listed.page().isEmpty()).isTrue();
        assertThat(listed.page().reverse()).isTrue();
        verify(relationships, never()).countAfterCursor(any());
    }

    @Test
    @DisplayName("sem os dois ids responde 400 antes do repositório")
    void missingBothIdsDoesNotCallRepository() {
        final var thrown = catchThrowable(() -> useCase.execute(query(
                null, null, null, false, RelationshipUseCaseFixture.ORIGIN)));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        assertThat(((ConstraintViolationException) thrown).getConstraintViolations())
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsExactlyInAnyOrder("originId", "targetId");
        verify(profiles, never()).findById(any());
    }

    @Test
    @DisplayName("viewer nulo ou limit inválido responde 400 antes do repositório")
    void invalidQueryDoesNotCallRepository() {
        final var viewer = catchThrowable(() -> useCase.execute(query(
                RelationshipUseCaseFixture.ORIGIN, null, null, false, null)));
        final var limit = catchThrowable(() -> useCase.execute(new ListRelationshipsQuery(
                RelationshipUseCaseFixture.ORIGIN, null, null, null, 0, false, RelationshipUseCaseFixture.ORIGIN)));

        assertThat(viewer).isInstanceOf(ConstraintViolationException.class);
        assertThat(limit).isInstanceOf(ConstraintViolationException.class);
        verify(relationships, never()).findPage(any());
    }

    private static ListRelationshipsQuery query(
            final UUID originId,
            final UUID targetId,
            final UUID cursor,
            final boolean reverse,
            final UUID viewerId) {
        return new ListRelationshipsQuery(originId, targetId, null, cursor, 10, reverse, viewerId);
    }

}
