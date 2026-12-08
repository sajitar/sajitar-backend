package com.sajitar.backend.adapter.out.persistence.profile;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.sajitar.backend.domain.model.profile.Profile;

@DisplayName("ProfilePersistenceMapper")
class ProfilePersistenceMapperTest {

    @Test
    @DisplayName("toEntity e toDomain preservam os campos")
    void roundTrip() {
        final var domain = new Profile(
                UUID.fromString("019c0000-a111-7000-8000-111111111111"),
                Profile.Type.WRITER,
                "Maria Silva",
                "maria.silva",
                "Uma pessoa criativa e dedicada.",
                LocalDate.parse("1988-01-10"),
                "user@example.com",
                "hashed-password",
                false,
                UUID.fromString("019c6000-a111-7000-8000-aaaaaaaaaaaa"));

        final var entity = ProfilePersistenceMapper.toEntity(domain);
        assertThat(entity.getId()).isEqualTo(domain.id());
        assertThat(entity.getType()).isEqualTo(domain.type());
        assertThat(entity.getName()).isEqualTo(domain.name());
        assertThat(entity.getNick()).isEqualTo(domain.nick());
        assertThat(entity.getDescription()).isEqualTo(domain.description());
        assertThat(entity.getBirthday()).isEqualTo(domain.birthday());
        assertThat(entity.getEmail()).isEqualTo(domain.email());
        assertThat(entity.getPassword()).isEqualTo(domain.password());
        assertThat(entity.isTwoFactor()).isEqualTo(domain.twoFactor());
        assertThat(entity.getTermId()).isEqualTo(domain.termId());

        final var back = ProfilePersistenceMapper.toDomain(entity);
        assertThat(back.id()).isEqualTo(domain.id());
        assertThat(back.type()).isEqualTo(domain.type());
        assertThat(back.name()).isEqualTo(domain.name());
        assertThat(back.nick()).isEqualTo(domain.nick());
        assertThat(back.description()).isEqualTo(domain.description());
        assertThat(back.birthday()).isEqualTo(domain.birthday());
        assertThat(back.email()).isEqualTo(domain.email());
        assertThat(back.password()).isEqualTo(domain.password());
        assertThat(back.twoFactor()).isEqualTo(domain.twoFactor());
        assertThat(back.termId()).isEqualTo(domain.termId());
    }

}
