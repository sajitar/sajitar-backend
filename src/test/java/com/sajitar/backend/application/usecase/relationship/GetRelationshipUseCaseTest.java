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

import com.sajitar.backend.application.query.relationship.GetRelationshipQuery;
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
@DisplayName("GetRelationshipUseCase")
class GetRelationshipUseCaseTest {

    @Mock
    private RelationshipRepository relationships;

    @Mock
    private ProfileRepository profiles;

    @Mock
    private CheckerRepository checkers;

    private GetRelationshipUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new GetRelationshipUseCase(
                relationships, profiles, checkers, RelationshipUseCaseFixture.VALIDATOR);
    }

    @Test
    @DisplayName("MASTER vê type e o par oculto")
    void masterSeesHiddenPair() {
        final var hidden = new Relationship(
                RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET, Relationship.Type.BLOCKED, true);
        found(hidden, RelationshipUseCaseFixture.OTHER, Profile.Type.MASTER);
        verified();

        final var view = useCase.execute(query(null, RelationshipUseCaseFixture.OTHER));

        assertThat(view).isPresent();
        assertThat(view.orElseThrow().master()).isTrue();
        assertThat(view.orElseThrow().relationship().hide()).isTrue();
    }

    @Test
    @DisplayName("extremo vê PENDING")
    void endpointSeesPending() {
        found(RelationshipUseCaseFixture.pending(), RelationshipUseCaseFixture.TARGET, Profile.Type.WRITER);
        verified();

        final var view = useCase.execute(query(Relationship.Type.PENDING, RelationshipUseCaseFixture.TARGET));

        assertThat(view).isPresent();
        assertThat(view.orElseThrow().master()).isFalse();
    }

    @Test
    @DisplayName("terceiro vê ACCEPTED")
    void thirdPartySeesAccepted() {
        final var accepted = Relationship.create(
                RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET, Relationship.Type.ACCEPTED);
        found(accepted, RelationshipUseCaseFixture.OTHER, Profile.Type.WRITER);
        verified();

        assertThat(useCase.execute(query(null, RelationshipUseCaseFixture.OTHER))).isPresent();
    }

    @Test
    @DisplayName("par ausente devolve vazio sem consultar o viewer")
    void missingPairIsEmpty() {
        when(relationships.findByPair(any(), any())).thenReturn(Optional.empty());

        assertThat(useCase.execute(query(null, RelationshipUseCaseFixture.ORIGIN))).isEmpty();
        verify(profiles, never()).findById(any());
    }

    @Test
    @DisplayName("type diferente do vigente equivale a ausente")
    void differentTypeIsEmpty() {
        when(relationships.findByPair(any(), any())).thenReturn(Optional.of(RelationshipUseCaseFixture.pending()));

        assertThat(useCase.execute(query(Relationship.Type.ACCEPTED, RelationshipUseCaseFixture.ORIGIN))).isEmpty();
        verify(profiles, never()).findById(any());
    }

    @Test
    @DisplayName("parte bloqueada e hide verdadeiro devolvem vazio")
    void blockedAndHiddenAreEmpty() {
        final var blocked = Relationship.create(
                RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET, Relationship.Type.BLOCKED);
        found(blocked, RelationshipUseCaseFixture.TARGET, Profile.Type.WRITER);
        verified();
        assertThat(useCase.execute(query(null, RelationshipUseCaseFixture.TARGET))).isEmpty();

        final var hidden = new Relationship(
                RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET, Relationship.Type.PENDING, true);
        found(hidden, RelationshipUseCaseFixture.ORIGIN, Profile.Type.WRITER);
        verified();
        assertThat(useCase.execute(query(null, RelationshipUseCaseFixture.ORIGIN))).isEmpty();
    }

    @Test
    @DisplayName("terceiro não vê PENDING")
    void thirdPartyDoesNotSeePending() {
        found(RelationshipUseCaseFixture.pending(), RelationshipUseCaseFixture.OTHER, Profile.Type.WRITER);
        verified();

        assertThat(useCase.execute(query(null, RelationshipUseCaseFixture.OTHER))).isEmpty();
    }

    @Test
    @DisplayName("MASTER encontra VERIFY_EMAIL")
    void masterUnverifiedIsBadRequest() {
        found(RelationshipUseCaseFixture.pending(), RelationshipUseCaseFixture.OTHER, Profile.Type.MASTER);
        when(checkers.findByProfileIdAndType(RelationshipUseCaseFixture.ORIGIN, Checker.Type.VERIFY_EMAIL))
                .thenReturn(Optional.of(Checker.create(
                        RelationshipUseCaseFixture.ORIGIN, Checker.Type.VERIFY_EMAIL)));
        when(checkers.findByProfileIdAndType(RelationshipUseCaseFixture.TARGET, Checker.Type.VERIFY_EMAIL))
                .thenReturn(Optional.of(Checker.create(
                        RelationshipUseCaseFixture.TARGET, Checker.Type.VERIFY_EMAIL)));

        final var thrown = catchThrowable(() -> useCase.execute(query(null, RelationshipUseCaseFixture.OTHER)));

        assertThat(thrown).isInstanceOf(UnverifiedRelationshipException.class);
        assertThat(((UnverifiedRelationshipException) thrown).content()).containsOnlyKeys("originId", "targetId");
    }

    @Test
    @DisplayName("quem não é MASTER recebe 404 quando há VERIFY_EMAIL")
    void nonMasterUnverifiedIsNotFound() {
        found(RelationshipUseCaseFixture.pending(), RelationshipUseCaseFixture.TARGET, Profile.Type.WRITER);
        when(checkers.findByProfileIdAndType(any(UUID.class), any()))
                .thenReturn(Optional.of(Checker.create(
                        RelationshipUseCaseFixture.ORIGIN, Checker.Type.VERIFY_EMAIL)));

        final var thrown = catchThrowable(() -> useCase.execute(query(null, RelationshipUseCaseFixture.TARGET)));

        assertThat(thrown).isInstanceOf(RelationshipNotFoundException.class);
    }

    @Test
    @DisplayName("id nulo responde 400 antes do repositório")
    void nullIdDoesNotCallRepository() {
        final var thrown = catchThrowable(() -> useCase.execute(new GetRelationshipQuery(
                null, RelationshipUseCaseFixture.TARGET, null, RelationshipUseCaseFixture.ORIGIN)));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        verify(relationships, never()).findByPair(any(), any());
    }

    private void found(final Relationship relationship, final UUID viewerId, final Profile.Type type) {
        when(relationships.findByPair(relationship.originId(), relationship.targetId()))
                .thenReturn(Optional.of(relationship));
        when(profiles.findById(viewerId))
                .thenReturn(Optional.of(RelationshipUseCaseFixture.profile(viewerId, type)));
    }

    private void verified() {
        when(checkers.findByProfileIdAndType(any(UUID.class), any())).thenReturn(Optional.empty());
    }

    private static GetRelationshipQuery query(final Relationship.Type type, final UUID viewerId) {
        return new GetRelationshipQuery(
                RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET, type, viewerId);
    }

}
