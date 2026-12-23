package com.sajitar.backend.adapter.out.persistence.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.invocation.InvocationOnMock;

import com.sajitar.backend.domain.model.checker.Checker;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.model.relationship.Relationship;
import com.sajitar.backend.domain.port.profile.ProfilePageCriteria;
import com.sajitar.backend.domain.port.profile.RelatedProfilePageCriteria;

@DisplayName("ProfilePersistenceAdapter")
class ProfilePersistenceAdapterTest {

    private static final UUID VIEWER_ID = UUID.fromString("550e8400-e29b-41d4-a716-446655440099");

    private static final String READER = Profile.Type.READER.name();

    private ProfileJpaRepository jpa;

    private ProfilePersistenceAdapter adapter;

    @BeforeEach
    void setUp() {
        jpa = mock(ProfileJpaRepository.class, ProfilePersistenceAdapterTest::emptyPages);
        adapter = new ProfilePersistenceAdapter(jpa);
    }

    private static Object emptyPages(final InvocationOnMock invocation) {
        final var method = invocation.getMethod();
        if (method.getDeclaringClass() == Object.class) {
            return switch (method.getName()) {
                case "toString" -> "profileJpaRepository";
                case "hashCode" -> System.identityHashCode(invocation.getMock());
                case "equals" -> invocation.getMock() == invocation.getArgument(0);
                default -> null;
            };
        }
        final var type = method.getReturnType();
        if (List.class.isAssignableFrom(type)) {
            return List.of();
        }
        if (type == long.class) {
            return 0L;
        }
        if (type == boolean.class) {
            return false;
        }
        if (type == String.class) {
            return "puro";
        }
        return null;
    }

    @Test
    @DisplayName("save, find e delete delegam ao JPA")
    void delegatesCrud() {
        final var domain = new Profile(
                UUID.fromString("019c0000-a111-7000-8000-111111111111"),
                Profile.Type.READER,
                "Maria Silva",
                "maria.silva",
                "Uma pessoa criativa e dedicada.",
                LocalDate.parse("1988-01-10"),
                "user@example.com",
                "hashed-password",
                false,
                null);
        final var entity = ProfilePersistenceMapper.toEntity(domain);
        when(jpa.save(any(ProfileJpaEntity.class))).thenReturn(entity);
        when(jpa.findById(domain.id())).thenReturn(Optional.of(entity));
        when(jpa.findByEmail(domain.email())).thenReturn(Optional.of(entity));
        when(jpa.findByNick(domain.nick())).thenReturn(Optional.of(entity));

        assertThat(adapter.save(domain).id()).isEqualTo(domain.id());
        assertThat(adapter.findById(domain.id())).contains(domain);
        assertThat(adapter.findByEmail(domain.email())).contains(domain);
        assertThat(adapter.findByNick(domain.nick())).contains(domain);
        adapter.deleteById(domain.id());
        verify(jpa).deleteById(domain.id());
    }

    @Test
    @DisplayName("findUnverifiedCreatedBefore consulta VERIFY_EMAIL abaixo do UUIDv7 limite")
    void findUnverifiedCreatedBeforeUsesCutoffUuid() {
        final var cutoff = Instant.parse("2026-09-19T03:00:00Z");
        final var cutoffId = ProfilePersistenceAdapter.uuidV7At(cutoff);
        final var profileId = UUID.fromString("01989bad-6161-7000-0ae9-f440b10578ec");
        when(jpa.findUnverifiedCreatedBefore(Checker.Type.VERIFY_EMAIL.name(), cutoffId))
                .thenReturn(List.of(profileId));

        assertThat(adapter.findUnverifiedCreatedBefore(cutoff)).containsExactly(profileId);
        verify(jpa).findUnverifiedCreatedBefore(Checker.Type.VERIFY_EMAIL.name(), cutoffId);
    }

    @Test
    @DisplayName("uuidV7At coloca o instante nos 48 bits e marca versão 7")
    void uuidV7AtEncodesTimestampAndVersion() {
        final var instant = Instant.parse("2026-09-19T03:00:00Z");
        final var id = ProfilePersistenceAdapter.uuidV7At(instant);

        assertThat(id.version()).isEqualTo(7);
        assertThat(id.variant()).isEqualTo(2);
        assertThat(id.getMostSignificantBits() >>> 16).isEqualTo(instant.toEpochMilli());
        assertThat(id.getLeastSignificantBits()).isEqualTo(0x8000000000000000L);
    }

    @Test
    @DisplayName("findPage sem filtro de nome: ASC e DESC com e sem cursor")
    void findPageWithoutNameFilter() {
        final var lastSeenName = "Maria Silva";
        final var lastSeenId = UUID.fromString("019c0000-a111-7000-8000-111111111111");

        assertThat(adapter.findPage(page(null, null, null, 10, false, true))).isEmpty();
        assertThat(adapter.findPage(page(null, lastSeenName, lastSeenId, 2, false, true))).isEmpty();
        assertThat(adapter.findPage(page(null, null, null, 10, true, true))).isEmpty();
        assertThat(adapter.findPage(page(null, lastSeenName, lastSeenId, 2, true, true))).isEmpty();
        verify(jpa).findMasterAllAscending(10, VIEWER_ID);
        verify(jpa).findMasterAllAscendingAfter(2, lastSeenName, lastSeenId, VIEWER_ID);
        verify(jpa).findMasterAllDescending(10, VIEWER_ID);
        verify(jpa).findMasterAllDescendingAfter(2, lastSeenName, lastSeenId, VIEWER_ID);
    }

