package com.sajitar.backend.application.usecase.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.sajitar.backend.application.query.profile.ListRelatedProfilesQuery;
import com.sajitar.backend.application.query.profile.NickCursor;
import com.sajitar.backend.application.query.profile.ProfileCursor;
import com.sajitar.backend.domain.exception.ForbiddenProfileTypeException;
import com.sajitar.backend.domain.exception.InvalidProfileSearchException;
import com.sajitar.backend.domain.exception.ProfileNotFoundException;
import com.sajitar.backend.domain.model.checker.Checker;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.model.relationship.Relationship;
import com.sajitar.backend.domain.port.checker.CheckerRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.profile.RelatedProfilePageCriteria;
import com.sajitar.backend.domain.port.relationship.RelationshipRepository;
import com.sajitar.backend.domain.validation.Limit;
import com.sajitar.backend.domain.validation.profile.Birthday;

import jakarta.validation.ConstraintViolationException;

@ExtendWith(MockitoExtension.class)
@DisplayName("ListRelatedProfilesUseCase")
class ListRelatedProfilesUseCaseTest {

    private static final UUID VIEWER = UUID.fromString("550e8400-e29b-41d4-a716-446655440099");

    private static final UUID CONTEXT = UUID.fromString("550e8400-e29b-41d4-a716-446655440088");

    private static final UUID FIRST_ID = UUID.fromString("550e8400-e29b-41d4-a716-446655440001");

    private static final UUID LAST_ID = UUID.fromString("550e8400-e29b-41d4-a716-446655440002");

    @Mock
    private ProfileRepository profiles;

    @Mock
    private CheckerRepository checkers;

    @Mock
    private RelationshipRepository relationships;

    private ListRelatedProfilesUseCase useCase;

    @BeforeAll
    static void configureValidation() {
        Birthday.BirthdayValidator.configure(18);
        Limit.LimitValidator.configure(100);
    }

    @BeforeEach
    void setUp() {
        useCase = new ListRelatedProfilesUseCase(profiles, checkers, relationships, ProfileUseCaseFixture.VALIDATOR);
    }

    @Test
    @DisplayName("Primeira página de origem conta só following")
    void firstOriginPageCountsOnlyFollowing() {
        stubWriterViewer();
        stubVisibleWriterContext();
        final var first = profile(FIRST_ID, "Ana Dias", "ana");
        final var last = profile(LAST_ID, "Bia Costa", "bia");
        when(profiles.findRelatedPage(any(RelatedProfilePageCriteria.class))).thenReturn(List.of(first, last));
        when(profiles.countRelatedAfterCursor(any(RelatedProfilePageCriteria.class))).thenReturn(3L);

        final var page = useCase.execute(query(true, 10, false, null, null, null, null, null, null, null));

        assertThat(page.content()).containsExactly(first, last);
        assertThat(page.precedingElements()).isZero();
        assertThat(page.followingElements()).isEqualTo(3L);
        assertThat(page.reverse()).isFalse();
        final var listed = ArgumentCaptor.forClass(RelatedProfilePageCriteria.class);
        verify(profiles).findRelatedPage(listed.capture());
        final var criteria = listed.getValue();
        assertThat(criteria.contextId()).isEqualTo(CONTEXT);
        assertThat(criteria.contextAsOrigin()).isTrue();
        assertThat(criteria.relationshipType()).isNull();
        assertThat(criteria.profileType()).isNull();
        assertThat(criteria.nameContains()).isNull();
        assertThat(criteria.nickContains()).isNull();
        assertThat(criteria.exact()).isFalse();
        assertThat(criteria.lastSeenName()).isNull();
        assertThat(criteria.lastSeenNick()).isNull();
        assertThat(criteria.lastSeenId()).isNull();
        assertThat(criteria.includeUnverified()).isFalse();
        assertThat(criteria.includeReaders()).isFalse();
        assertThat(criteria.viewerProfileId()).isEqualTo(VIEWER);
        verify(profiles).countRelatedAfterCursor(any(RelatedProfilePageCriteria.class));
    }

