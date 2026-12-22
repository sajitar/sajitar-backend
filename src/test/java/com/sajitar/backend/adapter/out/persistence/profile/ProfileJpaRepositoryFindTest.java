package com.sajitar.backend.adapter.out.persistence.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.invocation.InvocationOnMock;

@DisplayName("ProfileJpaRepository busca")
class ProfileJpaRepositoryFindTest {

    private static final String NAME = "Maria Silva";

    private static final String NICK = "ada.lovelace";

    private static final String TEXT = "ada";

    private static final UUID ID = UUID.fromString("019c0000-a111-7000-8000-111111111111");

    private static final UUID VIEWER = UUID.fromString("550e8400-e29b-41d4-a716-446655440099");

    private static final String PATTERN = "%puro%";

    private static final String TYPE = "WRITER";

    private ProfileJpaRepository repository;

    @BeforeEach
    void setUp() {
        repository = mock(ProfileJpaRepository.class, ProfileJpaRepositoryFindTest::realOrEmpty);
    }

    private static Object realOrEmpty(final InvocationOnMock invocation) throws Throwable {
        final var method = invocation.getMethod();
        if (method.getDeclaringClass() == Object.class) {
            return switch (method.getName()) {
                case "toString" -> "profileJpaRepository";
                case "hashCode" -> System.identityHashCode(invocation.getMock());
                case "equals" -> invocation.getMock() == invocation.getArgument(0);
                default -> null;
            };
        }
        if (method.isDefault()) {
            return invocation.callRealMethod();
        }
        final var type = method.getReturnType();
        if (List.class.isAssignableFrom(type)) {
            return List.of();
        }
        if (type == String.class) {
            return "puro";
        }
        if (type == long.class) {
            return 0L;
        }
        return null;
    }

    @Test
    @DisplayName("atalhos de lista e de nome usam o cenário master sem filtro")
    void shortcutsUseMasterWithoutFilter() {
        assertThat(repository.findAllAscending(10, VIEWER)).isEmpty();
        verify(repository).findMasterAllAscending(10, VIEWER);
        assertThat(repository.findAllAscendingAfter(2, NAME, ID, VIEWER)).isEmpty();
        verify(repository).findMasterAllAscendingAfter(2, NAME, ID, VIEWER);
        assertThat(repository.findAllDescending(10, VIEWER)).isEmpty();
        verify(repository).findMasterAllDescending(10, VIEWER);
        assertThat(repository.findAllDescendingAfter(2, NAME, ID, VIEWER)).isEmpty();
        verify(repository).findMasterAllDescendingAfter(2, NAME, ID, VIEWER);
        assertThat(repository.findByNameContainingIgnoreCaseAscending(10, TEXT, VIEWER)).isEmpty();
        verify(repository).findMasterNameAscending(10, PATTERN, VIEWER);
        assertThat(repository.findByNameContainingIgnoreCaseAscendingAfter(2, NAME, ID, TEXT, VIEWER)).isEmpty();
        verify(repository).findMasterNameAscendingAfter(2, NAME, ID, PATTERN, VIEWER);
        assertThat(repository.findByNameContainingIgnoreCaseDescending(10, TEXT, VIEWER)).isEmpty();
        verify(repository).findMasterNameDescending(10, PATTERN, VIEWER);
        assertThat(repository.findByNameContainingIgnoreCaseDescendingAfter(2, NAME, ID, TEXT, VIEWER)).isEmpty();
        verify(repository).findMasterNameDescendingAfter(2, NAME, ID, PATTERN, VIEWER);
    }