    @Test
    @DisplayName("findPage com filtro de nome: ASC e DESC com e sem cursor")
    void findPageWithNameFilter() {
        final var name = "Silva";
        final var lastSeenName = "Maria Silva";
        final var lastSeenId = UUID.fromString("019c0000-a111-7000-8000-111111111111");
        when(jpa.purify(name)).thenReturn("silva");

        assertThat(adapter.findPage(page(name, null, null, 10, false, true))).isEmpty();
        assertThat(adapter.findPage(page(name, lastSeenName, lastSeenId, 2, false, true))).isEmpty();
        assertThat(adapter.findPage(page(name, null, null, 10, true, true))).isEmpty();
        assertThat(adapter.findPage(page(name, lastSeenName, lastSeenId, 2, true, true))).isEmpty();
        verify(jpa).findMasterNameAscending(10, "%silva%", VIEWER_ID);
        verify(jpa).findMasterNameAscendingAfter(2, lastSeenName, lastSeenId, "%silva%", VIEWER_ID);
        verify(jpa).findMasterNameDescending(10, "%silva%", VIEWER_ID);
        verify(jpa).findMasterNameDescendingAfter(2, lastSeenName, lastSeenId, "%silva%", VIEWER_ID);
    }

    @Test
    @DisplayName("countAfterCursor com e sem filtro de nome em ASC e DESC")
    void countAfterCursorDirections() {
        final var name = "Silva";
        final var lastSeenName = "Maria Silva";
        final var lastSeenId = UUID.fromString("019c0000-a111-7000-8000-111111111111");
        when(jpa.purify(name)).thenReturn("silva");
        when(jpa.countMasterAllAscendingAfter(lastSeenName, lastSeenId, VIEWER_ID)).thenReturn(2L);
        when(jpa.countMasterAllDescendingAfter(lastSeenName, lastSeenId, VIEWER_ID)).thenReturn(1L);
        when(jpa.countMasterNameAscendingAfter(lastSeenName, lastSeenId, "%silva%", VIEWER_ID)).thenReturn(3L);
        when(jpa.countMasterNameDescendingAfter(lastSeenName, lastSeenId, "%silva%", VIEWER_ID)).thenReturn(4L);

        assertThat(adapter.countAfterCursor(page(null, lastSeenName, lastSeenId, 10, false, true))).isEqualTo(2L);
        assertThat(adapter.countAfterCursor(page(null, lastSeenName, lastSeenId, 10, true, true))).isEqualTo(1L);
        assertThat(adapter.countAfterCursor(page(name, lastSeenName, lastSeenId, 10, false, true))).isEqualTo(3L);
        assertThat(adapter.countAfterCursor(page(name, lastSeenName, lastSeenId, 10, true, true))).isEqualTo(4L);
        verify(jpa).countMasterAllAscendingAfter(lastSeenName, lastSeenId, VIEWER_ID);
        verify(jpa).countMasterAllDescendingAfter(lastSeenName, lastSeenId, VIEWER_ID);
        verify(jpa).countMasterNameAscendingAfter(lastSeenName, lastSeenId, "%silva%", VIEWER_ID);
        verify(jpa).countMasterNameDescendingAfter(lastSeenName, lastSeenId, "%silva%", VIEWER_ID);
    }

    @Test
    @DisplayName("findPage e count passam includeUnverified e includeReaders false")
    void findPageAndCountPassIncludeUnverifiedFalse() {
        final var lastSeenName = "Maria Silva";
        final var lastSeenId = UUID.fromString("019c0000-a111-7000-8000-111111111111");
        when(jpa.countListedAllAscendingAfter(lastSeenName, lastSeenId, VIEWER_ID)).thenReturn(5L);

        assertThat(adapter.findPage(page(null, null, null, 10, false, false))).isEmpty();
        assertThat(adapter.countAfterCursor(page(null, lastSeenName, lastSeenId, 10, false, false))).isEqualTo(5L);
        verify(jpa).findListedAllAscending(10, VIEWER_ID);
        verify(jpa).countListedAllAscendingAfter(lastSeenName, lastSeenId, VIEWER_ID);
    }

    @Test
    @DisplayName("findPage e count passam filtro de type")
    void findPageAndCountPassTypeFilter() {
        final var lastSeenName = "Maria Silva";
        final var lastSeenId = UUID.fromString("019c0000-a111-7000-8000-111111111111");
        final var master = Profile.Type.MASTER.name();
        when(jpa.countTypedAllAscendingAfter(lastSeenName, lastSeenId, master, VIEWER_ID)).thenReturn(1L);

        final var filtered = new ProfilePageCriteria(
                null, null, false, null, null, null, 10, false, true, true, VIEWER_ID, Profile.Type.MASTER, null);
        final var counted = new ProfilePageCriteria(
                null, null, false, lastSeenName, null, lastSeenId, 10, false, true, true, VIEWER_ID, Profile.Type.MASTER, null);
        assertThat(adapter.findPage(filtered)).isEmpty();
        assertThat(adapter.countAfterCursor(counted)).isEqualTo(1L);
        verify(jpa).findTypedAllAscending(10, master, VIEWER_ID);
        verify(jpa).countTypedAllAscendingAfter(lastSeenName, lastSeenId, master, VIEWER_ID);
    }

