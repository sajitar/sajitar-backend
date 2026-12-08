package com.sajitar.backend.application.usecase.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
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

import com.sajitar.backend.application.query.profile.ListProfilesQuery;
import com.sajitar.backend.application.query.profile.NickCursor;
import com.sajitar.backend.application.query.profile.ProfileCursor;
import com.sajitar.backend.domain.exception.ForbiddenProfileTypeException;
import com.sajitar.backend.domain.exception.InvalidProfileSearchException;
import com.sajitar.backend.domain.exception.ForbiddenProfileVerifiedException;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.port.profile.ProfilePageCriteria;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.validation.Limit;
import com.sajitar.backend.domain.validation.profile.Birthday;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

@ExtendWith(MockitoExtension.class)
@DisplayName("ListProfilesUseCase")
class ListProfilesUseCaseTest {

    private static final UUID VIEWER = UUID.fromString("550e8400-e29b-41d4-a716-446655440099");

    @Mock
    private ProfileRepository profiles;

    private ListProfilesUseCase useCase;

    @BeforeAll
    static void configureValidation() {
        Birthday.BirthdayValidator.configure(18);
        Limit.LimitValidator.configure(100);
    }

    @BeforeEach
    void setUp() {
        useCase = new ListProfilesUseCase(profiles, ProfileUseCaseFixture.VALIDATOR);
    }

    @Test
    @DisplayName("Primeira página: conta apenas following e preceding permanece 0")
    void firstPageCountsOnlyFollowing() {
        final var first = ProfileUseCaseFixture.persistedProfile();
        final var last = first.withId(UUID.fromString("550e8400-e29b-41d4-a716-446655440001")).withName("Zelia");
        when(profiles.findPage(any(ProfilePageCriteria.class))).thenReturn(List.of(first, last));
        when(profiles.countAfterCursor(any(ProfilePageCriteria.class))).thenReturn(12L);

        final var page = useCase.execute(query(10, false, null, null));

        assertThat(page.content()).containsExactly(first, last);
        assertThat(page.precedingElements()).isZero();
        assertThat(page.followingElements()).isEqualTo(12L);
        assertThat(page.reverse()).isFalse();
        verify(profiles).findPage(any(ProfilePageCriteria.class));
        verify(profiles).countAfterCursor(any(ProfilePageCriteria.class));
    }

    @Test
    @DisplayName("Continuação de cursor: calcula preceding e following")
    void continuationCountsPrecedingAndFollowing() {
        final var first = ProfileUseCaseFixture.persistedProfile();
        final var last = first.withId(UUID.fromString("550e8400-e29b-41d4-a716-446655440001")).withName("Zelia");
        when(profiles.findPage(any(ProfilePageCriteria.class))).thenReturn(List.of(first, last));
        when(profiles.countAfterCursor(any(ProfilePageCriteria.class))).thenReturn(4L, 7L);

        final var page = useCase.execute(query(
                10,
                false,
                null,
                new ProfileCursor(first.name(), first.id())));

        assertThat(page.followingElements()).isEqualTo(4L);
        assertThat(page.precedingElements()).isEqualTo(7L);
        verify(profiles).findPage(any(ProfilePageCriteria.class));
        verify(profiles, org.mockito.Mockito.times(2)).countAfterCursor(any(ProfilePageCriteria.class));
    }

    @Test
    @DisplayName("name em branco não é filtro de busca")
    void blankNameIsNotAFilter() {
        when(profiles.findPage(any(ProfilePageCriteria.class))).thenReturn(List.of());

        final var page = useCase.execute(query(10, false, "   ", null));

        assertThat(page.isEmpty()).isTrue();
        verify(profiles).findPage(any(ProfilePageCriteria.class));
    }

    @Test
    @DisplayName("Página vazia: não conta cursores")
    void emptyPageDoesNotCount() {
        when(profiles.findPage(any(ProfilePageCriteria.class))).thenReturn(List.of());

        final var page = useCase.execute(query(10, true, "Silva", null));

        assertThat(page.isEmpty()).isTrue();
        assertThat(page.reverse()).isTrue();
        verify(profiles).findPage(any(ProfilePageCriteria.class));
        verify(profiles, never()).countAfterCursor(any());
    }