    @Test
    @DisplayName("busca ascendente da lista escolhe o cenário pelos flags")
    void findAllAscendingDispatchesScenario() {
        assertThat(dispatchAll(false, true, true, false)).isEmpty();
        verify(repository).findListedAllAscending(10, VIEWER);
        assertThat(dispatchAll(true, false, true, false)).isEmpty();
        verify(repository).findTypedAllAscending(10, TYPE, VIEWER);
        assertThat(dispatchAll(true, false, false, true)).isEmpty();
        verify(repository).findTypedAllVerifiedAscending(10, TYPE, VIEWER);
        assertThat(dispatchAll(true, false, false, false)).isEmpty();
        verify(repository).findTypedAllUnverifiedAscending(10, TYPE, VIEWER);
        assertThat(dispatchAll(true, true, true, false)).isEmpty();
        verify(repository).findMasterAllAscending(10, VIEWER);
        assertThat(dispatchAll(true, true, false, true)).isEmpty();
        verify(repository).findMasterAllVerifiedAscending(10, VIEWER);
        assertThat(dispatchAll(true, true, false, false)).isEmpty();
        verify(repository).findMasterAllUnverifiedAscending(10, VIEWER);
    }

    @Test
    @DisplayName("busca de nick escolhe o cenário pelos flags nos dois sentidos e no cursor")
    void nickDispatchesScenario() {
        assertThat(dispatchNick(false, true, true, false, false, false)).isEmpty();
        verify(repository).findListedNickAscending(10, PATTERN, VIEWER);
        assertThat(dispatchNick(true, false, true, false, false, false)).isEmpty();
        verify(repository).findTypedNickAscending(10, PATTERN, TYPE, VIEWER);
        assertThat(dispatchNick(true, false, false, true, false, false)).isEmpty();
        verify(repository).findTypedNickVerifiedAscending(10, PATTERN, TYPE, VIEWER);
        assertThat(dispatchNick(true, false, false, false, false, false)).isEmpty();
        verify(repository).findTypedNickUnverifiedAscending(10, PATTERN, TYPE, VIEWER);
        assertThat(dispatchNick(true, true, true, false, false, false)).isEmpty();
        verify(repository).findMasterNickAscending(10, PATTERN, VIEWER);
        assertThat(dispatchNick(true, true, false, true, false, false)).isEmpty();
        verify(repository).findMasterNickVerifiedAscending(10, PATTERN, VIEWER);
        assertThat(dispatchNick(true, true, false, false, false, false)).isEmpty();
        verify(repository).findMasterNickUnverifiedAscending(10, PATTERN, VIEWER);
        assertThat(dispatchNick(false, true, true, false, true, false)).isEmpty();
        verify(repository).findListedNickDescending(10, PATTERN, VIEWER);
        assertThat(dispatchNick(true, false, true, false, true, false)).isEmpty();
        verify(repository).findTypedNickDescending(10, PATTERN, TYPE, VIEWER);
        assertThat(dispatchNick(true, false, false, true, true, false)).isEmpty();
        verify(repository).findTypedNickVerifiedDescending(10, PATTERN, TYPE, VIEWER);
        assertThat(dispatchNick(true, false, false, false, true, false)).isEmpty();
        verify(repository).findTypedNickUnverifiedDescending(10, PATTERN, TYPE, VIEWER);
        assertThat(dispatchNick(true, true, true, false, true, false)).isEmpty();
        verify(repository).findMasterNickDescending(10, PATTERN, VIEWER);
        assertThat(dispatchNick(true, true, false, true, true, false)).isEmpty();
        verify(repository).findMasterNickVerifiedDescending(10, PATTERN, VIEWER);
        assertThat(dispatchNick(true, true, false, false, true, false)).isEmpty();
        verify(repository).findMasterNickUnverifiedDescending(10, PATTERN, VIEWER);
        assertThat(dispatchNick(false, true, true, false, false, true)).isEmpty();
        verify(repository).findListedNickAscendingAfter(10, NICK, ID, PATTERN, VIEWER);
        assertThat(dispatchNick(true, false, true, false, false, true)).isEmpty();
        verify(repository).findTypedNickAscendingAfter(10, NICK, ID, PATTERN, TYPE, VIEWER);
        assertThat(dispatchNick(true, false, false, true, false, true)).isEmpty();
        verify(repository).findTypedNickVerifiedAscendingAfter(10, NICK, ID, PATTERN, TYPE, VIEWER);
        assertThat(dispatchNick(true, false, false, false, false, true)).isEmpty();
        verify(repository).findTypedNickUnverifiedAscendingAfter(10, NICK, ID, PATTERN, TYPE, VIEWER);
        assertThat(dispatchNick(true, true, true, false, false, true)).isEmpty();
        verify(repository).findMasterNickAscendingAfter(10, NICK, ID, PATTERN, VIEWER);
        assertThat(dispatchNick(true, true, false, true, false, true)).isEmpty();
        verify(repository).findMasterNickVerifiedAscendingAfter(10, NICK, ID, PATTERN, VIEWER);
        assertThat(dispatchNick(true, true, false, false, false, true)).isEmpty();
        verify(repository).findMasterNickUnverifiedAscendingAfter(10, NICK, ID, PATTERN, VIEWER);
        assertThat(dispatchNick(false, true, true, false, true, true)).isEmpty();
        verify(repository).findListedNickDescendingAfter(10, NICK, ID, PATTERN, VIEWER);
        assertThat(dispatchNick(true, false, true, false, true, true)).isEmpty();
        verify(repository).findTypedNickDescendingAfter(10, NICK, ID, PATTERN, TYPE, VIEWER);
        assertThat(dispatchNick(true, false, false, true, true, true)).isEmpty();
        verify(repository).findTypedNickVerifiedDescendingAfter(10, NICK, ID, PATTERN, TYPE, VIEWER);
        assertThat(dispatchNick(true, false, false, false, true, true)).isEmpty();
        verify(repository).findTypedNickUnverifiedDescendingAfter(10, NICK, ID, PATTERN, TYPE, VIEWER);
        assertThat(dispatchNick(true, true, true, false, true, true)).isEmpty();
        verify(repository).findMasterNickDescendingAfter(10, NICK, ID, PATTERN, VIEWER);
        assertThat(dispatchNick(true, true, false, true, true, true)).isEmpty();
        verify(repository).findMasterNickVerifiedDescendingAfter(10, NICK, ID, PATTERN, VIEWER);
        assertThat(dispatchNick(true, true, false, false, true, true)).isEmpty();
        verify(repository).findMasterNickUnverifiedDescendingAfter(10, NICK, ID, PATTERN, VIEWER);
    }