    @Test
    @DisplayName("findPage e count passam filtro de verified")
    void findPageAndCountPassVerifiedFilter() {
        final var lastSeenName = "Maria Silva";
        final var lastSeenId = UUID.fromString("019c0000-a111-7000-8000-111111111111");
        when(jpa.countMasterAllUnverifiedAscendingAfter(lastSeenName, lastSeenId, VIEWER_ID)).thenReturn(1L);

        final var filtered = new ProfilePageCriteria(
                null, null, false, null, null, null, 10, false, true, true, VIEWER_ID, null, true);
        final var counted = new ProfilePageCriteria(
                null, null, false, lastSeenName, null, lastSeenId, 10, false, true, true, VIEWER_ID, null, false);
        assertThat(adapter.findPage(filtered)).isEmpty();
        assertThat(adapter.countAfterCursor(counted)).isEqualTo(1L);
        verify(jpa).findMasterAllVerifiedAscending(10, VIEWER_ID);
        verify(jpa).countMasterAllUnverifiedAscendingAfter(lastSeenName, lastSeenId, VIEWER_ID);
    }

    @Test
    @DisplayName("findPage e count de nick delegam igualdade, trecho e cursor")
    void findPageAndCountDelegateNickSearch() {
        final var nick = "ada";
        final var lastSeenNick = "ada.lovelace";
        final var lastSeenId = UUID.fromString("019c0000-a111-7000-8000-111111111111");
        final var verifyEmail = Checker.Type.VERIFY_EMAIL.name();
        final var master = Profile.Type.MASTER.name();
        when(jpa.purify(nick)).thenReturn("ada");
        when(jpa.countMasterNickAscendingAfter(lastSeenNick, lastSeenId, "%ada%", VIEWER_ID)).thenReturn(2L);
        when(jpa.countMasterNickDescendingAfter(lastSeenNick, lastSeenId, "%ada%", VIEWER_ID)).thenReturn(3L);

        assertThat(adapter.findPage(nickPage(nick, true, null, null, false))).isEmpty();
        assertThat(adapter.findPage(nickPage(nick, false, null, null, false))).isEmpty();
        assertThat(adapter.findPage(nickPage(nick, false, null, null, true))).isEmpty();
        assertThat(adapter.findPage(nickPage(nick, false, lastSeenNick, lastSeenId, false))).isEmpty();
        assertThat(adapter.findPage(nickPage(nick, false, lastSeenNick, lastSeenId, true))).isEmpty();
        assertThat(adapter.countAfterCursor(nickPage(nick, false, lastSeenNick, lastSeenId, false))).isEqualTo(2L);
        assertThat(adapter.countAfterCursor(nickPage(nick, false, lastSeenNick, lastSeenId, true))).isEqualTo(3L);
        verify(jpa).findByNickEqual(nick, true, verifyEmail, true, READER, VIEWER_ID, true, master, true, false);
        verify(jpa).findMasterNickAscending(10, "%ada%", VIEWER_ID);
        verify(jpa).findMasterNickDescending(10, "%ada%", VIEWER_ID);
        verify(jpa).findMasterNickAscendingAfter(10, lastSeenNick, lastSeenId, "%ada%", VIEWER_ID);
        verify(jpa).findMasterNickDescendingAfter(10, lastSeenNick, lastSeenId, "%ada%", VIEWER_ID);
    }