    @Test
    @DisplayName("MASTER inclui não verificados no critério")
    void masterIncludesUnverified() {
        when(profiles.findById(VIEWER)).thenReturn(Optional.of(ProfileUseCaseFixture.persistedMaster(VIEWER)));
        when(profiles.findPage(any(ProfilePageCriteria.class))).thenReturn(List.of());

        useCase.execute(query(10, false, null, null));

        final var captor = ArgumentCaptor.forClass(ProfilePageCriteria.class);
        verify(profiles).findPage(captor.capture());
        assertThat(captor.getValue().includeUnverified()).isTrue();
        assertThat(captor.getValue().includeReaders()).isTrue();
        assertThat(captor.getValue().viewerProfileId()).isEqualTo(VIEWER);
        assertThat(captor.getValue().type()).isNull();
        assertThat(captor.getValue().verified()).isNull();
    }

    @Test
    @DisplayName("Não-MASTER omite não verificados no critério")
    void nonMasterExcludesUnverified() {
        when(profiles.findById(VIEWER)).thenReturn(Optional.of(
                ProfileUseCaseFixture.persistedProfile().withId(VIEWER).withType(Profile.Type.WRITER)));
        when(profiles.findPage(any(ProfilePageCriteria.class))).thenReturn(List.of());

        useCase.execute(query(10, false, null, null));

        final var captor = ArgumentCaptor.forClass(ProfilePageCriteria.class);
        verify(profiles).findPage(captor.capture());
        assertThat(captor.getValue().includeUnverified()).isFalse();
        assertThat(captor.getValue().includeReaders()).isFalse();
        assertThat(captor.getValue().viewerProfileId()).isEqualTo(VIEWER);
    }

    @Test
    @DisplayName("READER omite não verificados no critério")
    void readerExcludesUnverified() {
        when(profiles.findById(VIEWER)).thenReturn(Optional.of(
                ProfileUseCaseFixture.persistedProfile().withId(VIEWER).withType(Profile.Type.READER)));
        when(profiles.findPage(any(ProfilePageCriteria.class))).thenReturn(List.of());

        useCase.execute(query(10, false, null, null));

        final var captor = ArgumentCaptor.forClass(ProfilePageCriteria.class);
        verify(profiles).findPage(captor.capture());
        assertThat(captor.getValue().includeUnverified()).isFalse();
        assertThat(captor.getValue().includeReaders()).isFalse();
        assertThat(captor.getValue().viewerProfileId()).isEqualTo(VIEWER);
    }

    @Test
    @DisplayName("MASTER com type no critério")
    void masterPassesTypeFilter() {
        when(profiles.findById(VIEWER)).thenReturn(Optional.of(ProfileUseCaseFixture.persistedMaster(VIEWER)));
        when(profiles.findPage(any(ProfilePageCriteria.class))).thenReturn(List.of());

        useCase.execute(query(10, false, null, Profile.Type.READER, null));

        final var captor = ArgumentCaptor.forClass(ProfilePageCriteria.class);
        verify(profiles).findPage(captor.capture());
        assertThat(captor.getValue().type()).isEqualTo(Profile.Type.READER);
        assertThat(captor.getValue().includeUnverified()).isTrue();
    }

    @Test
    @DisplayName("Não-MASTER com type: 403 e não lista")
    void nonMasterTypeFilterDoesNotList() {
        when(profiles.findById(VIEWER)).thenReturn(Optional.of(
                ProfileUseCaseFixture.persistedProfile().withId(VIEWER).withType(Profile.Type.WRITER)));

        final var thrown = catchThrowable(
                () -> useCase.execute(query(10, false, null, Profile.Type.MASTER, null)));

        assertThat(thrown).isInstanceOf(ForbiddenProfileTypeException.class);
        verify(profiles, never()).findPage(any());
    }

    @Test
    @DisplayName("MASTER com verified no critério")
    void masterPassesVerifiedFilter() {
        when(profiles.findById(VIEWER)).thenReturn(Optional.of(ProfileUseCaseFixture.persistedMaster(VIEWER)));
        when(profiles.findPage(any(ProfilePageCriteria.class))).thenReturn(List.of());

        useCase.execute(query(10, false, null, null, true, null));

        final var captor = ArgumentCaptor.forClass(ProfilePageCriteria.class);
        verify(profiles).findPage(captor.capture());
        assertThat(captor.getValue().verified()).isTrue();
        assertThat(captor.getValue().includeUnverified()).isTrue();
    }

    @Test
    @DisplayName("MASTER com verified=false no critério")
    void masterPassesVerifiedFalseFilter() {
        when(profiles.findById(VIEWER)).thenReturn(Optional.of(ProfileUseCaseFixture.persistedMaster(VIEWER)));
        when(profiles.findPage(any(ProfilePageCriteria.class))).thenReturn(List.of());

        useCase.execute(query(10, false, null, null, false, null));

        final var captor = ArgumentCaptor.forClass(ProfilePageCriteria.class);
        verify(profiles).findPage(captor.capture());
        assertThat(captor.getValue().verified()).isFalse();
    }