    @Test
    @DisplayName("Continuação por nome calcula preceding e following")
    void nameContinuationCountsBothSides() {
        stubWriterViewer();
        stubVisibleWriterContext();
        final var first = profile(FIRST_ID, "Ana Dias", "ana");
        final var last = profile(LAST_ID, "Bia Costa", "bia");
        when(profiles.findRelatedPage(any(RelatedProfilePageCriteria.class))).thenReturn(List.of(first, last));
        when(profiles.countRelatedAfterCursor(any(RelatedProfilePageCriteria.class))).thenReturn(4L, 7L);

        final var page = useCase.execute(query(
                false,
                10,
                false,
                "Silva",
                null,
                null,
                null,
                Relationship.Type.ACCEPTED,
                new ProfileCursor(first.name(), first.id()),
                null));

        assertThat(page.followingElements()).isEqualTo(4L);
        assertThat(page.precedingElements()).isEqualTo(7L);
        final var listed = ArgumentCaptor.forClass(RelatedProfilePageCriteria.class);
        verify(profiles).findRelatedPage(listed.capture());
        assertThat(listed.getValue().contextAsOrigin()).isFalse();
        assertThat(listed.getValue().nameContains()).isEqualTo("Silva");
        assertThat(listed.getValue().lastSeenName()).isEqualTo(first.name());
        assertThat(listed.getValue().lastSeenId()).isEqualTo(first.id());
        assertThat(listed.getValue().relationshipType()).isEqualTo(Relationship.Type.ACCEPTED);
        verify(profiles, times(2)).countRelatedAfterCursor(any(RelatedProfilePageCriteria.class));
    }

    @Test
    @DisplayName("nome em branco não filtra e nick em branco não filtra")
    void blankNameAndNickAreNotFilters() {
        stubWriterViewer();
        stubVisibleWriterContext();
        when(profiles.findRelatedPage(any(RelatedProfilePageCriteria.class))).thenReturn(List.of());

        final var page = useCase.execute(query(true, 10, true, "   ", "   ", false, null, null, null, null));

        assertThat(page.isEmpty()).isTrue();
        assertThat(page.reverse()).isTrue();
        final var listed = ArgumentCaptor.forClass(RelatedProfilePageCriteria.class);
        verify(profiles).findRelatedPage(listed.capture());
        assertThat(listed.getValue().nameContains()).isNull();
        assertThat(listed.getValue().nickContains()).isNull();
        assertThat(listed.getValue().exact()).isFalse();
        verify(profiles, never()).countRelatedAfterCursor(any());
    }

    @Test
    @DisplayName("continuação por nome no sentido inverso inverte o cursor precedente")
    void nameContinuationReverseNegatesCursorDirection() {
        stubWriterViewer();
        stubVisibleWriterContext();
        final var first = profile(FIRST_ID, "Ana Dias", "ana");
        final var last = profile(LAST_ID, "Bia Costa", "bia");
        when(profiles.findRelatedPage(any(RelatedProfilePageCriteria.class))).thenReturn(List.of(first, last));
        when(profiles.countRelatedAfterCursor(any(RelatedProfilePageCriteria.class))).thenReturn(1L, 2L);

        final var page = useCase.execute(query(
                true,
                10,
                true,
                "Silva",
                null,
                null,
                null,
                null,
                new ProfileCursor(first.name(), first.id()),
                null));

        assertThat(page.reverse()).isTrue();
        assertThat(page.precedingElements()).isEqualTo(2L);
        final var counts = ArgumentCaptor.forClass(RelatedProfilePageCriteria.class);
        verify(profiles, times(2)).countRelatedAfterCursor(counts.capture());
        assertThat(counts.getAllValues().get(0).reverse()).isTrue();
        assertThat(counts.getAllValues().get(1).reverse()).isFalse();
    }

