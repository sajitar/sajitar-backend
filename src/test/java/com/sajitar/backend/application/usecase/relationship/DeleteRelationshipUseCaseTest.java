package com.sajitar.backend.application.usecase.relationship;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.sajitar.backend.application.command.relationship.DeleteRelationshipCommand;
import com.sajitar.backend.domain.exception.ForbiddenRelationshipException;
import com.sajitar.backend.domain.exception.RelationshipNotFoundException;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.model.relationship.Relationship;
import com.sajitar.backend.domain.port.checker.CheckerRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.relationship.RelationshipRepository;

import jakarta.validation.ConstraintViolationException;

@ExtendWith(MockitoExtension.class)
@DisplayName("DeleteRelationshipUseCase")
class DeleteRelationshipUseCaseTest {

    @Mock
    private RelationshipRepository relationships;

    @Mock
    private ProfileRepository profiles;

    @Mock
    private CheckerRepository checkers;

    private DeleteRelationshipUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new DeleteRelationshipUseCase(
                relationships, profiles, checkers, RelationshipUseCaseFixture.VALIDATOR);
    }

    @Test
    @DisplayName("origem exclui PENDING")
    void originDeletesPending() {
        visible(RelationshipUseCaseFixture.pending(), RelationshipUseCaseFixture.ORIGIN, Profile.Type.WRITER);

        useCase.execute(command(), RelationshipUseCaseFixture.ORIGIN);

        verify(relationships).deleteByPair(RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET);
    }

    @Test
    @DisplayName("alvo exclui ACCEPTED")
    void targetDeletesAccepted() {
        final var accepted = Relationship.create(
                RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET, Relationship.Type.ACCEPTED);
        visible(accepted, RelationshipUseCaseFixture.TARGET, Profile.Type.WRITER);

        useCase.execute(command(), RelationshipUseCaseFixture.TARGET);

        verify(relationships).deleteByPair(RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET);
    }

    @Test
    @DisplayName("origem exclui BLOCKED")
    void originDeletesBlocked() {
        final var blocked = Relationship.create(
                RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET, Relationship.Type.BLOCKED);
        visible(blocked, RelationshipUseCaseFixture.ORIGIN, Profile.Type.WRITER);

        useCase.execute(command(), RelationshipUseCaseFixture.ORIGIN);

        verify(relationships).deleteByPair(RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET);
    }

    @Test
    @DisplayName("alvo MASTER de BLOCKED recebe 403")
    void blockedTargetWhoIsMasterIsForbidden() {
        final var blocked = Relationship.create(
                RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET, Relationship.Type.BLOCKED);
        visible(blocked, RelationshipUseCaseFixture.TARGET, Profile.Type.MASTER);

        final var thrown = catchThrowable(() -> useCase.execute(command(), RelationshipUseCaseFixture.TARGET));

        assertThat(thrown).isInstanceOf(ForbiddenRelationshipException.class);
        verify(relationships, never()).deleteByPair(any(), any());
    }

    @Test
    @DisplayName("parte bloqueada recebe 404")
    void blockedPartyIsNotFound() {
        final var blocked = Relationship.create(
                RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET, Relationship.Type.BLOCKED);
        visible(blocked, RelationshipUseCaseFixture.TARGET, Profile.Type.WRITER);

        final var thrown = catchThrowable(() -> useCase.execute(command(), RelationshipUseCaseFixture.TARGET));

        assertThat(thrown).isInstanceOf(RelationshipNotFoundException.class);
        verify(relationships, never()).deleteByPair(any(), any());
    }

    @Test
    @DisplayName("terceiro que vê ACCEPTED recebe 403")
    void thirdPartyIsForbidden() {
        final var accepted = Relationship.create(
                RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET, Relationship.Type.ACCEPTED);
        visible(accepted, RelationshipUseCaseFixture.OTHER, Profile.Type.WRITER);

        final var thrown = catchThrowable(() -> useCase.execute(command(), RelationshipUseCaseFixture.OTHER));

        assertThat(thrown).isInstanceOf(ForbiddenRelationshipException.class);
    }

    @Test
    @DisplayName("hide verdadeiro fica 404 para quem não é MASTER")
    void hiddenIsNotFound() {
        final var hidden = new Relationship(
                RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET, Relationship.Type.PENDING, true);
        visible(hidden, RelationshipUseCaseFixture.ORIGIN, Profile.Type.WRITER);

        final var thrown = catchThrowable(() -> useCase.execute(command(), RelationshipUseCaseFixture.ORIGIN));

        assertThat(thrown).isInstanceOf(RelationshipNotFoundException.class);
    }

    @Test
    @DisplayName("par ausente responde 404")
    void missingPairIsNotFound() {
        when(relationships.findByPair(any(), any())).thenReturn(Optional.empty());

        final var thrown = catchThrowable(() -> useCase.execute(command(), RelationshipUseCaseFixture.ORIGIN));

        assertThat(thrown).isInstanceOf(RelationshipNotFoundException.class);
        verify(profiles, never()).findById(any());
    }

    @Test
    @DisplayName("ids iguais respondem 400 nos dois campos")
    void equalIdsAreRejected() {
        final var thrown = catchThrowable(() -> useCase.execute(
                new DeleteRelationshipCommand(RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.ORIGIN),
                RelationshipUseCaseFixture.ORIGIN));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        verify(relationships, never()).findByPair(any(), any());
    }

    @Test
    @DisplayName("extremo nulo responde 400 antes do repositório")
    void nullEndDoesNotCallRepository() {
        final var thrown = catchThrowable(() -> useCase.execute(
                new DeleteRelationshipCommand(null, RelationshipUseCaseFixture.TARGET),
                RelationshipUseCaseFixture.ORIGIN));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        verify(relationships, never()).findByPair(any(), any());
    }

    @Test
    @DisplayName("viewer nulo responde 400 antes do repositório")
    void nullViewerDoesNotCallRepository() {
        final var thrown = catchThrowable(() -> useCase.execute(command(), null));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        verify(relationships, never()).findByPair(any(), any());
    }

    private void visible(final Relationship relationship, final UUID viewerId, final Profile.Type type) {
        when(relationships.findByPair(relationship.originId(), relationship.targetId()))
                .thenReturn(Optional.of(relationship));
        when(profiles.findById(viewerId))
                .thenReturn(Optional.of(RelationshipUseCaseFixture.profile(viewerId, type)));
        when(checkers.findByProfileIdAndType(any(UUID.class), any())).thenReturn(Optional.empty());
    }

    private static DeleteRelationshipCommand command() {
        return new DeleteRelationshipCommand(RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET);
    }

}