    @Test
    @DisplayName("Não-MASTER com verified: 403 e não lista")
    void nonMasterVerifiedFilterDoesNotList() {
        when(profiles.findById(VIEWER)).thenReturn(Optional.of(
                ProfileUseCaseFixture.persistedProfile().withId(VIEWER).withType(Profile.Type.WRITER)));

        final var thrown = catchThrowable(
                () -> useCase.execute(query(10, false, null, null, true, null)));

        assertThat(thrown).isInstanceOf(ForbiddenProfileVerifiedException.class);
        verify(profiles, never()).findPage(any());
    }

    @Test
    @DisplayName("limit inválido: não chama o repositório")
    void doesNotCallRepositoryWhenLimitIsInvalid() {
        final var thrown = catchThrowable(() -> useCase.execute(query(0, false, null, null)));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        verify(profiles, never()).findPage(any());
        verify(profiles, never()).findById(any());
    }

    @Test
    @DisplayName("reverse nulo: não chama o repositório")
    void doesNotCallRepositoryWhenReverseIsNull() {
        final var thrown = catchThrowable(() -> useCase.execute(query(10, null, null, null)));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        final var violation = ((ConstraintViolationException) thrown).getConstraintViolations().iterator().next();
        assertThat(violation.getConstraintDescriptor().getAnnotation().annotationType()).isEqualTo(NotNull.class);
        verify(profiles, never()).findPage(any());
    }

    @Test
    @DisplayName("lastSeenName inválido no cursor: não chama o repositório")
    void doesNotCallRepositoryWhenCursorNameIsInvalid() {
        final var thrown = catchThrowable(() -> useCase.execute(query(
                10,
                false,
                null,
                new ProfileCursor("Maria@Silva", ProfileUseCaseFixture.ID))));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        final var violation = ((ConstraintViolationException) thrown).getConstraintViolations().iterator().next();
        assertThat(violation.getConstraintDescriptor().getAnnotation().annotationType()).isEqualTo(Pattern.class);
        assertThat(violation.getPropertyPath().toString()).contains("lastSeenName");
        verify(profiles, never()).findPage(any());
    }

    @Test
    @DisplayName("limit acima do máximo: não chama o repositório")
    void doesNotCallRepositoryWhenLimitExceedsMax() {
        final var thrown = catchThrowable(() -> useCase.execute(query(101, false, null, null)));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        verify(profiles, never()).findPage(any());
    }

    @Test
    @DisplayName("viewer nulo: não chama o repositório")
    void doesNotCallRepositoryWhenViewerIsNull() {
        final var thrown = catchThrowable(
                () -> useCase.execute(new ListProfilesQuery(10, false, null, null, null, null, null, null, null, null)));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        verify(profiles, never()).findPage(any());
        verify(profiles, never()).findById(any());
    }

    @Test
    @DisplayName("name com nick responde 400 antes do repositório")
    void nameWithNickIsRejectedBeforeRepository() {
        final var thrown = catchThrowable(() -> useCase.execute(new ListProfilesQuery(
                10, false, "Silva", "ada", false, Profile.Type.MASTER, null, null, null, VIEWER)));

        assertThat(thrown).isInstanceOf(InvalidProfileSearchException.class);
        assertThat(((InvalidProfileSearchException) thrown).content())
                .containsEntry("nick", List.of("validation.nick.excluded-by-name"));
        verify(profiles, never()).findById(any());
        verify(profiles, never()).findPage(any());
    }

    @Test
    @DisplayName("name com exact=true responde 400 antes do repositório")
    void nameWithExactIsRejectedBeforeRepository() {
        final var thrown = catchThrowable(() -> useCase.execute(new ListProfilesQuery(
                10, false, "Silva", null, true, null, null, null, null, VIEWER)));

        assertThat(thrown).isInstanceOf(InvalidProfileSearchException.class);
        assertThat(((InvalidProfileSearchException) thrown).content())
                .containsEntry("exact", List.of("validation.exact.excluded-by-name"));
        verify(profiles, never()).findById(any());
    }