    @Test
    @DisplayName("continuação por nick no sentido inverso inverte o cursor precedente")
    void nickContinuationReverseNegatesCursorDirection() {
        stubWriterViewer();
        stubVisibleWriterContext();
        final var first = profile(FIRST_ID, "Ana Dias", "ana.bia");
        final var last = profile(LAST_ID, "Bia Costa", "zara.ana");
        when(profiles.findRelatedPage(any(RelatedProfilePageCriteria.class))).thenReturn(List.of(first, last));
        when(profiles.countRelatedAfterCursor(any(RelatedProfilePageCriteria.class))).thenReturn(1L, 2L);

        final var page = useCase.execute(query(
                true,
                10,
                true,
                null,
                "a",
                null,
                null,
                null,
                null,
                new NickCursor(first.nick(), first.id())));

        assertThat(page.reverse()).isTrue();
        assertThat(page.precedingElements()).isEqualTo(2L);
        final var counts = ArgumentCaptor.forClass(RelatedProfilePageCriteria.class);
        verify(profiles, times(2)).countRelatedAfterCursor(counts.capture());
        assertThat(counts.getAllValues().get(0).reverse()).isTrue();
        assertThat(counts.getAllValues().get(1).reverse()).isFalse();
    }

    @Test
    @DisplayName("busca por nick sem cursor deixa preceding em zero")
    void nickPageWithoutCursorCountsOnlyFollowing() {
        stubWriterViewer();
        stubVisibleWriterContext();
        final var only = profile(FIRST_ID, "Ana Dias", "ana.bia");
        when(profiles.findRelatedPage(any(RelatedProfilePageCriteria.class))).thenReturn(List.of(only));
        when(profiles.countRelatedAfterCursor(any(RelatedProfilePageCriteria.class))).thenReturn(2L);

        final var page = useCase.execute(query(true, 10, true, null, "ana", false, null, null, null, null));

        assertThat(page.precedingElements()).isZero();
        assertThat(page.followingElements()).isEqualTo(2L);
        assertThat(page.reverse()).isTrue();
        final var listed = ArgumentCaptor.forClass(RelatedProfilePageCriteria.class);
        verify(profiles).findRelatedPage(listed.capture());
        assertThat(listed.getValue().nickContains()).isEqualTo("ana");
        assertThat(listed.getValue().lastSeenNick()).isNull();
        assertThat(listed.getValue().lastSeenId()).isNull();
    }

    @Test
    @DisplayName("continuação por nick calcula preceding e following")
    void nickContinuationCountsBothSides() {
        stubWriterViewer();
        stubVisibleWriterContext();
        final var first = profile(FIRST_ID, "Ana Dias", "ana.bia");
        final var last = profile(LAST_ID, "Bia Costa", "zara.ana");
        when(profiles.findRelatedPage(any(RelatedProfilePageCriteria.class))).thenReturn(List.of(first, last));
        when(profiles.countRelatedAfterCursor(any(RelatedProfilePageCriteria.class))).thenReturn(1L, 5L);

        final var page = useCase.execute(query(
                true,
                10,
                false,
                null,
                "a",
                null,
                null,
                null,
                null,
                new NickCursor(first.nick(), first.id())));

        assertThat(page.followingElements()).isEqualTo(1L);
        assertThat(page.precedingElements()).isEqualTo(5L);
        final var listed = ArgumentCaptor.forClass(RelatedProfilePageCriteria.class);
        verify(profiles).findRelatedPage(listed.capture());
        assertThat(listed.getValue().lastSeenNick()).isEqualTo(first.nick());
        assertThat(listed.getValue().lastSeenId()).isEqualTo(first.id());
        assertThat(listed.getValue().lastSeenName()).isNull();
        verify(profiles, times(2)).countRelatedAfterCursor(any(RelatedProfilePageCriteria.class));
    }

