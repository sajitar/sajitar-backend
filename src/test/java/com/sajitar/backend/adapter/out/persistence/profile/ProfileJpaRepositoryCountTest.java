package com.sajitar.backend.adapter.out.persistence.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProfileJpaRepository contagem")
class ProfileJpaRepositoryCountTest {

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
        repository = mock(ProfileJpaRepository.class, CALLS_REAL_METHODS);
        lenient().when(repository.purify(any())).thenReturn("puro");
    }

    @Test
    @DisplayName("atalhos de lista e de nome usam o cenário master sem filtro")
    void shortcutsUseMasterWithoutFilter() {
        when(repository.countMasterAllAscendingAfter(NAME, ID, VIEWER)).thenReturn(1L);
        when(repository.countMasterAllDescendingAfter(NAME, ID, VIEWER)).thenReturn(2L);
        when(repository.countMasterNameAscendingAfter(NAME, ID, PATTERN, VIEWER)).thenReturn(3L);
        when(repository.countMasterNameDescendingAfter(NAME, ID, PATTERN, VIEWER)).thenReturn(4L);

        assertThat(repository.countForFindAllAscendingAfter(NAME, ID, VIEWER)).isEqualTo(1L);
        assertThat(repository.countForFindAllDescendingAfter(NAME, ID, VIEWER)).isEqualTo(2L);
        assertThat(repository.countForFindByNameContainingIgnoreCaseAscendingAfter(NAME, ID, TEXT, VIEWER)).isEqualTo(3L);
        assertThat(repository.countForFindByNameContainingIgnoreCaseDescendingAfter(NAME, ID, TEXT, VIEWER)).isEqualTo(4L);
    }

    @Test
    @DisplayName("contagem ascendente da lista escolhe o cenário pelos flags")
    void findAllAscendingDispatchesScenario() {
        when(repository.countListedAllAscendingAfter(NAME, ID, VIEWER)).thenReturn(1L);
        when(repository.countTypedAllAscendingAfter(NAME, ID, TYPE, VIEWER)).thenReturn(2L);
        when(repository.countTypedAllVerifiedAscendingAfter(NAME, ID, TYPE, VIEWER)).thenReturn(3L);
        when(repository.countTypedAllUnverifiedAscendingAfter(NAME, ID, TYPE, VIEWER)).thenReturn(4L);
        when(repository.countMasterAllAscendingAfter(NAME, ID, VIEWER)).thenReturn(5L);
        when(repository.countMasterAllVerifiedAscendingAfter(NAME, ID, VIEWER)).thenReturn(6L);
        when(repository.countMasterAllUnverifiedAscendingAfter(NAME, ID, VIEWER)).thenReturn(7L);

        assertThat(dispatchAll(false, true, true, false)).isEqualTo(1L);
        assertThat(dispatchAll(true, false, true, false)).isEqualTo(2L);
        assertThat(dispatchAll(true, false, false, true)).isEqualTo(3L);
        assertThat(dispatchAll(true, false, false, false)).isEqualTo(4L);
        assertThat(dispatchAll(true, true, true, false)).isEqualTo(5L);
        assertThat(dispatchAll(true, true, false, true)).isEqualTo(6L);
        assertThat(dispatchAll(true, true, false, false)).isEqualTo(7L);
    }

    @Test
    @DisplayName("contagem de nick escolhe o cenário pelos flags nos dois sentidos")
    void nickDispatchesScenario() {
        when(repository.countListedNickAscendingAfter(NICK, ID, PATTERN, VIEWER)).thenReturn(1L);
        when(repository.countTypedNickAscendingAfter(NICK, ID, PATTERN, TYPE, VIEWER)).thenReturn(2L);
        when(repository.countTypedNickVerifiedAscendingAfter(NICK, ID, PATTERN, TYPE, VIEWER)).thenReturn(3L);
        when(repository.countTypedNickUnverifiedAscendingAfter(NICK, ID, PATTERN, TYPE, VIEWER)).thenReturn(4L);
        when(repository.countMasterNickAscendingAfter(NICK, ID, PATTERN, VIEWER)).thenReturn(5L);
        when(repository.countMasterNickVerifiedAscendingAfter(NICK, ID, PATTERN, VIEWER)).thenReturn(6L);
        when(repository.countMasterNickUnverifiedAscendingAfter(NICK, ID, PATTERN, VIEWER)).thenReturn(7L);
        when(repository.countListedNickDescendingAfter(NICK, ID, PATTERN, VIEWER)).thenReturn(8L);
        when(repository.countTypedNickDescendingAfter(NICK, ID, PATTERN, TYPE, VIEWER)).thenReturn(9L);
        when(repository.countTypedNickVerifiedDescendingAfter(NICK, ID, PATTERN, TYPE, VIEWER)).thenReturn(10L);
        when(repository.countTypedNickUnverifiedDescendingAfter(NICK, ID, PATTERN, TYPE, VIEWER)).thenReturn(11L);
        when(repository.countMasterNickDescendingAfter(NICK, ID, PATTERN, VIEWER)).thenReturn(12L);
        when(repository.countMasterNickVerifiedDescendingAfter(NICK, ID, PATTERN, VIEWER)).thenReturn(13L);
        when(repository.countMasterNickUnverifiedDescendingAfter(NICK, ID, PATTERN, VIEWER)).thenReturn(14L);

        assertThat(dispatchNick(false, true, true, false, false)).isEqualTo(1L);
        assertThat(dispatchNick(true, false, true, false, false)).isEqualTo(2L);
        assertThat(dispatchNick(true, false, false, true, false)).isEqualTo(3L);
        assertThat(dispatchNick(true, false, false, false, false)).isEqualTo(4L);
        assertThat(dispatchNick(true, true, true, false, false)).isEqualTo(5L);
        assertThat(dispatchNick(true, true, false, true, false)).isEqualTo(6L);
        assertThat(dispatchNick(true, true, false, false, false)).isEqualTo(7L);
        assertThat(dispatchNick(false, true, true, false, true)).isEqualTo(8L);
        assertThat(dispatchNick(true, false, true, false, true)).isEqualTo(9L);
        assertThat(dispatchNick(true, false, false, true, true)).isEqualTo(10L);
        assertThat(dispatchNick(true, false, false, false, true)).isEqualTo(11L);
        assertThat(dispatchNick(true, true, true, false, true)).isEqualTo(12L);
        assertThat(dispatchNick(true, true, false, true, true)).isEqualTo(13L);
        assertThat(dispatchNick(true, true, false, false, true)).isEqualTo(14L);
    }

    private long dispatchAll(
            final boolean includeReaders,
            final boolean unfilteredType,
            final boolean unfilteredVerified,
            final boolean verified) {
        return repository.countForFindAllAscendingAfter(
                NAME,
                ID,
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

    private long dispatchNick(
            final boolean includeReaders,
            final boolean unfilteredType,
            final boolean unfilteredVerified,
            final boolean verified,
            final boolean reverse) {
        return reverse
                ? repository.countForFindByNickContainingDescendingAfter(
                        NICK, ID, TEXT, includeReaders, "VERIFY_EMAIL", includeReaders, "READER", VIEWER,
                        unfilteredType, TYPE, unfilteredVerified, verified)
                : repository.countForFindByNickContainingAscendingAfter(
                        NICK, ID, TEXT, includeReaders, "VERIFY_EMAIL", includeReaders, "READER", VIEWER,
                        unfilteredType, TYPE, unfilteredVerified, verified);
    }

}