    @Test
    @DisplayName("exact=true sem nick utilizável responde 400")
    void exactWithoutNickIsRejected() {
        final var thrown = catchThrowable(() -> useCase.execute(new ListProfilesQuery(
                10, false, null, "   ", true, null, null, null, null, VIEWER)));

        assertThat(thrown).isInstanceOf(InvalidProfileSearchException.class);
        assertThat(((InvalidProfileSearchException) thrown).content())
                .containsEntry("nick", List.of("validation.nick.required"));
        verify(profiles, never()).findById(any());
    }

    @Test
    @DisplayName("limit inválido com exact=true não chama o repositório")
    void invalidLimitWithExactDoesNotCallRepository() {
        final var thrown = catchThrowable(() -> useCase.execute(new ListProfilesQuery(
                0, false, null, "ada", true, null, null, null, null, VIEWER)));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        verify(profiles, never()).findById(any());
        verify(profiles, never()).findPage(any());
    }

    @Test
    @DisplayName("lastSeenNick inválido no cursor completo não chama o repositório")
    void invalidNickCursorDoesNotCallRepository() {
        final var thrown = catchThrowable(() -> useCase.execute(new ListProfilesQuery(
                10,
                false,
                null,
                "ada",
                false,
                null,
                null,
                null,
                new NickCursor("Ada", ProfileUseCaseFixture.ID),
                VIEWER)));

        assertThat(thrown).isInstanceOf(ConstraintViolationException.class);
        final var violation = ((ConstraintViolationException) thrown).getConstraintViolations().iterator().next();
        assertThat(violation.getPropertyPath().toString()).contains("lastSeenNick");
        verify(profiles, never()).findById(any());
    }

    @Test
    @DisplayName("exact=false com name segue a lista por nome")
    void exactFalseWithNameKeepsNameSearch() {
        when(profiles.findById(VIEWER)).thenReturn(Optional.of(ProfileUseCaseFixture.persistedProfile().withId(VIEWER)));
        when(profiles.findPage(any(ProfilePageCriteria.class))).thenReturn(List.of());

        useCase.execute(new ListProfilesQuery(10, false, "Silva", null, false, null, null, null, null, VIEWER));

        final var captor = ArgumentCaptor.forClass(ProfilePageCriteria.class);
        verify(profiles).findPage(captor.capture());
        assertThat(captor.getValue().hasNameFilter()).isTrue();
        assertThat(captor.getValue().exact()).isFalse();
        assertThat(captor.getValue().hasNickFilter()).isFalse();
    }

    @Test
    @DisplayName("Busca por trecho conta a página por nick e id")
    void nickFragmentCountsByNick() {
        final var first = ProfileUseCaseFixture.persistedProfile().withNick("ada");
        final var last = first.withId(UUID.fromString("550e8400-e29b-41d4-a716-446655440001")).withNick("ada.z");
        when(profiles.findById(VIEWER)).thenReturn(Optional.of(ProfileUseCaseFixture.persistedMaster(VIEWER)));
        when(profiles.findPage(any(ProfilePageCriteria.class))).thenReturn(List.of(first, last));
        when(profiles.countAfterCursor(any(ProfilePageCriteria.class))).thenReturn(4L, 7L);

        final var page = useCase.execute(new ListProfilesQuery(
                10, false, null, "ada", false, null, null, null, new NickCursor(first.nick(), first.id()), VIEWER));

        assertThat(page.followingElements()).isEqualTo(4L);
        assertThat(page.precedingElements()).isEqualTo(7L);
        assertThat(page.reverse()).isFalse();
        final var captor = ArgumentCaptor.forClass(ProfilePageCriteria.class);
        verify(profiles, org.mockito.Mockito.times(2)).countAfterCursor(captor.capture());
        assertThat(captor.getAllValues().get(0).lastSeenNick()).isEqualTo(last.nick());
        assertThat(captor.getAllValues().get(1).lastSeenNick()).isEqualTo(first.nick());
    }

    @Test
    @DisplayName("Busca por trecho invertida conta o cursor no sentido oposto")
    void nickFragmentReverseCountsOppositeCursor() {
        final var first = ProfileUseCaseFixture.persistedProfile().withNick("ada.z");
        final var last = first.withId(UUID.fromString("550e8400-e29b-41d4-a716-446655440001")).withNick("ada");
        when(profiles.findById(VIEWER)).thenReturn(Optional.of(ProfileUseCaseFixture.persistedMaster(VIEWER)));
        when(profiles.findPage(any(ProfilePageCriteria.class))).thenReturn(List.of(first, last));
        when(profiles.countAfterCursor(any(ProfilePageCriteria.class))).thenReturn(3L, 5L);

        final var page = useCase.execute(new ListProfilesQuery(
                10, true, null, "ada", false, null, null, null, new NickCursor(first.nick(), first.id()), VIEWER));

        assertThat(page.followingElements()).isEqualTo(3L);
        assertThat(page.precedingElements()).isEqualTo(5L);
        assertThat(page.reverse()).isTrue();
        final var captor = ArgumentCaptor.forClass(ProfilePageCriteria.class);
        verify(profiles, org.mockito.Mockito.times(2)).countAfterCursor(captor.capture());
        assertThat(captor.getAllValues().get(0).reverse()).isTrue();
        assertThat(captor.getAllValues().get(1).reverse()).isFalse();
    }