    @Test
    @DisplayName("busca exata devolve um resumo e ignora o cursor")
    void exactSearchReturnsSingleSummary() {
        stubMasterViewer();
        when(profiles.findById(CONTEXT)).thenReturn(Optional.of(profile(CONTEXT, "Contexto", "contexto")));
        final var found = profile(FIRST_ID, "Ana Dias", "ana");
        when(profiles.findRelatedPage(any(RelatedProfilePageCriteria.class))).thenReturn(List.of(found));

        final var page = useCase.execute(query(
                true,
                10,
                true,
                null,
                "ana",
                true,
                Profile.Type.WRITER,
                Relationship.Type.PENDING,
                new ProfileCursor("Ana Dias", FIRST_ID),
                null));

        assertThat(page.content()).containsExactly(found);
        assertThat(page.precedingElements()).isZero();
        assertThat(page.followingElements()).isZero();
        assertThat(page.reverse()).isFalse();
        final var listed = ArgumentCaptor.forClass(RelatedProfilePageCriteria.class);
        verify(profiles).findRelatedPage(listed.capture());
        assertThat(listed.getValue().exact()).isTrue();
        assertThat(listed.getValue().nickContains()).isEqualTo("ana");
        assertThat(listed.getValue().lastSeenName()).isNull();
        assertThat(listed.getValue().lastSeenNick()).isNull();
        assertThat(listed.getValue().lastSeenId()).isNull();
        assertThat(listed.getValue().profileType()).isEqualTo(Profile.Type.WRITER);
        assertThat(listed.getValue().relationshipType()).isEqualTo(Relationship.Type.PENDING);
        assertThat(listed.getValue().includeUnverified()).isTrue();
        assertThat(listed.getValue().includeReaders()).isTrue();
        verify(profiles, never()).countRelatedAfterCursor(any());
        verify(relationships, never()).blocks(any(), any());
        verify(checkers, never()).findByProfileIdAndType(any(), any());
    }

    @Test
    @DisplayName("busca exata vazia não conta e reverse fica falso")
    void exactSearchEmptyIsNotReversed() {
        stubWriterViewer();
        stubVisibleWriterContext();
        when(profiles.findRelatedPage(any(RelatedProfilePageCriteria.class))).thenReturn(List.of());

        final var page = useCase.execute(query(true, 10, true, null, "ana", true, null, null, null, null));

        assertThat(page.isEmpty()).isTrue();
        assertThat(page.reverse()).isFalse();
        verify(profiles, never()).countRelatedAfterCursor(any());
    }

    @Test
    @DisplayName("contexto ausente responde 404 e não lista")
    void missingContextDoesNotList() {
        stubWriterViewer();
        when(profiles.findById(CONTEXT)).thenReturn(Optional.empty());

        final var thrown = catchThrowable(() -> useCase.execute(query(true, 10, false, null, null, null, null, null, null, null)));

        assertThat(thrown).isInstanceOf(ProfileNotFoundException.class);
        verify(profiles, never()).findRelatedPage(any());
        verify(relationships, never()).blocks(any(), any());
        verify(checkers, never()).findByProfileIdAndType(any(), any());
    }

    @Test
    @DisplayName("MASTER com contexto ausente responde 404 sem consultar o vínculo")
    void masterMissingContextDoesNotConsultRelationship() {
        stubMasterViewer();
        when(profiles.findById(CONTEXT)).thenReturn(Optional.empty());

        final var thrown = catchThrowable(() -> useCase.execute(query(false, 10, false, null, null, null, null, null, null, null)));

        assertThat(thrown).isInstanceOf(ProfileNotFoundException.class);
        verify(relationships, never()).blocks(any(), any());
        verify(profiles, never()).findRelatedPage(any());
    }