    private List<ProfileJpaEntity> dispatchAll(
            final boolean includeReaders,
            final boolean unfilteredType,
            final boolean unfilteredVerified,
            final boolean verified) {
        return repository.findAllAscending(
                10,
                includeReaders,
                "VERIFY_EMAIL",
                includeReaders,
                "READER",
                VIEWER,
                unfilteredType,
                TYPE,
                unfilteredVerified,
                verified);
    }

    private List<ProfileJpaEntity> dispatchNick(
            final boolean includeReaders,
            final boolean unfilteredType,
            final boolean unfilteredVerified,
            final boolean verified,
            final boolean reverse,
            final boolean cursor) {
        if (cursor) {
            return reverse
                    ? repository.findByNickContainingDescendingAfter(
                            10, NICK, ID, TEXT, includeReaders, "VERIFY_EMAIL", includeReaders, "READER", VIEWER,
                            unfilteredType, TYPE, unfilteredVerified, verified)
                    : repository.findByNickContainingAscendingAfter(
                            10, NICK, ID, TEXT, includeReaders, "VERIFY_EMAIL", includeReaders, "READER", VIEWER,
                            unfilteredType, TYPE, unfilteredVerified, verified);
        }
        return reverse
                ? repository.findByNickContainingDescending(
                        10, TEXT, includeReaders, "VERIFY_EMAIL", includeReaders, "READER", VIEWER,
                        unfilteredType, TYPE, unfilteredVerified, verified)
                : repository.findByNickContainingAscending(
                        10, TEXT, includeReaders, "VERIFY_EMAIL", includeReaders, "READER", VIEWER,
                        unfilteredType, TYPE, unfilteredVerified, verified);
    }

}
