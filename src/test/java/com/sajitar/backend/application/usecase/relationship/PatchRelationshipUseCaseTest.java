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

import com.sajitar.backend.application.command.PatchValue;
import com.sajitar.backend.application.command.relationship.PatchRelationshipCommand;
import com.sajitar.backend.domain.exception.ForbiddenRelationshipException;
import com.sajitar.backend.domain.exception.InvalidRelationshipTypeException;
import com.sajitar.backend.domain.exception.RelationshipNotFoundException;
import com.sajitar.backend.domain.exception.UnverifiedRelationshipException;
import com.sajitar.backend.domain.model.checker.Checker;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.model.relationship.Relationship;
import com.sajitar.backend.domain.port.checker.CheckerRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.relationship.RelationshipRepository;

import jakarta.validation.ConstraintViolationException;

@ExtendWith(MockitoExtension.class)
@DisplayName("PatchRelationshipUseCase")
class PatchRelationshipUseCaseTest {

    @Mock
    private RelationshipRepository relationships;

    @Mock
    private ProfileRepository profiles;

    @Mock
    private CheckerRepository checkers;

    private PatchRelationshipUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new PatchRelationshipUseCase(
                relationships, profiles, checkers, RelationshipUseCaseFixture.VALIDATOR);
    }

    @Test
    @DisplayName("origem grava BLOCKED a partir de PENDING")
    void originBlocksPending() {
        final var existing = RelationshipUseCaseFixture.pending();
        visible(existing, RelationshipUseCaseFixture.ORIGIN, Profile.Type.WRITER);
        when(relationships.save(any(Relationship.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var updated = useCase.execute(command(PatchValue.of("BLOCKED")), RelationshipUseCaseFixture.ORIGIN);

        assertThat(updated.relationship().type()).isEqualTo(Relationship.Type.BLOCKED);
        assertThat(updated.relationship().hide()).isFalse();
        assertThat(updated.master()).isFalse();
    }

    @Test
    @DisplayName("alvo grava ACCEPTED a partir de PENDING")
    void targetAcceptsPending() {
        visible(RelationshipUseCaseFixture.pending(), RelationshipUseCaseFixture.TARGET, Profile.Type.WRITER);
        when(relationships.save(any(Relationship.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var updated = useCase.execute(command(PatchValue.of("ACCEPTED")), RelationshipUseCaseFixture.TARGET);

        assertThat(updated.relationship().type()).isEqualTo(Relationship.Type.ACCEPTED);
    }

    @Test
    @DisplayName("origem grava BLOCKED a partir de ACCEPTED")
    void originBlocksAccepted() {
        final var accepted = Relationship.create(
                RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET, Relationship.Type.ACCEPTED);
        visible(accepted, RelationshipUseCaseFixture.ORIGIN, Profile.Type.WRITER);
        when(relationships.save(any(Relationship.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var updated = useCase.execute(command(PatchValue.of("BLOCKED")), RelationshipUseCaseFixture.ORIGIN);

        assertThat(updated.relationship().type()).isEqualTo(Relationship.Type.BLOCKED);
    }

    @Test
    @DisplayName("BLOCKED com pedido BLOCKED pela origem mantém o par sem gravar")
    void blockedRequestByOriginKeepsThePair() {
        final var blocked = Relationship.create(
                RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET, Relationship.Type.BLOCKED);
        visible(blocked, RelationshipUseCaseFixture.ORIGIN, Profile.Type.MASTER);

        final var updated = useCase.execute(command(PatchValue.of("BLOCKED")), RelationshipUseCaseFixture.ORIGIN);

        assertThat(updated.relationship()).isEqualTo(blocked);
        assertThat(updated.master()).isTrue();
        verify(relationships, never()).save(any());
    }

    @Test
    @DisplayName("ACCEPTED com pedido ACCEPTED pelo alvo mantém o par sem gravar")
    void acceptedRequestByTargetKeepsThePair() {
        final var accepted = Relationship.create(
                RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET, Relationship.Type.ACCEPTED);
        visible(accepted, RelationshipUseCaseFixture.TARGET, Profile.Type.WRITER);

        final var updated = useCase.execute(command(PatchValue.of("ACCEPTED")), RelationshipUseCaseFixture.TARGET);

        assertThat(updated.relationship().type()).isEqualTo(Relationship.Type.ACCEPTED);
        verify(relationships, never()).save(any());
    }

    @Test
    @DisplayName("type nulo ou omitido responde 400 depois da visibilidade")
    void nullTypeIsBadRequest() {
        visible(RelationshipUseCaseFixture.pending(), RelationshipUseCaseFixture.ORIGIN, Profile.Type.WRITER);

        final var absent = catchThrowable(() -> useCase.execute(command(null), RelationshipUseCaseFixture.ORIGIN));
        final var explicit = catchThrowable(() -> useCase.execute(
                command(PatchValue.of(null)), RelationshipUseCaseFixture.ORIGIN));

        assertThat(absent).isInstanceOf(InvalidRelationshipTypeException.class);
        assertThat(explicit).isInstanceOf(InvalidRelationshipTypeException.class);
        verify(relationships, never()).save(any());
    }

    @Test
    @DisplayName("PENDING e type desconhecido respondem 400")
    void illegalTypeIsBadRequest() {
        visible(RelationshipUseCaseFixture.pending(), RelationshipUseCaseFixture.ORIGIN, Profile.Type.WRITER);

        final var pending = catchThrowable(() -> useCase.execute(
                command(PatchValue.of("PENDING")), RelationshipUseCaseFixture.ORIGIN));
        final var unknown = catchThrowable(() -> useCase.execute(
                command(PatchValue.of("FRIEND")), RelationshipUseCaseFixture.ORIGIN));

        assertThat(pending).isInstanceOf(InvalidRelationshipTypeException.class);
        assertThat(((InvalidRelationshipTypeException) pending).messageKey())
                .isEqualTo(InvalidRelationshipTypeException.REJECTED_KEY);
        assertThat(unknown).isInstanceOf(InvalidRelationshipTypeException.class);
        assertThat(((InvalidRelationshipTypeException) unknown).messageKey())
                .isEqualTo(InvalidRelationshipTypeException.NOT_FOUND_KEY);
    }

    @Test
    @DisplayName("origem não grava ACCEPTED e alvo não grava BLOCKED")
    void actorCannotWriteTheOtherType() {
        visible(RelationshipUseCaseFixture.pending(), RelationshipUseCaseFixture.ORIGIN, Profile.Type.WRITER);
        final var origin = catchThrowable(() -> useCase.execute(
                command(PatchValue.of("ACCEPTED")), RelationshipUseCaseFixture.ORIGIN));

        visible(RelationshipUseCaseFixture.pending(), RelationshipUseCaseFixture.TARGET, Profile.Type.WRITER);
        final var target = catchThrowable(() -> useCase.execute(
                command(PatchValue.of("BLOCKED")), RelationshipUseCaseFixture.TARGET));

        assertThat(origin).isInstanceOf(InvalidRelationshipTypeException.class);
        assertThat(target).isInstanceOf(InvalidRelationshipTypeException.class);
    }

    @Test
    @DisplayName("PATCH não sai de BLOCKED")
    void blockedDoesNotLeave() {
        final var blocked = Relationship.create(
                RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET, Relationship.Type.BLOCKED);
        visible(blocked, RelationshipUseCaseFixture.ORIGIN, Profile.Type.WRITER);

        final var thrown = catchThrowable(() -> useCase.execute(
                command(PatchValue.of("ACCEPTED")), RelationshipUseCaseFixture.ORIGIN));

        assertThat(thrown).isInstanceOf(InvalidRelationshipTypeException.class);
        verify(relationships, never()).save(any());
    }

    @Test
    @DisplayName("extremo nulo responde 400 antes do repositório")
    void nullEndDoesNotCallRepository() {
        final var thrown = catchThrowable(() -> useCase.execute(
                new PatchRelationshipCommand(null, RelationshipUseCaseFixture.TARGET, PatchValue.of("BLOCKED")),
                RelationshipUseCaseFixture.ORIGIN));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        verify(relationships, never()).findByPair(any(), any());
    }

    @Test
    @DisplayName("viewer nulo responde 400 antes do repositório")
    void nullViewerDoesNotCallRepository() {
        final var thrown = catchThrowable(() -> useCase.execute(command(PatchValue.of("BLOCKED")), null));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        verify(relationships, never()).findByPair(any(), any());
    }

    @Test
    @DisplayName("ids iguais respondem 400 nos dois campos")
    void equalIdsAreRejected() {
        final var thrown = catchThrowable(() -> useCase.execute(
                new PatchRelationshipCommand(
                        RelationshipUseCaseFixture.ORIGIN,
                        RelationshipUseCaseFixture.ORIGIN,
                        PatchValue.of("BLOCKED")),
                RelationshipUseCaseFixture.ORIGIN));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        assertThat(((ConstraintViolationException) thrown).getConstraintViolations())
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsExactlyInAnyOrder("originId", "targetId");
        verify(relationships, never()).findByPair(any(), any());
    }

    @Test
    @DisplayName("par ausente responde 404")
    void missingPairIsNotFound() {
        when(relationships.findByPair(RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET))
                .thenReturn(Optional.empty());

        final var thrown = catchThrowable(() -> useCase.execute(
                command(PatchValue.of("BLOCKED")), RelationshipUseCaseFixture.ORIGIN));

        assertThat(thrown).isInstanceOf(RelationshipNotFoundException.class);
        verify(profiles, never()).findById(any());
    }

    @Test
    @DisplayName("MASTER encontra VERIFY_EMAIL antes do corpo")
    void masterUnverifiedIsBadRequestBeforeBody() {
        when(relationships.findByPair(RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET))
                .thenReturn(Optional.of(RelationshipUseCaseFixture.pending()));
        when(profiles.findById(RelationshipUseCaseFixture.OTHER))
                .thenReturn(Optional.of(RelationshipUseCaseFixture.profile(
                        RelationshipUseCaseFixture.OTHER, Profile.Type.MASTER)));
        when(checkers.findByProfileIdAndType(RelationshipUseCaseFixture.ORIGIN, Checker.Type.VERIFY_EMAIL))
                .thenReturn(Optional.of(Checker.create(
                        RelationshipUseCaseFixture.ORIGIN, Checker.Type.VERIFY_EMAIL)));
        when(checkers.findByProfileIdAndType(RelationshipUseCaseFixture.TARGET, Checker.Type.VERIFY_EMAIL))
                .thenReturn(Optional.empty());

        final var thrown = catchThrowable(() -> useCase.execute(command(null), RelationshipUseCaseFixture.OTHER));

        assertThat(thrown).isInstanceOf(UnverifiedRelationshipException.class);
    }

    @Test
    @DisplayName("quem não é MASTER recebe 404 quando há VERIFY_EMAIL")
    void nonMasterUnverifiedIsNotFound() {
        when(relationships.findByPair(RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET))
                .thenReturn(Optional.of(RelationshipUseCaseFixture.pending()));
        when(profiles.findById(RelationshipUseCaseFixture.ORIGIN))
                .thenReturn(Optional.of(RelationshipUseCaseFixture.profile(
                        RelationshipUseCaseFixture.ORIGIN, Profile.Type.WRITER)));
        when(checkers.findByProfileIdAndType(any(UUID.class), any()))
                .thenReturn(Optional.of(Checker.create(
                        RelationshipUseCaseFixture.TARGET, Checker.Type.VERIFY_EMAIL)));

        final var thrown = catchThrowable(() -> useCase.execute(
                command(PatchValue.of("BLOCKED")), RelationshipUseCaseFixture.ORIGIN));

        assertThat(thrown).isInstanceOf(RelationshipNotFoundException.class);
    }

    @Test
    @DisplayName("hide verdadeiro fica 404 para quem não é MASTER, antes do corpo")
    void hiddenIsNotFoundBeforeBody() {
        final var hidden = new Relationship(
                RelationshipUseCaseFixture.ORIGIN,
                RelationshipUseCaseFixture.TARGET,
                Relationship.Type.PENDING,
                true);
        visible(hidden, RelationshipUseCaseFixture.ORIGIN, Profile.Type.WRITER);

        final var thrown = catchThrowable(() -> useCase.execute(command(null), RelationshipUseCaseFixture.ORIGIN));

        assertThat(thrown).isInstanceOf(RelationshipNotFoundException.class);
    }

    @Test
    @DisplayName("MASTER origem altera o par oculto")
    void masterOriginPatchesHiddenPair() {
        final var hidden = new Relationship(
                RelationshipUseCaseFixture.ORIGIN,
                RelationshipUseCaseFixture.TARGET,
                Relationship.Type.PENDING,
                true);
        visible(hidden, RelationshipUseCaseFixture.ORIGIN, Profile.Type.MASTER);
        when(relationships.save(any(Relationship.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var updated = useCase.execute(command(PatchValue.of("BLOCKED")), RelationshipUseCaseFixture.ORIGIN);

        assertThat(updated.relationship().hide()).isTrue();
        assertThat(updated.relationship().type()).isEqualTo(Relationship.Type.BLOCKED);
    }

    @Test
    @DisplayName("terceiro que vê ACCEPTED recebe 403 antes do corpo")
    void thirdPartyIsForbiddenBeforeBody() {
        final var accepted = Relationship.create(
                RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET, Relationship.Type.ACCEPTED);
        visible(accepted, RelationshipUseCaseFixture.OTHER, Profile.Type.MASTER);

        final var thrown = catchThrowable(() -> useCase.execute(command(null), RelationshipUseCaseFixture.OTHER));

        assertThat(thrown).isInstanceOf(ForbiddenRelationshipException.class);
        assertThat(((ForbiddenRelationshipException) thrown).content()).containsOnlyKeys("originId", "targetId");
    }

    @Test
    @DisplayName("alvo MASTER de BLOCKED não grava ACCEPTED")
    void blockedTargetWhoIsMasterCannotAccept() {
        final var blocked = Relationship.create(
                RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET, Relationship.Type.BLOCKED);
        visible(blocked, RelationshipUseCaseFixture.TARGET, Profile.Type.MASTER);

        final var thrown = catchThrowable(() -> useCase.execute(
                command(PatchValue.of("ACCEPTED")), RelationshipUseCaseFixture.TARGET));

        assertThat(thrown).isInstanceOf(InvalidRelationshipTypeException.class);
    }

    private void visible(final Relationship relationship, final UUID viewerId, final Profile.Type type) {
        when(relationships.findByPair(relationship.originId(), relationship.targetId()))
                .thenReturn(Optional.of(relationship));
        when(profiles.findById(viewerId))
                .thenReturn(Optional.of(RelationshipUseCaseFixture.profile(viewerId, type)));
        when(checkers.findByProfileIdAndType(any(UUID.class), any())).thenReturn(Optional.empty());
    }

    private static PatchRelationshipCommand command(final PatchValue<String> type) {
        return new PatchRelationshipCommand(
                RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET, type);
    }

}