    @Test
    @DisplayName("contexto que bloqueou o caller responde 404")
    void blockedContextDoesNotList() {
        stubWriterViewer();
        when(profiles.findById(CONTEXT)).thenReturn(Optional.of(profile(CONTEXT, "Patricia", "patricia")));
        when(relationships.blocks(CONTEXT, VIEWER)).thenReturn(true);

        final var thrown = catchThrowable(() -> useCase.execute(query(true, 10, false, null, null, null, null, null, null, null)));

        assertThat(thrown).isInstanceOf(ProfileNotFoundException.class);
        verify(checkers, never()).findByProfileIdAndType(any(), any());
        verify(profiles, never()).findRelatedPage(any());
    }

    @Test
    @DisplayName("READER alheio como contexto responde 404")
    void foreignReaderContextDoesNotList() {
        stubWriterViewer();
        when(profiles.findById(CONTEXT)).thenReturn(Optional.of(
                profile(CONTEXT, "Carla", "carla").withType(Profile.Type.READER)));
        when(relationships.blocks(CONTEXT, VIEWER)).thenReturn(false);

        final var thrown = catchThrowable(() -> useCase.execute(query(true, 10, false, null, null, null, null, null, null, null)));

        assertThat(thrown).isInstanceOf(ProfileNotFoundException.class);
        verify(checkers, never()).findByProfileIdAndType(any(), any());
        verify(profiles, never()).findRelatedPage(any());
    }

    @Test
    @DisplayName("o próprio READER vê o próprio contexto")
    void ownReaderContextLists() {
        when(profiles.findById(VIEWER)).thenReturn(Optional.of(
                profile(VIEWER, "Carla", "carla").withType(Profile.Type.READER)));
        when(relationships.blocks(VIEWER, VIEWER)).thenReturn(false);
        when(checkers.findByProfileIdAndType(VIEWER, Checker.Type.VERIFY_EMAIL)).thenReturn(Optional.empty());
        when(profiles.findRelatedPage(any(RelatedProfilePageCriteria.class))).thenReturn(List.of());

        final var page = useCase.execute(selfQuery());

        assertThat(page.isEmpty()).isTrue();
        verify(profiles).findRelatedPage(any(RelatedProfilePageCriteria.class));
    }

    @Test
    @DisplayName("contexto com VERIFY_EMAIL responde 404 para quem não é MASTER")
    void unverifiedContextDoesNotList() {
        stubWriterViewer();
        when(profiles.findById(CONTEXT)).thenReturn(Optional.of(profile(CONTEXT, "Sofia", "sofia")));
        when(relationships.blocks(CONTEXT, VIEWER)).thenReturn(false);
        when(checkers.findByProfileIdAndType(CONTEXT, Checker.Type.VERIFY_EMAIL))
                .thenReturn(Optional.of(Checker.create(CONTEXT, Checker.Type.VERIFY_EMAIL)));

        final var thrown = catchThrowable(() -> useCase.execute(query(true, 10, false, null, null, null, null, null, null, null)));

        assertThat(thrown).isInstanceOf(ProfileNotFoundException.class);
        verify(profiles, never()).findRelatedPage(any());
    }

    @Test
    @DisplayName("o próprio perfil com VERIFY_EMAIL responde 404 para quem não é MASTER")
    void ownUnverifiedContextDoesNotList() {
        when(profiles.findById(VIEWER)).thenReturn(Optional.of(profile(VIEWER, "Natalia", "natalia")));
        when(relationships.blocks(VIEWER, VIEWER)).thenReturn(false);
        when(checkers.findByProfileIdAndType(VIEWER, Checker.Type.VERIFY_EMAIL))
                .thenReturn(Optional.of(Checker.create(VIEWER, Checker.Type.VERIFY_EMAIL)));

        final var thrown = catchThrowable(() -> useCase.execute(selfQuery()));

        assertThat(thrown).isInstanceOf(ProfileNotFoundException.class);
        verify(profiles, never()).findRelatedPage(any());
    }

