package com.sajitar.backend.adapter.out.persistence.checker;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.sajitar.backend.domain.model.checker.Checker;

@ExtendWith(MockitoExtension.class)
@DisplayName("CheckerPersistenceAdapter")
class CheckerPersistenceAdapterTest {

    @Mock
    private CheckerJpaRepository jpa;

    private CheckerPersistenceAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new CheckerPersistenceAdapter(jpa);
    }

    @Test
    @DisplayName("save, find e delete delegam ao JPA")
    void delegatesCrud() {
        final var domain = new Checker(
                UUID.fromString("019c1000-a111-7000-8000-111111111111"),
                UUID.fromString("01989bad-6161-7000-0ae9-f440b10578ec"),
                Checker.Type.CHANGE_EMAIL,
                "123456",
                null);
        final var entity = CheckerPersistenceMapper.toEntity(domain);
        when(jpa.save(any(CheckerJpaEntity.class))).thenReturn(entity);
        when(jpa.findById(domain.id())).thenReturn(Optional.of(entity));
        when(jpa.findByProfileIdAndType(domain.profileId(), domain.type())).thenReturn(Optional.of(entity));

        assertThat(adapter.save(domain).id()).isEqualTo(domain.id());
        assertThat(adapter.findById(domain.id())).contains(domain);
        assertThat(adapter.findByProfileIdAndType(domain.profileId(), domain.type())).contains(domain);
        adapter.deleteById(domain.id());
        verify(jpa).deleteById(domain.id());
    }

    @Test
    @DisplayName("findChangePasswordCreatedBefore consulta CHANGE_PASSWORD abaixo do UUIDv7 limite")
    void findChangePasswordCreatedBeforeUsesCutoffUuid() {
        final var cutoff = Instant.parse("2026-09-19T03:00:00Z");
        final var cutoffId = Checker.uuidV7At(cutoff);
        final var checkerId = UUID.fromString("019c1000-a113-7000-8000-333333333333");
        when(jpa.findChangePasswordCreatedBefore(Checker.Type.CHANGE_PASSWORD.name(), cutoffId))
                .thenReturn(List.of(checkerId));

        assertThat(adapter.findChangePasswordCreatedBefore(cutoff)).containsExactly(checkerId);
        verify(jpa).findChangePasswordCreatedBefore(Checker.Type.CHANGE_PASSWORD.name(), cutoffId);
    }

    @Test
    @DisplayName("findChangeEmailCreatedBefore consulta CHANGE_EMAIL abaixo do UUIDv7 limite")
    void findChangeEmailCreatedBeforeUsesCutoffUuid() {
        final var cutoff = Instant.parse("2026-09-19T03:00:00Z");
        final var cutoffId = Checker.uuidV7At(cutoff);
        final var checkerId = UUID.fromString("019c1000-a111-7000-8000-111111111111");
        when(jpa.findChangeEmailCreatedBefore(Checker.Type.CHANGE_EMAIL.name(), cutoffId))
                .thenReturn(List.of(checkerId));

        assertThat(adapter.findChangeEmailCreatedBefore(cutoff)).containsExactly(checkerId);
        verify(jpa).findChangeEmailCreatedBefore(Checker.Type.CHANGE_EMAIL.name(), cutoffId);
    }

    @Test
    @DisplayName("findDeleteProfileCreatedBefore consulta DELETE_PROFILE abaixo do UUIDv7 limite")
    void findDeleteProfileCreatedBeforeUsesCutoffUuid() {
        final var cutoff = Instant.parse("2026-09-19T03:00:00Z");
        final var cutoffId = Checker.uuidV7At(cutoff);
        final var checkerId = UUID.fromString("019c1000-a114-7000-8000-555555555555");
        when(jpa.findDeleteProfileCreatedBefore(Checker.Type.DELETE_PROFILE.name(), cutoffId))
                .thenReturn(List.of(checkerId));

        assertThat(adapter.findDeleteProfileCreatedBefore(cutoff)).containsExactly(checkerId);
        verify(jpa).findDeleteProfileCreatedBefore(Checker.Type.DELETE_PROFILE.name(), cutoffId);
    }

    @Test
    @DisplayName("findSignInCreatedBefore consulta SESSIONS abaixo do UUIDv7 limite")
    void findSignInCreatedBeforeUsesCutoffUuid() {
        final var cutoff = Instant.parse("2026-09-19T03:00:00Z");
        final var cutoffId = Checker.uuidV7At(cutoff);
        final var checkerId = UUID.fromString("019c1000-a115-7000-8000-777777777777");
        when(jpa.findSignInCreatedBefore(Checker.Type.SESSIONS.name(), cutoffId))
                .thenReturn(List.of(checkerId));

        assertThat(adapter.findSignInCreatedBefore(cutoff)).containsExactly(checkerId);
        verify(jpa).findSignInCreatedBefore(Checker.Type.SESSIONS.name(), cutoffId);
    }

}