    @Test
    @DisplayName("Busca por trecho sem cursor deixa preceding em 0")
    void nickFragmentWithoutCursorHasZeroPreceding() {
        final var only = ProfileUseCaseFixture.persistedProfile().withNick("ada");
        when(profiles.findById(VIEWER)).thenReturn(Optional.of(ProfileUseCaseFixture.persistedMaster(VIEWER)));
        when(profiles.findPage(any(ProfilePageCriteria.class))).thenReturn(List.of(only));
        when(profiles.countAfterCursor(any(ProfilePageCriteria.class))).thenReturn(2L);

        final var page = useCase.execute(new ListProfilesQuery(
                10, true, null, "ada", null, null, null, null, null, VIEWER));

        assertThat(page.precedingElements()).isZero();
        assertThat(page.followingElements()).isEqualTo(2L);
        assertThat(page.reverse()).isTrue();
    }

    @Test
    @DisplayName("Busca exata devolve um item com contagens 0 e reverse falso")
    void exactSearchReturnsSinglePage() {
        final var found = ProfileUseCaseFixture.persistedProfile().withNick("ada");
        when(profiles.findById(VIEWER)).thenReturn(Optional.of(ProfileUseCaseFixture.persistedMaster(VIEWER)));
        when(profiles.findPage(any(ProfilePageCriteria.class))).thenReturn(List.of(found));

        final var page = useCase.execute(new ListProfilesQuery(
                10, true, null, "ada", true, null, null, null, null, VIEWER));

        assertThat(page.content()).containsExactly(found);
        assertThat(page.precedingElements()).isZero();
        assertThat(page.followingElements()).isZero();
        assertThat(page.reverse()).isFalse();
        verify(profiles, never()).countAfterCursor(any());
    }

    @Test
    @DisplayName("Busca exata vazia responde página vazia com reverse falso")
    void exactSearchEmptyPageIsNotReversed() {
        when(profiles.findById(VIEWER)).thenReturn(Optional.of(ProfileUseCaseFixture.persistedMaster(VIEWER)));
        when(profiles.findPage(any(ProfilePageCriteria.class))).thenReturn(List.of());

        final var page = useCase.execute(new ListProfilesQuery(
                10, true, null, "ada", true, null, null, null, null, VIEWER));

        assertThat(page.isEmpty()).isTrue();
        assertThat(page.reverse()).isFalse();
        verify(profiles, never()).countAfterCursor(any());
    }

    @Test
    @DisplayName("Quem não é MASTER com busca por nick e type recebe 403")
    void nonMasterNickSearchWithTypeIsForbidden() {
        when(profiles.findById(VIEWER)).thenReturn(Optional.of(
                ProfileUseCaseFixture.persistedProfile().withId(VIEWER).withType(Profile.Type.WRITER)));

        final var thrown = catchThrowable(() -> useCase.execute(new ListProfilesQuery(
                10, false, null, "ada", false, Profile.Type.READER, null, null, null, VIEWER)));

        assertThat(thrown).isInstanceOf(ForbiddenProfileTypeException.class);
        verify(profiles, never()).findPage(any());
    }

    private static ListProfilesQuery query(
            final Integer limit,
            final Boolean reverse,
            final String name,
            final ProfileCursor cursor) {
        return new ListProfilesQuery(limit, reverse, name, null, null, null, null, cursor, null, VIEWER);
    }

    private static ListProfilesQuery query(
            final Integer limit,
            final Boolean reverse,
            final String name,
            final Profile.Type type,
            final ProfileCursor cursor) {
        return new ListProfilesQuery(limit, reverse, name, null, null, type, null, cursor, null, VIEWER);
    }

    private static ListProfilesQuery query(
            final Integer limit,
            final Boolean reverse,
            final String name,
            final Profile.Type type,
            final Boolean verified,
            final ProfileCursor cursor) {
        return new ListProfilesQuery(limit, reverse, name, null, null, type, verified, cursor, null, VIEWER);
    }

}