    @Test
    @DisplayName("MASTER lista o contexto READER sem consultar checker nem bloqueio")
    void masterListsReaderContext() {
        stubMasterViewer();
        when(profiles.findById(CONTEXT)).thenReturn(Optional.of(
                profile(CONTEXT, "Carla", "carla").withType(Profile.Type.READER)));
        when(profiles.findRelatedPage(any(RelatedProfilePageCriteria.class))).thenReturn(List.of());

        final var page = useCase.execute(query(
                true, 10, false, null, null, null, Profile.Type.READER, null, null, null));

        assertThat(page.isEmpty()).isTrue();
        final var listed = ArgumentCaptor.forClass(RelatedProfilePageCriteria.class);
        verify(profiles).findRelatedPage(listed.capture());
        assertThat(listed.getValue().profileType()).isEqualTo(Profile.Type.READER);
        assertThat(listed.getValue().includeReaders()).isTrue();
        assertThat(listed.getValue().includeUnverified()).isTrue();
        verify(relationships, never()).blocks(any(), any());
        verify(checkers, never()).findByProfileIdAndType(any(), any());
    }

    @Test
    @DisplayName("viewer ausente conta como não-MASTER e ainda lista contexto visível")
    void missingViewerIsNotMaster() {
        when(profiles.findById(VIEWER)).thenReturn(Optional.empty());
        stubVisibleWriterContext();
        when(profiles.findRelatedPage(any(RelatedProfilePageCriteria.class))).thenReturn(List.of());

        final var page = useCase.execute(query(true, 10, false, null, null, null, null, null, null, null));

        assertThat(page.isEmpty()).isTrue();
        final var listed = ArgumentCaptor.forClass(RelatedProfilePageCriteria.class);
        verify(profiles).findRelatedPage(listed.capture());
        assertThat(listed.getValue().includeReaders()).isFalse();
    }

    @Test
    @DisplayName("profileType sem MASTER responde 403 e não lê a página")
    void profileTypeWithoutMasterDoesNotList() {
        stubWriterViewer();

        final var thrown = catchThrowable(() -> useCase.execute(query(
                true, 10, false, null, null, null, Profile.Type.WRITER, null, null, null)));

        assertThat(thrown).isInstanceOf(ForbiddenProfileTypeException.class);
        assertThat(((ForbiddenProfileTypeException) thrown).content())
                .containsEntry("profileType", List.of(ForbiddenProfileTypeException.MESSAGE_KEY));
        verify(profiles, never()).findById(CONTEXT);
        verify(profiles, never()).findRelatedPage(any());
        verify(relationships, never()).blocks(any(), any());
    }

    @Test
    @DisplayName("name com nick responde 400 antes do repositório")
    void nameWithNickDoesNotReadRepository() {
        final var thrown = catchThrowable(() -> useCase.execute(query(
                true, 10, false, "Silva", "ada", null, null, null, null, null)));

        assertThat(thrown).isInstanceOf(InvalidProfileSearchException.class);
        assertThat(((InvalidProfileSearchException) thrown).content())
                .containsEntry("nick", List.of("validation.nick.excluded-by-name"));
        verify(profiles, never()).findById(any());
    }

    @Test
    @DisplayName("name com exact responde 400 antes do repositório")
    void nameWithExactDoesNotReadRepository() {
        final var thrown = catchThrowable(() -> useCase.execute(query(
                true, 10, false, "Silva", null, true, null, null, null, null)));

        assertThat(thrown).isInstanceOf(InvalidProfileSearchException.class);
        assertThat(((InvalidProfileSearchException) thrown).content())
                .containsEntry("exact", List.of("validation.exact.excluded-by-name"));
        verify(profiles, never()).findById(any());
    }