    @Test
    @DisplayName("countAfterCursor cobre busca, sentido, tipo e verified")
    void countAfterCursorCoversEveryScenario() {
        when(jpa.purify(any())).thenReturn("puro");
        final var id = UUID.fromString("019c0000-a111-7000-8000-111111111111");

        assertThat(adapter.countAfterCursor(counted(null, null, "Maria Silva", null, id, false, false, null, null))).isZero();
        verify(jpa).countListedAllAscendingAfter("Maria Silva", id, VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted(null, null, "Maria Silva", null, id, false, true, null, null))).isZero();
        verify(jpa).countMasterAllAscendingAfter("Maria Silva", id, VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted(null, null, "Maria Silva", null, id, false, true, Profile.Type.WRITER, null))).isZero();
        verify(jpa).countTypedAllAscendingAfter("Maria Silva", id, Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted(null, null, "Maria Silva", null, id, false, true, null, true))).isZero();
        verify(jpa).countMasterAllVerifiedAscendingAfter("Maria Silva", id, VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted(null, null, "Maria Silva", null, id, false, true, Profile.Type.WRITER, true))).isZero();
        verify(jpa).countTypedAllVerifiedAscendingAfter("Maria Silva", id, Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted(null, null, "Maria Silva", null, id, false, true, null, false))).isZero();
        verify(jpa).countMasterAllUnverifiedAscendingAfter("Maria Silva", id, VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted(null, null, "Maria Silva", null, id, false, true, Profile.Type.WRITER, false))).isZero();
        verify(jpa).countTypedAllUnverifiedAscendingAfter("Maria Silva", id, Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted(null, null, "Maria Silva", null, id, true, false, null, null))).isZero();
        verify(jpa).countListedAllDescendingAfter("Maria Silva", id, VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted(null, null, "Maria Silva", null, id, true, true, null, null))).isZero();
        verify(jpa).countMasterAllDescendingAfter("Maria Silva", id, VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted(null, null, "Maria Silva", null, id, true, true, Profile.Type.WRITER, null))).isZero();
        verify(jpa).countTypedAllDescendingAfter("Maria Silva", id, Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted(null, null, "Maria Silva", null, id, true, true, null, true))).isZero();
        verify(jpa).countMasterAllVerifiedDescendingAfter("Maria Silva", id, VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted(null, null, "Maria Silva", null, id, true, true, Profile.Type.WRITER, true))).isZero();
        verify(jpa).countTypedAllVerifiedDescendingAfter("Maria Silva", id, Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted(null, null, "Maria Silva", null, id, true, true, null, false))).isZero();
        verify(jpa).countMasterAllUnverifiedDescendingAfter("Maria Silva", id, VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted(null, null, "Maria Silva", null, id, true, true, Profile.Type.WRITER, false))).isZero();
        verify(jpa).countTypedAllUnverifiedDescendingAfter("Maria Silva", id, Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted("Silva", null, "Maria Silva", null, id, false, false, null, null))).isZero();
        verify(jpa).countListedNameAscendingAfter("Maria Silva", id, "%puro%", VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted("Silva", null, "Maria Silva", null, id, false, true, null, null))).isZero();
        verify(jpa).countMasterNameAscendingAfter("Maria Silva", id, "%puro%", VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted("Silva", null, "Maria Silva", null, id, false, true, Profile.Type.WRITER, null))).isZero();
        verify(jpa).countTypedNameAscendingAfter("Maria Silva", id, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted("Silva", null, "Maria Silva", null, id, false, true, null, true))).isZero();
        verify(jpa).countMasterNameVerifiedAscendingAfter("Maria Silva", id, "%puro%", VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted("Silva", null, "Maria Silva", null, id, false, true, Profile.Type.WRITER, true))).isZero();
        verify(jpa).countTypedNameVerifiedAscendingAfter("Maria Silva", id, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted("Silva", null, "Maria Silva", null, id, false, true, null, false))).isZero();
        verify(jpa).countMasterNameUnverifiedAscendingAfter("Maria Silva", id, "%puro%", VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted("Silva", null, "Maria Silva", null, id, false, true, Profile.Type.WRITER, false))).isZero();
        verify(jpa).countTypedNameUnverifiedAscendingAfter("Maria Silva", id, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted("Silva", null, "Maria Silva", null, id, true, false, null, null))).isZero();
        verify(jpa).countListedNameDescendingAfter("Maria Silva", id, "%puro%", VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted("Silva", null, "Maria Silva", null, id, true, true, null, null))).isZero();
        verify(jpa).countMasterNameDescendingAfter("Maria Silva", id, "%puro%", VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted("Silva", null, "Maria Silva", null, id, true, true, Profile.Type.WRITER, null))).isZero();
        verify(jpa).countTypedNameDescendingAfter("Maria Silva", id, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted("Silva", null, "Maria Silva", null, id, true, true, null, true))).isZero();
        verify(jpa).countMasterNameVerifiedDescendingAfter("Maria Silva", id, "%puro%", VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted("Silva", null, "Maria Silva", null, id, true, true, Profile.Type.WRITER, true))).isZero();
        verify(jpa).countTypedNameVerifiedDescendingAfter("Maria Silva", id, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted("Silva", null, "Maria Silva", null, id, true, true, null, false))).isZero();
        verify(jpa).countMasterNameUnverifiedDescendingAfter("Maria Silva", id, "%puro%", VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted("Silva", null, "Maria Silva", null, id, true, true, Profile.Type.WRITER, false))).isZero();
        verify(jpa).countTypedNameUnverifiedDescendingAfter("Maria Silva", id, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted(null, "ada", null, "ada.lovelace", id, false, false, null, null))).isZero();
        verify(jpa).countListedNickAscendingAfter("ada.lovelace", id, "%puro%", VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted(null, "ada", null, "ada.lovelace", id, false, true, null, null))).isZero();
        verify(jpa).countMasterNickAscendingAfter("ada.lovelace", id, "%puro%", VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted(null, "ada", null, "ada.lovelace", id, false, true, Profile.Type.WRITER, null))).isZero();
        verify(jpa).countTypedNickAscendingAfter("ada.lovelace", id, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted(null, "ada", null, "ada.lovelace", id, false, true, null, true))).isZero();
        verify(jpa).countMasterNickVerifiedAscendingAfter("ada.lovelace", id, "%puro%", VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted(null, "ada", null, "ada.lovelace", id, false, true, Profile.Type.WRITER, true))).isZero();
        verify(jpa).countTypedNickVerifiedAscendingAfter("ada.lovelace", id, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted(null, "ada", null, "ada.lovelace", id, false, true, null, false))).isZero();
        verify(jpa).countMasterNickUnverifiedAscendingAfter("ada.lovelace", id, "%puro%", VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted(null, "ada", null, "ada.lovelace", id, false, true, Profile.Type.WRITER, false))).isZero();
        verify(jpa).countTypedNickUnverifiedAscendingAfter("ada.lovelace", id, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted(null, "ada", null, "ada.lovelace", id, true, false, null, null))).isZero();
        verify(jpa).countListedNickDescendingAfter("ada.lovelace", id, "%puro%", VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted(null, "ada", null, "ada.lovelace", id, true, true, null, null))).isZero();
        verify(jpa).countMasterNickDescendingAfter("ada.lovelace", id, "%puro%", VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted(null, "ada", null, "ada.lovelace", id, true, true, Profile.Type.WRITER, null))).isZero();
        verify(jpa).countTypedNickDescendingAfter("ada.lovelace", id, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted(null, "ada", null, "ada.lovelace", id, true, true, null, true))).isZero();
        verify(jpa).countMasterNickVerifiedDescendingAfter("ada.lovelace", id, "%puro%", VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted(null, "ada", null, "ada.lovelace", id, true, true, Profile.Type.WRITER, true))).isZero();
        verify(jpa).countTypedNickVerifiedDescendingAfter("ada.lovelace", id, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted(null, "ada", null, "ada.lovelace", id, true, true, null, false))).isZero();
        verify(jpa).countMasterNickUnverifiedDescendingAfter("ada.lovelace", id, "%puro%", VIEWER_ID);
        assertThat(adapter.countAfterCursor(counted(null, "ada", null, "ada.lovelace", id, true, true, Profile.Type.WRITER, false))).isZero();
        verify(jpa).countTypedNickUnverifiedDescendingAfter("ada.lovelace", id, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
    }


    @Test
    @DisplayName("findPage escolhe o @Query do cenário")
    void findPageChoosesScenarioQuery() {
        final var id = UUID.fromString("019c0000-a111-7000-8000-111111111111");
        when(jpa.purify(any())).thenReturn("puro");

        assertThat(adapter.findPage(counted(null, null, null, null, null, false, false, null, null))).isEmpty();
        verify(jpa).findListedAllAscending(10, VIEWER_ID);
        assertThat(adapter.findPage(counted(null, null, "Maria Silva", null, id, false, false, null, null))).isEmpty();
        verify(jpa).findListedAllAscendingAfter(10, "Maria Silva", id, VIEWER_ID);
        assertThat(adapter.findPage(counted(null, null, null, null, null, true, false, null, null))).isEmpty();
        verify(jpa).findListedAllDescending(10, VIEWER_ID);
        assertThat(adapter.findPage(counted(null, null, "Maria Silva", null, id, true, false, null, null))).isEmpty();
        verify(jpa).findListedAllDescendingAfter(10, "Maria Silva", id, VIEWER_ID);
        assertThat(adapter.findPage(counted(null, null, null, null, null, false, true, null, null))).isEmpty();
        verify(jpa).findMasterAllAscending(10, VIEWER_ID);
        assertThat(adapter.findPage(counted(null, null, "Maria Silva", null, id, false, true, null, null))).isEmpty();
        verify(jpa).findMasterAllAscendingAfter(10, "Maria Silva", id, VIEWER_ID);
        assertThat(adapter.findPage(counted(null, null, null, null, null, true, true, null, null))).isEmpty();
        verify(jpa).findMasterAllDescending(10, VIEWER_ID);
        assertThat(adapter.findPage(counted(null, null, "Maria Silva", null, id, true, true, null, null))).isEmpty();
        verify(jpa).findMasterAllDescendingAfter(10, "Maria Silva", id, VIEWER_ID);
        assertThat(adapter.findPage(counted(null, null, null, null, null, false, true, null, true))).isEmpty();
        verify(jpa).findMasterAllVerifiedAscending(10, VIEWER_ID);
        assertThat(adapter.findPage(counted(null, null, "Maria Silva", null, id, false, true, null, true))).isEmpty();
        verify(jpa).findMasterAllVerifiedAscendingAfter(10, "Maria Silva", id, VIEWER_ID);
        assertThat(adapter.findPage(counted(null, null, null, null, null, true, true, null, true))).isEmpty();
        verify(jpa).findMasterAllVerifiedDescending(10, VIEWER_ID);
        assertThat(adapter.findPage(counted(null, null, "Maria Silva", null, id, true, true, null, true))).isEmpty();
        verify(jpa).findMasterAllVerifiedDescendingAfter(10, "Maria Silva", id, VIEWER_ID);
        assertThat(adapter.findPage(counted(null, null, null, null, null, false, true, null, false))).isEmpty();
        verify(jpa).findMasterAllUnverifiedAscending(10, VIEWER_ID);
        assertThat(adapter.findPage(counted(null, null, "Maria Silva", null, id, false, true, null, false))).isEmpty();
        verify(jpa).findMasterAllUnverifiedAscendingAfter(10, "Maria Silva", id, VIEWER_ID);
        assertThat(adapter.findPage(counted(null, null, null, null, null, true, true, null, false))).isEmpty();
        verify(jpa).findMasterAllUnverifiedDescending(10, VIEWER_ID);
        assertThat(adapter.findPage(counted(null, null, "Maria Silva", null, id, true, true, null, false))).isEmpty();
        verify(jpa).findMasterAllUnverifiedDescendingAfter(10, "Maria Silva", id, VIEWER_ID);
        assertThat(adapter.findPage(counted(null, null, null, null, null, false, true, Profile.Type.WRITER, null))).isEmpty();
        verify(jpa).findTypedAllAscending(10, Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted(null, null, "Maria Silva", null, id, false, true, Profile.Type.WRITER, null))).isEmpty();
        verify(jpa).findTypedAllAscendingAfter(10, "Maria Silva", id, Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted(null, null, null, null, null, true, true, Profile.Type.WRITER, null))).isEmpty();
        verify(jpa).findTypedAllDescending(10, Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted(null, null, "Maria Silva", null, id, true, true, Profile.Type.WRITER, null))).isEmpty();
        verify(jpa).findTypedAllDescendingAfter(10, "Maria Silva", id, Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted(null, null, null, null, null, false, true, Profile.Type.WRITER, true))).isEmpty();
        verify(jpa).findTypedAllVerifiedAscending(10, Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted(null, null, "Maria Silva", null, id, false, true, Profile.Type.WRITER, true))).isEmpty();
        verify(jpa).findTypedAllVerifiedAscendingAfter(10, "Maria Silva", id, Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted(null, null, null, null, null, true, true, Profile.Type.WRITER, true))).isEmpty();
        verify(jpa).findTypedAllVerifiedDescending(10, Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted(null, null, "Maria Silva", null, id, true, true, Profile.Type.WRITER, true))).isEmpty();
        verify(jpa).findTypedAllVerifiedDescendingAfter(10, "Maria Silva", id, Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted(null, null, null, null, null, false, true, Profile.Type.WRITER, false))).isEmpty();
        verify(jpa).findTypedAllUnverifiedAscending(10, Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted(null, null, "Maria Silva", null, id, false, true, Profile.Type.WRITER, false))).isEmpty();
        verify(jpa).findTypedAllUnverifiedAscendingAfter(10, "Maria Silva", id, Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted(null, null, null, null, null, true, true, Profile.Type.WRITER, false))).isEmpty();
        verify(jpa).findTypedAllUnverifiedDescending(10, Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted(null, null, "Maria Silva", null, id, true, true, Profile.Type.WRITER, false))).isEmpty();
        verify(jpa).findTypedAllUnverifiedDescendingAfter(10, "Maria Silva", id, Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, null, null, null, false, false, null, null))).isEmpty();
        verify(jpa).findListedNameAscending(10, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, "Maria Silva", null, id, false, false, null, null))).isEmpty();
        verify(jpa).findListedNameAscendingAfter(10, "Maria Silva", id, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, null, null, null, true, false, null, null))).isEmpty();
        verify(jpa).findListedNameDescending(10, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, "Maria Silva", null, id, true, false, null, null))).isEmpty();
        verify(jpa).findListedNameDescendingAfter(10, "Maria Silva", id, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, null, null, null, false, true, null, null))).isEmpty();
        verify(jpa).findMasterNameAscending(10, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, "Maria Silva", null, id, false, true, null, null))).isEmpty();
        verify(jpa).findMasterNameAscendingAfter(10, "Maria Silva", id, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, null, null, null, true, true, null, null))).isEmpty();
        verify(jpa).findMasterNameDescending(10, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, "Maria Silva", null, id, true, true, null, null))).isEmpty();
        verify(jpa).findMasterNameDescendingAfter(10, "Maria Silva", id, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, null, null, null, false, true, null, true))).isEmpty();
        verify(jpa).findMasterNameVerifiedAscending(10, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, "Maria Silva", null, id, false, true, null, true))).isEmpty();
        verify(jpa).findMasterNameVerifiedAscendingAfter(10, "Maria Silva", id, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, null, null, null, true, true, null, true))).isEmpty();
        verify(jpa).findMasterNameVerifiedDescending(10, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, "Maria Silva", null, id, true, true, null, true))).isEmpty();
        verify(jpa).findMasterNameVerifiedDescendingAfter(10, "Maria Silva", id, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, null, null, null, false, true, null, false))).isEmpty();
        verify(jpa).findMasterNameUnverifiedAscending(10, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, "Maria Silva", null, id, false, true, null, false))).isEmpty();
        verify(jpa).findMasterNameUnverifiedAscendingAfter(10, "Maria Silva", id, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, null, null, null, true, true, null, false))).isEmpty();
        verify(jpa).findMasterNameUnverifiedDescending(10, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, "Maria Silva", null, id, true, true, null, false))).isEmpty();
        verify(jpa).findMasterNameUnverifiedDescendingAfter(10, "Maria Silva", id, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, null, null, null, false, true, Profile.Type.WRITER, null))).isEmpty();
        verify(jpa).findTypedNameAscending(10, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, "Maria Silva", null, id, false, true, Profile.Type.WRITER, null))).isEmpty();
        verify(jpa).findTypedNameAscendingAfter(10, "Maria Silva", id, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, null, null, null, true, true, Profile.Type.WRITER, null))).isEmpty();
        verify(jpa).findTypedNameDescending(10, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, "Maria Silva", null, id, true, true, Profile.Type.WRITER, null))).isEmpty();
        verify(jpa).findTypedNameDescendingAfter(10, "Maria Silva", id, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, null, null, null, false, true, Profile.Type.WRITER, true))).isEmpty();
        verify(jpa).findTypedNameVerifiedAscending(10, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, "Maria Silva", null, id, false, true, Profile.Type.WRITER, true))).isEmpty();
        verify(jpa).findTypedNameVerifiedAscendingAfter(10, "Maria Silva", id, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, null, null, null, true, true, Profile.Type.WRITER, true))).isEmpty();
        verify(jpa).findTypedNameVerifiedDescending(10, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, "Maria Silva", null, id, true, true, Profile.Type.WRITER, true))).isEmpty();
        verify(jpa).findTypedNameVerifiedDescendingAfter(10, "Maria Silva", id, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, null, null, null, false, true, Profile.Type.WRITER, false))).isEmpty();
        verify(jpa).findTypedNameUnverifiedAscending(10, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, "Maria Silva", null, id, false, true, Profile.Type.WRITER, false))).isEmpty();
        verify(jpa).findTypedNameUnverifiedAscendingAfter(10, "Maria Silva", id, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, null, null, null, true, true, Profile.Type.WRITER, false))).isEmpty();
        verify(jpa).findTypedNameUnverifiedDescending(10, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted("Silva", null, "Maria Silva", null, id, true, true, Profile.Type.WRITER, false))).isEmpty();
        verify(jpa).findTypedNameUnverifiedDescendingAfter(10, "Maria Silva", id, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, null, null, false, false, null, null))).isEmpty();
        verify(jpa).findListedNickAscending(10, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, "ada.lovelace", id, false, false, null, null))).isEmpty();
        verify(jpa).findListedNickAscendingAfter(10, "ada.lovelace", id, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, null, null, true, false, null, null))).isEmpty();
        verify(jpa).findListedNickDescending(10, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, "ada.lovelace", id, true, false, null, null))).isEmpty();
        verify(jpa).findListedNickDescendingAfter(10, "ada.lovelace", id, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, null, null, false, true, null, null))).isEmpty();
        verify(jpa).findMasterNickAscending(10, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, "ada.lovelace", id, false, true, null, null))).isEmpty();
        verify(jpa).findMasterNickAscendingAfter(10, "ada.lovelace", id, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, null, null, true, true, null, null))).isEmpty();
        verify(jpa).findMasterNickDescending(10, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, "ada.lovelace", id, true, true, null, null))).isEmpty();
        verify(jpa).findMasterNickDescendingAfter(10, "ada.lovelace", id, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, null, null, false, true, null, true))).isEmpty();
        verify(jpa).findMasterNickVerifiedAscending(10, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, "ada.lovelace", id, false, true, null, true))).isEmpty();
        verify(jpa).findMasterNickVerifiedAscendingAfter(10, "ada.lovelace", id, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, null, null, true, true, null, true))).isEmpty();
        verify(jpa).findMasterNickVerifiedDescending(10, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, "ada.lovelace", id, true, true, null, true))).isEmpty();
        verify(jpa).findMasterNickVerifiedDescendingAfter(10, "ada.lovelace", id, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, null, null, false, true, null, false))).isEmpty();
        verify(jpa).findMasterNickUnverifiedAscending(10, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, "ada.lovelace", id, false, true, null, false))).isEmpty();
        verify(jpa).findMasterNickUnverifiedAscendingAfter(10, "ada.lovelace", id, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, null, null, true, true, null, false))).isEmpty();
        verify(jpa).findMasterNickUnverifiedDescending(10, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, "ada.lovelace", id, true, true, null, false))).isEmpty();
        verify(jpa).findMasterNickUnverifiedDescendingAfter(10, "ada.lovelace", id, "%puro%", VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, null, null, false, true, Profile.Type.WRITER, null))).isEmpty();
        verify(jpa).findTypedNickAscending(10, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, "ada.lovelace", id, false, true, Profile.Type.WRITER, null))).isEmpty();
        verify(jpa).findTypedNickAscendingAfter(10, "ada.lovelace", id, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, null, null, true, true, Profile.Type.WRITER, null))).isEmpty();
        verify(jpa).findTypedNickDescending(10, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, "ada.lovelace", id, true, true, Profile.Type.WRITER, null))).isEmpty();
        verify(jpa).findTypedNickDescendingAfter(10, "ada.lovelace", id, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, null, null, false, true, Profile.Type.WRITER, true))).isEmpty();
        verify(jpa).findTypedNickVerifiedAscending(10, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, "ada.lovelace", id, false, true, Profile.Type.WRITER, true))).isEmpty();
        verify(jpa).findTypedNickVerifiedAscendingAfter(10, "ada.lovelace", id, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, null, null, true, true, Profile.Type.WRITER, true))).isEmpty();
        verify(jpa).findTypedNickVerifiedDescending(10, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, "ada.lovelace", id, true, true, Profile.Type.WRITER, true))).isEmpty();
        verify(jpa).findTypedNickVerifiedDescendingAfter(10, "ada.lovelace", id, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, null, null, false, true, Profile.Type.WRITER, false))).isEmpty();
        verify(jpa).findTypedNickUnverifiedAscending(10, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, "ada.lovelace", id, false, true, Profile.Type.WRITER, false))).isEmpty();
        verify(jpa).findTypedNickUnverifiedAscendingAfter(10, "ada.lovelace", id, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, null, null, true, true, Profile.Type.WRITER, false))).isEmpty();
        verify(jpa).findTypedNickUnverifiedDescending(10, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);
        assertThat(adapter.findPage(counted(null, "ada", null, "ada.lovelace", id, true, true, Profile.Type.WRITER, false))).isEmpty();
        verify(jpa).findTypedNickUnverifiedDescendingAfter(10, "ada.lovelace", id, "%puro%", Profile.Type.WRITER.name(), VIEWER_ID);

        assertThat(adapter.findPage(exactPage(null, null))).isEmpty();
        verify(jpa).findByNickEqual("ada", true, Checker.Type.VERIFY_EMAIL.name(), true, READER, VIEWER_ID, true, Profile.Type.MASTER.name(), true, false);
        assertThat(adapter.findPage(exactPage(Profile.Type.WRITER, true))).isEmpty();
        verify(jpa).findByNickEqual("ada", true, Checker.Type.VERIFY_EMAIL.name(), true, READER, VIEWER_ID, false, Profile.Type.WRITER.name(), false, true);
        assertThat(adapter.findPage(exactPage(Profile.Type.READER, false))).isEmpty();
        verify(jpa).findByNickEqual("ada", true, Checker.Type.VERIFY_EMAIL.name(), true, READER, VIEWER_ID, false, Profile.Type.READER.name(), false, false);
    }

    @Test
    @DisplayName("perfis ligados repassam papel, filtros, cursor e sentido")
    void relatedPagePassesRoleFiltersCursorAndDirection() {
        final var id = UUID.fromString("019c0000-a111-7000-8000-111111111111");
        final var absent = new UUID(0L, 0L);
        final var entity = ProfilePersistenceMapper.toEntity(new Profile(
                id,
                Profile.Type.WRITER,
                "Maria Silva",
                "maria.silva",
                "Uma pessoa criativa e dedicada.",
                java.time.LocalDate.parse("1988-01-10"),
                "user@example.com",
                "hashed-password",
                false,
                null));
        when(jpa.findRelated(
                eq(id), eq(false), eq(true), eq(VIEWER_ID), eq(true), eq(true), eq(true),
                eq(false), eq(Profile.Type.READER.name()), eq(false), eq(Relationship.Type.ACCEPTED.name()),
                eq(false), eq("%puro%"), eq(true), eq("%"), eq(true), eq(""),
                eq(false), eq("Maria Silva"), eq(true), eq(""), eq(id),
                eq(false), eq(true), eq(false), eq(true), eq(10))).thenReturn(List.of(entity));

        assertThat(adapter.findRelatedPage(related(
                false, Relationship.Type.ACCEPTED, Profile.Type.READER, "Silva", null, false,
                "Maria Silva", null, id, true, true, true))).containsExactly(
                        ProfilePersistenceMapper.toDomain(entity));

        assertThat(adapter.findRelatedPage(related(
                true, null, null, null, null, false, null, null, null, false, false, false))).isEmpty();
        verify(jpa).findRelated(
                eq(id), eq(true), eq(false), eq(VIEWER_ID), eq(false), eq(false), eq(false),
                eq(true), eq(Profile.Type.MASTER.name()), eq(true), eq(Relationship.Type.PENDING.name()),
                eq(true), eq("%"), eq(true), eq("%"), eq(true), eq(""),
                eq(true), eq(""), eq(true), eq(""), eq(absent),
                eq(true), eq(false), eq(false), eq(true), eq(10));

        assertThat(adapter.findRelatedPage(related(
                true, null, null, null, "ada", false, null, "ada.lovelace", id, false, false, false))).isEmpty();
        verify(jpa).findRelated(
                eq(id), eq(true), eq(false), eq(VIEWER_ID), eq(false), eq(false), eq(false),
                eq(true), eq(Profile.Type.MASTER.name()), eq(true), eq(Relationship.Type.PENDING.name()),
                eq(true), eq("%"), eq(false), eq("%puro%"), eq(true), eq("ada"),
                eq(true), eq(""), eq(false), eq("ada.lovelace"), eq(id),
                eq(true), eq(false), eq(true), eq(false), eq(10));

        assertThat(adapter.findRelatedPage(related(
                false, null, null, null, "ada", true, null, null, null, true, true, true))).isEmpty();
        verify(jpa).findRelated(
                eq(id), eq(false), eq(true), eq(VIEWER_ID), eq(true), eq(true), eq(true),
                eq(true), eq(Profile.Type.MASTER.name()), eq(true), eq(Relationship.Type.PENDING.name()),
                eq(true), eq("%"), eq(true), eq("%"), eq(false), eq("ada"),
                eq(true), eq(""), eq(true), eq(""), eq(absent),
                eq(false), eq(true), eq(false), eq(true), eq(10));

        when(jpa.countRelated(
                eq(id), eq(true), eq(false), eq(VIEWER_ID), eq(false), eq(false), eq(false),
                eq(true), eq(Profile.Type.MASTER.name()), eq(true), eq(Relationship.Type.PENDING.name()),
                eq(true), eq("%"), eq(true), eq("%"), eq(true), eq(""),
                eq(true), eq(""), eq(true), eq(""), eq(absent),
                eq(true), eq(false))).thenReturn(4L);
        assertThat(adapter.countRelatedAfterCursor(related(
                true, null, null, null, null, false, null, null, null, false, false, false))).isEqualTo(4L);
    }

    private static RelatedProfilePageCriteria related(
            final boolean origin,
            final Relationship.Type relationshipType,
            final Profile.Type profileType,
            final String name,
            final String nick,
            final boolean exact,
            final String lastSeenName,
            final String lastSeenNick,
            final UUID lastSeenId,
            final boolean reverse,
            final boolean unverified,
            final boolean readers) {
        return new RelatedProfilePageCriteria(
                UUID.fromString("019c0000-a111-7000-8000-111111111111"),
                origin,
                relationshipType,
                profileType,
                name,
                nick,
                exact,
                lastSeenName,
                lastSeenNick,
                lastSeenId,
                10,
                reverse,
                unverified,
                readers,
                VIEWER_ID);
    }

    private static ProfilePageCriteria counted(
            final String name,
            final String nick,
            final String lastSeenName,
            final String lastSeenNick,
            final UUID lastSeenId,
            final boolean reverse,
            final boolean readers,
            final Profile.Type type,
            final Boolean verified) {
        return new ProfilePageCriteria(
                name,
                nick,
                false,
                lastSeenName,
                lastSeenNick,
                lastSeenId,
                10,
                reverse,
                readers,
                readers,
                VIEWER_ID,
                type,
                verified);
    }

    private static ProfilePageCriteria exactPage(final Profile.Type type, final Boolean verified) {
        return new ProfilePageCriteria(
                null, "ada", true, null, null, null, 10, false, true, true, VIEWER_ID, type, verified);
    }

    private static ProfilePageCriteria nickPage(
            final String nick,
            final boolean exact,
            final String lastSeenNick,
            final UUID lastSeenId,
            final boolean reverse) {
        return new ProfilePageCriteria(
                null, nick, exact, null, lastSeenNick, lastSeenId, 10, reverse, true, true, VIEWER_ID, null, null);
    }

    private static ProfilePageCriteria page(
            final String name,
            final String lastSeenName,
            final UUID lastSeenId,
            final int limit,
            final boolean reverse,
            final boolean include) {
        return new ProfilePageCriteria(
                name,
                null,
                false,
                lastSeenName,
                null,
                lastSeenId,
                limit,
                reverse,
                include,
                include,
                VIEWER_ID,
                null,
                null);
    }

}
