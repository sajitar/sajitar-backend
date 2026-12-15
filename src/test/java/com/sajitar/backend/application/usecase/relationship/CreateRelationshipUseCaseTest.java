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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.sajitar.backend.application.command.PatchValue;
import com.sajitar.backend.domain.exception.DuplicateRelationshipException;
import com.sajitar.backend.domain.exception.ForbiddenRelationshipBlockException;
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
@DisplayName("CreateRelationshipUseCase")
class CreateRelationshipUseCaseTest {

    @Mock
    private RelationshipRepository relationships;

    @Mock
    private ProfileRepository profiles;

    @Mock
    private CheckerRepository checkers;

    private CreateRelationshipUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new CreateRelationshipUseCase(
                relationships, profiles, checkers, RelationshipUseCaseFixture.VALIDATOR);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = { "PENDING", "ACCEPTED", "FRIEND", "" })
    @DisplayName("Valor ausente ou diferente de BLOCKED grava PENDING com hide falso")
    void storesPendingWhenTypeIsNotBlocked(final String raw) {
        final var type = raw == null ? null : PatchValue.of(raw);
        stubVerifiedWriterPair();
        when(relationships.findByPair(RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET))
                .thenReturn(Optional.empty());
        when(relationships.save(any(Relationship.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var saved = useCase.execute(
                RelationshipUseCaseFixture.create(RelationshipUseCaseFixture.TARGET, type),
                RelationshipUseCaseFixture.ORIGIN);

        assertThat(saved.master()).isFalse();
        assertThat(saved.relationship().type()).isEqualTo(Relationship.Type.PENDING);
        assertThat(saved.relationship().hide()).isFalse();
        assertThat(saved.relationship().originId()).isEqualTo(RelationshipUseCaseFixture.ORIGIN);
    }

    @Test
    @DisplayName("BLOCKED grava BLOCKED")
    void storesBlocked() {
        stubVerifiedWriterPair();
        when(relationships.findByPair(RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET))
                .thenReturn(Optional.empty());
        when(relationships.save(any(Relationship.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var saved = useCase.execute(
                RelationshipUseCaseFixture.create(RelationshipUseCaseFixture.TARGET, PatchValue.of("BLOCKED")),
                RelationshipUseCaseFixture.ORIGIN);

        assertThat(saved.relationship().type()).isEqualTo(Relationship.Type.BLOCKED);
        assertThat(saved.relationship().hide()).isFalse();
    }

    @Test
    @DisplayName("MASTER que cria recebe master verdadeiro")
    void masterCallerIsMarked() {
        when(profiles.findById(RelationshipUseCaseFixture.ORIGIN))
                .thenReturn(Optional.of(RelationshipUseCaseFixture.profile(
                        RelationshipUseCaseFixture.ORIGIN, Profile.Type.MASTER)));
        when(profiles.findById(RelationshipUseCaseFixture.TARGET))
                .thenReturn(Optional.of(RelationshipUseCaseFixture.profile(
                        RelationshipUseCaseFixture.TARGET, Profile.Type.WRITER)));
        verified();
        when(relationships.findByPair(RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET))
                .thenReturn(Optional.empty());
        when(relationships.save(any(Relationship.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var saved = useCase.execute(
                RelationshipUseCaseFixture.create(RelationshipUseCaseFixture.TARGET, PatchValue.absent()),
                RelationshipUseCaseFixture.ORIGIN);

        assertThat(saved.master()).isTrue();
    }

    @Test
    @DisplayName("PENDING contra MASTER grava o par")
    void pendingAgainstMasterIsStored() {
        when(profiles.findById(RelationshipUseCaseFixture.ORIGIN))
                .thenReturn(Optional.of(RelationshipUseCaseFixture.profile(
                        RelationshipUseCaseFixture.ORIGIN, Profile.Type.WRITER)));
        when(profiles.findById(RelationshipUseCaseFixture.TARGET))
                .thenReturn(Optional.of(RelationshipUseCaseFixture.profile(
                        RelationshipUseCaseFixture.TARGET, Profile.Type.MASTER)));
        verified();
        when(relationships.findByPair(RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET))
                .thenReturn(Optional.empty());
        when(relationships.save(any(Relationship.class))).thenAnswer(invocation -> invocation.getArgument(0));

        final var saved = useCase.execute(
                RelationshipUseCaseFixture.create(RelationshipUseCaseFixture.TARGET, PatchValue.of("PENDING")),
                RelationshipUseCaseFixture.ORIGIN);

        assertThat(saved.relationship().type()).isEqualTo(Relationship.Type.PENDING);
    }

    @Test
    @DisplayName("type nulo responde 400 antes do repositório")
    void nullTypeDoesNotCallRepository() {
        final var thrown = catchThrowable(() -> useCase.execute(
                RelationshipUseCaseFixture.create(RelationshipUseCaseFixture.TARGET, PatchValue.of(null)),
                RelationshipUseCaseFixture.ORIGIN));

        assertThat(thrown).isInstanceOf(InvalidRelationshipTypeException.class);
        verify(profiles, never()).findById(any());
        verify(relationships, never()).save(any());
    }

    @Test
    @DisplayName("targetId nulo responde 400 antes do repositório")
    void nullTargetDoesNotCallRepository() {
        final var thrown = catchThrowable(() -> useCase.execute(
                RelationshipUseCaseFixture.create(null, PatchValue.absent()),
                RelationshipUseCaseFixture.ORIGIN));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        verify(profiles, never()).findById(any());
    }

    @Test
    @DisplayName("viewer nulo responde 400 antes do repositório")
    void nullViewerDoesNotCallRepository() {
        final var thrown = catchThrowable(() -> useCase.execute(
                RelationshipUseCaseFixture.create(RelationshipUseCaseFixture.TARGET, PatchValue.absent()),
                null));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        verify(profiles, never()).findById(any());
    }

    @Test
    @DisplayName("targetId igual à sessão responde 400 {targetId}")
    void sameTargetIsRejected() {
        final var thrown = catchThrowable(() -> useCase.execute(
                RelationshipUseCaseFixture.create(RelationshipUseCaseFixture.ORIGIN, PatchValue.of("BLOCKED")),
                RelationshipUseCaseFixture.ORIGIN));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        assertThat(((ConstraintViolationException) thrown).getConstraintViolations())
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsExactly("targetId");
        verify(profiles, never()).findById(any());
    }

    @Test
    @DisplayName("sessão READER responde 403 {originId} antes do alvo")
    void readerSessionIsForbidden() {
        when(profiles.findById(RelationshipUseCaseFixture.ORIGIN))
                .thenReturn(Optional.of(RelationshipUseCaseFixture.profile(
                        RelationshipUseCaseFixture.ORIGIN, Profile.Type.READER)));

        final var thrown = catchThrowable(() -> useCase.execute(
                RelationshipUseCaseFixture.create(RelationshipUseCaseFixture.TARGET, PatchValue.of("BLOCKED")),
                RelationshipUseCaseFixture.ORIGIN));

        assertThat(thrown).isInstanceOf(ForbiddenRelationshipException.class);
        assertThat(((ForbiddenRelationshipException) thrown).content()).containsOnlyKeys("originId");
        verify(profiles, never()).findById(RelationshipUseCaseFixture.TARGET);
    }

    @Test
    @DisplayName("sessão ausente responde 404")
    void missingViewerIsNotFound() {
        when(profiles.findById(RelationshipUseCaseFixture.ORIGIN)).thenReturn(Optional.empty());

        final var thrown = catchThrowable(() -> useCase.execute(
                RelationshipUseCaseFixture.create(RelationshipUseCaseFixture.TARGET, PatchValue.absent()),
                RelationshipUseCaseFixture.ORIGIN));

        assertThat(thrown).isInstanceOf(RelationshipNotFoundException.class);
        verify(profiles, never()).findById(RelationshipUseCaseFixture.TARGET);
    }

    @Test
    @DisplayName("alvo ausente responde 404")
    void missingTargetIsNotFound() {
        when(profiles.findById(RelationshipUseCaseFixture.ORIGIN))
                .thenReturn(Optional.of(RelationshipUseCaseFixture.profile(
                        RelationshipUseCaseFixture.ORIGIN, Profile.Type.WRITER)));
        when(profiles.findById(RelationshipUseCaseFixture.TARGET)).thenReturn(Optional.empty());

        final var thrown = catchThrowable(() -> useCase.execute(
                RelationshipUseCaseFixture.create(RelationshipUseCaseFixture.TARGET, PatchValue.absent()),
                RelationshipUseCaseFixture.ORIGIN));

        assertThat(thrown).isInstanceOf(RelationshipNotFoundException.class);
        verify(relationships, never()).save(any());
        verify(checkers, never()).findByProfileIdAndType(any(), any());
    }

    @Test
    @DisplayName("MASTER encontra VERIFY_EMAIL na origem")
    void masterOriginUnverifiedIsBadRequest() {
        stubProfiles(Profile.Type.MASTER, Profile.Type.WRITER);
        unverified(RelationshipUseCaseFixture.ORIGIN, false);

        final var thrown = catchThrowable(() -> useCase.execute(
                RelationshipUseCaseFixture.create(RelationshipUseCaseFixture.TARGET, PatchValue.absent()),
                RelationshipUseCaseFixture.ORIGIN));

        assertThat(thrown).isInstanceOf(UnverifiedRelationshipException.class);
        assertThat(((UnverifiedRelationshipException) thrown).content()).containsOnlyKeys("originId");
    }

    @Test
    @DisplayName("MASTER encontra VERIFY_EMAIL no alvo")
    void masterTargetUnverifiedIsBadRequest() {
        when(profiles.findById(RelationshipUseCaseFixture.ORIGIN))
                .thenReturn(Optional.of(RelationshipUseCaseFixture.profile(
                        RelationshipUseCaseFixture.ORIGIN, Profile.Type.MASTER)));
        when(profiles.findById(RelationshipUseCaseFixture.TARGET))
                .thenReturn(Optional.of(RelationshipUseCaseFixture.profile(
                        RelationshipUseCaseFixture.TARGET, Profile.Type.WRITER)));
        unverified(false, RelationshipUseCaseFixture.TARGET);

        final var thrown = catchThrowable(() -> useCase.execute(
                RelationshipUseCaseFixture.create(RelationshipUseCaseFixture.TARGET, PatchValue.absent()),
                RelationshipUseCaseFixture.ORIGIN));

        assertThat(((UnverifiedRelationshipException) thrown).content()).containsOnlyKeys("targetId");
    }

    @Test
    @DisplayName("MASTER encontra VERIFY_EMAIL nos dois extremos")
    void masterBothUnverifiedNamesBothFields() {
        when(profiles.findById(RelationshipUseCaseFixture.ORIGIN))
                .thenReturn(Optional.of(RelationshipUseCaseFixture.profile(
                        RelationshipUseCaseFixture.ORIGIN, Profile.Type.MASTER)));
        when(profiles.findById(RelationshipUseCaseFixture.TARGET))
                .thenReturn(Optional.of(RelationshipUseCaseFixture.profile(
                        RelationshipUseCaseFixture.TARGET, Profile.Type.WRITER)));
        unverified(RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET);

        final var thrown = catchThrowable(() -> useCase.execute(
                RelationshipUseCaseFixture.create(RelationshipUseCaseFixture.TARGET, PatchValue.absent()),
                RelationshipUseCaseFixture.ORIGIN));

        assertThat(((UnverifiedRelationshipException) thrown).content()).containsOnlyKeys("originId", "targetId");
    }

    @Test
    @DisplayName("quem não é MASTER recebe 404 quando há VERIFY_EMAIL")
    void nonMasterUnverifiedIsNotFound() {
        stubVerifiedWriterPair();
        unverified(RelationshipUseCaseFixture.TARGET, false);

        final var thrown = catchThrowable(() -> useCase.execute(
                RelationshipUseCaseFixture.create(RelationshipUseCaseFixture.TARGET, PatchValue.absent()),
                RelationshipUseCaseFixture.ORIGIN));

        assertThat(thrown).isInstanceOf(RelationshipNotFoundException.class);
        verify(relationships, never()).save(any());
    }

    @Test
    @DisplayName("alvo READER para quem não é MASTER responde 404")
    void readerTargetIsNotFoundForNonMaster() {
        when(profiles.findById(RelationshipUseCaseFixture.ORIGIN))
                .thenReturn(Optional.of(RelationshipUseCaseFixture.profile(
                        RelationshipUseCaseFixture.ORIGIN, Profile.Type.WRITER)));
        when(profiles.findById(RelationshipUseCaseFixture.TARGET))
                .thenReturn(Optional.of(RelationshipUseCaseFixture.profile(
                        RelationshipUseCaseFixture.TARGET, Profile.Type.READER)));
        verified();

        final var thrown = catchThrowable(() -> useCase.execute(
                RelationshipUseCaseFixture.create(RelationshipUseCaseFixture.TARGET, PatchValue.absent()),
                RelationshipUseCaseFixture.ORIGIN));

        assertThat(thrown).isInstanceOf(RelationshipNotFoundException.class);
        verify(relationships, never()).findByPair(any(), any());
    }

    @Test
    @DisplayName("alvo READER para o MASTER responde 400 {targetId}")
    void readerTargetIsBadRequestForMaster() {
        when(profiles.findById(RelationshipUseCaseFixture.ORIGIN))
                .thenReturn(Optional.of(RelationshipUseCaseFixture.profile(
                        RelationshipUseCaseFixture.ORIGIN, Profile.Type.MASTER)));
        when(profiles.findById(RelationshipUseCaseFixture.TARGET))
                .thenReturn(Optional.of(RelationshipUseCaseFixture.profile(
                        RelationshipUseCaseFixture.TARGET, Profile.Type.READER)));
        verified();

        final var thrown = catchThrowable(() -> useCase.execute(
                RelationshipUseCaseFixture.create(RelationshipUseCaseFixture.TARGET, PatchValue.absent()),
                RelationshipUseCaseFixture.ORIGIN));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        assertThat(((ConstraintViolationException) thrown).getConstraintViolations())
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsExactly("targetId");
    }

    @Test
    @DisplayName("BLOCKED contra MASTER responde 403 {targetId}")
    void blockedMasterIsForbidden() {
        when(profiles.findById(RelationshipUseCaseFixture.ORIGIN))
                .thenReturn(Optional.of(RelationshipUseCaseFixture.profile(
                        RelationshipUseCaseFixture.ORIGIN, Profile.Type.WRITER)));
        when(profiles.findById(RelationshipUseCaseFixture.TARGET))
                .thenReturn(Optional.of(RelationshipUseCaseFixture.profile(
                        RelationshipUseCaseFixture.TARGET, Profile.Type.MASTER)));
        verified();

        final var thrown = catchThrowable(() -> useCase.execute(
                RelationshipUseCaseFixture.create(RelationshipUseCaseFixture.TARGET, PatchValue.of("BLOCKED")),
                RelationshipUseCaseFixture.ORIGIN));

        assertThat(thrown).isInstanceOf(ForbiddenRelationshipBlockException.class);
        assertThat(((ForbiddenRelationshipBlockException) thrown).content()).containsOnlyKeys("targetId");
        verify(relationships, never()).findByPair(any(), any());
    }

    @Test
    @DisplayName("par já existente responde 409")
    void duplicateIsConflict() {
        stubVerifiedWriterPair();
        when(relationships.findByPair(RelationshipUseCaseFixture.ORIGIN, RelationshipUseCaseFixture.TARGET))
                .thenReturn(Optional.of(RelationshipUseCaseFixture.pending()));

        final var thrown = catchThrowable(() -> useCase.execute(
                RelationshipUseCaseFixture.create(RelationshipUseCaseFixture.TARGET, PatchValue.absent()),
                RelationshipUseCaseFixture.ORIGIN));

        assertThat(thrown).isInstanceOf(DuplicateRelationshipException.class);
        verify(relationships, never()).save(any());
    }

    private void stubVerifiedWriterPair() {
        stubProfiles(Profile.Type.WRITER, Profile.Type.WRITER);
        verified();
    }

    private void stubProfiles(final Profile.Type origin, final Profile.Type target) {
        when(profiles.findById(RelationshipUseCaseFixture.ORIGIN))
                .thenReturn(Optional.of(RelationshipUseCaseFixture.profile(RelationshipUseCaseFixture.ORIGIN, origin)));
        when(profiles.findById(RelationshipUseCaseFixture.TARGET))
                .thenReturn(Optional.of(RelationshipUseCaseFixture.profile(RelationshipUseCaseFixture.TARGET, target)));
    }

    private void verified() {
        when(checkers.findByProfileIdAndType(any(UUID.class), any())).thenReturn(Optional.empty());
    }

    private void unverified(final Object origin, final Object target) {
        when(checkers.findByProfileIdAndType(RelationshipUseCaseFixture.ORIGIN, Checker.Type.VERIFY_EMAIL))
                .thenReturn(origin instanceof UUID id
                        ? Optional.of(Checker.create(id, Checker.Type.VERIFY_EMAIL))
                        : Optional.empty());
        when(checkers.findByProfileIdAndType(RelationshipUseCaseFixture.TARGET, Checker.Type.VERIFY_EMAIL))
                .thenReturn(target instanceof UUID id
                        ? Optional.of(Checker.create(id, Checker.Type.VERIFY_EMAIL))
                        : Optional.empty());
    }

}