    @Test
    @DisplayName("exact sem nick responde 400 antes do repositório")
    void exactWithoutNickDoesNotReadRepository() {
        final var thrown = catchThrowable(() -> useCase.execute(query(
                true, 10, false, null, "   ", true, null, null, null, null)));

        assertThat(thrown).isInstanceOf(InvalidProfileSearchException.class);
        assertThat(((InvalidProfileSearchException) thrown).content())
                .containsEntry("nick", List.of("validation.nick.required"));
        verify(profiles, never()).findById(any());
    }

    @Test
    @DisplayName("consulta inválida não chama o repositório")
    void invalidQueryDoesNotReadRepository() {
        final var missingContext = catchThrowable(() -> useCase.execute(new ListRelatedProfilesQuery(
                null, true, 10, false, null, null, null, null, null, null, null, VIEWER)));
        final var missingViewer = catchThrowable(() -> useCase.execute(new ListRelatedProfilesQuery(
                CONTEXT, false, 10, false, null, null, null, null, null, null, null, null)));
        final var missingReverse = catchThrowable(() -> useCase.execute(new ListRelatedProfilesQuery(
                CONTEXT, true, 10, null, null, null, null, null, null, null, null, VIEWER)));
        final var badLimit = catchThrowable(() -> useCase.execute(query(
                true, 0, false, null, null, null, null, null, null, null)));
        final var badNameCursor = catchThrowable(() -> useCase.execute(query(
                true, 10, false, null, null, null, null, null, new ProfileCursor("!!!", FIRST_ID), null)));
        final var badNickCursor = catchThrowable(() -> useCase.execute(query(
                true, 10, false, null, "ada", null, null, null, null, new NickCursor("!!!", FIRST_ID))));

        assertThat(missingContext).isInstanceOf(ConstraintViolationException.class);
        assertThat(missingViewer).isInstanceOf(ConstraintViolationException.class);
        assertThat(missingReverse).isInstanceOf(ConstraintViolationException.class);
        assertThat(badLimit).isInstanceOf(ConstraintViolationException.class);
        assertThat(badNameCursor).isInstanceOf(ConstraintViolationException.class);
        assertThat(badNickCursor).isInstanceOf(ConstraintViolationException.class);
        verify(profiles, never()).findById(any());
        verify(profiles, never()).findRelatedPage(any());
    }

    private void stubWriterViewer() {
        when(profiles.findById(VIEWER)).thenReturn(Optional.of(profile(VIEWER, "Natalia", "natalia")));
    }

    private void stubMasterViewer() {
        when(profiles.findById(VIEWER)).thenReturn(Optional.of(ProfileUseCaseFixture.persistedMaster(VIEWER)));
    }

    private void stubVisibleWriterContext() {
        when(profiles.findById(CONTEXT)).thenReturn(Optional.of(profile(CONTEXT, "Otavio", "otavio")));
        when(relationships.blocks(CONTEXT, VIEWER)).thenReturn(false);
        when(checkers.findByProfileIdAndType(CONTEXT, Checker.Type.VERIFY_EMAIL)).thenReturn(Optional.empty());
    }

    private static ListRelatedProfilesQuery selfQuery() {
        return new ListRelatedProfilesQuery(
                VIEWER, true, 10, false, null, null, null, null, null, null, null, VIEWER);
    }

    private static Profile profile(final UUID id, final String name, final String nick) {
        return ProfileUseCaseFixture.persistedProfile().withId(id).withType(Profile.Type.WRITER).withName(name).withNick(nick);
    }

    private static ListRelatedProfilesQuery query(
            final boolean origin,
            final Integer limit,
            final Boolean reverse,
            final String name,
            final String nick,
            final Boolean exact,
            final Profile.Type profileType,
            final Relationship.Type relationshipType,
            final ProfileCursor cursor,
            final NickCursor nickCursor) {
        return new ListRelatedProfilesQuery(
                CONTEXT,
                origin,
                limit,
                reverse,
                name,
                nick,
                exact,
                profileType,
                relationshipType,
                cursor,
                nickCursor,
                VIEWER);
    }

}
