package com.sajitar.backend.adapter.in.web.contract.profile;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.sajitar.backend.application.page.Page;
import com.sajitar.backend.domain.model.profile.Profile;

import tools.jackson.databind.json.JsonMapper;

@DisplayName("ProfileResponse")
class ProfileResponseTest {

    @Test
    @DisplayName("summary from copia id, name e description")
    void summaryFromCopiesAttributes() {
        final var profile = new Profile(
                UUID.fromString("550e8400-e29b-41d4-a716-446655440000"),
                Profile.Type.WRITER,
                "Maria Silva",
                "maria.silva",
                "Uma pessoa criativa e dedicada.",
                LocalDate.parse("1988-01-10"),
                "user@example.com",
                "hashed-password",
                false,
                null);

        final var response = ProfileSummaryResponse.from(profile);

        assertThat(response.id()).isEqualTo(profile.id());
        assertThat(response.type()).isEqualTo(profile.type());
        assertThat(response.name()).isEqualTo(profile.name());
        assertThat(response.nick()).isEqualTo(profile.nick());
        assertThat(response.description()).isEqualTo(profile.description());
    }

    @Test
    @DisplayName("details from copia campos de leitura sem senha")
    void detailsFromCopiesReadableAttributesWithoutPassword() {
        final var profile = new Profile(
                UUID.fromString("550e8400-e29b-41d4-a716-446655440000"),
                Profile.Type.WRITER,
                "Maria Silva",
                "maria.silva",
                "Uma pessoa criativa e dedicada.",
                LocalDate.parse("1988-01-10"),
                "user@example.com",
                "hashed-password",
                false,
                null);

        final var response = ProfileDetailsResponse.from(profile);

        assertThat(response.id()).isEqualTo(profile.id());
        assertThat(response.type()).isEqualTo(profile.type());
        assertThat(response.name()).isEqualTo(profile.name());
        assertThat(response.nick()).isEqualTo(profile.nick());
        assertThat(response.description()).isEqualTo(profile.description());
        assertThat(response.birthday()).isEqualTo(profile.birthday());
        assertThat(response.email()).isEqualTo(profile.email());
        assertThat(response.twoFactor()).isFalse();
        assertThat(response.termId()).isNull();
    }

    @Test
    @DisplayName("details omite termId nulo e envia termId preenchido")
    void detailsJsonOmitsNullTermId() throws Exception {
        final var mapper = JsonMapper.builder().build();
        final var withoutTerm = ProfileDetailsResponse.from(new Profile(
                UUID.fromString("550e8400-e29b-41d4-a716-446655440000"),
                Profile.Type.WRITER,
                "Maria Silva",
                "maria.silva",
                "Uma pessoa criativa e dedicada.",
                LocalDate.parse("1988-01-10"),
                "user@example.com",
                "hashed-password",
                false,
                null));
        final var withTerm = ProfileDetailsResponse.from(new Profile(
                UUID.fromString("550e8400-e29b-41d4-a716-446655440000"),
                Profile.Type.READER,
                "Maria Silva",
                "maria.silva",
                "Uma pessoa criativa e dedicada.",
                LocalDate.parse("1988-01-10"),
                "user@example.com",
                "hashed-password",
                false,
                UUID.fromString("019c6000-a111-7000-8000-aaaaaaaaaaaa")));

        assertThat(mapper.readTree(mapper.writeValueAsString(withoutTerm)).has("termId")).isFalse();
        assertThat(mapper.readTree(mapper.writeValueAsString(withTerm)).get("termId").asString())
                .isEqualTo("019c6000-a111-7000-8000-aaaaaaaaaaaa");
    }

    @Test
    @DisplayName("página copia content e metadados de Page")
    void pageFromCopiesPage() {
        final var profile = new Profile(
                UUID.fromString("550e8400-e29b-41d4-a716-446655440000"),
                Profile.Type.WRITER,
                "Maria Silva",
                "maria.silva",
                "Uma pessoa criativa e dedicada.",
                LocalDate.parse("1988-01-10"),
                "user@example.com",
                "hashed-password",
                false,
                null);
        final var response = ProfilePageResponse.from(new Page<>(List.of(profile), 1, 2, false));
        assertThat(response.content()).hasSize(1);
        assertThat(response.content().getFirst().id()).isEqualTo(profile.id());
        assertThat(response.content().getFirst().type()).isEqualTo(profile.type());
        assertThat(response.content().getFirst().name()).isEqualTo(profile.name());
        assertThat(response.content().getFirst().nick()).isEqualTo(profile.nick());
        assertThat(response.content().getFirst().description()).isEqualTo(profile.description());
        assertThat(response.precedingElements()).isEqualTo(1);
        assertThat(response.followingElements()).isEqualTo(2);
        assertThat(response.reverse()).isFalse();
    }

    @Test
    @DisplayName("UpdateProfileRequest ignora e-mail extra")
    void updateProfileRequestIgnoresUnknownEmail() {
        final var request = JsonMapper.builder().build().readValue(
                """
                        {"type":"MASTER","name":"Maria Silva","nick":"maria.silva","description":"Uma pessoa criativa e dedicada.","birthday":"1988-01-10","twoFactor":true,"email":"bruno@example.com"}
                        """,
                UpdateProfileRequest.class);

        final var command = request.toCommand(
                UUID.fromString("550e8400-e29b-41d4-a716-446655440000"), "203.0.113.10");
        assertThat(command.name()).isEqualTo("Maria Silva");
        assertThat(command.nick()).isEqualTo("maria.silva");
        assertThat(command.type()).isEqualTo(Profile.Type.MASTER);
        assertThat(command.description()).isEqualTo("Uma pessoa criativa e dedicada.");
        assertThat(command.birthday()).isEqualTo(LocalDate.parse("1988-01-10"));
        assertThat(command.twoFactor()).isTrue();
        assertThat(command.password()).isNull();
        assertThat(command.address()).isEqualTo("203.0.113.10");
    }

    @Test
    @DisplayName("UpdateProfileRequest mapeia password e endereço")
    void updateProfileRequestMapsPasswordAndAddress() {
        final var request = JsonMapper.builder().build().readValue(
                """
                        {"type":"WRITER","name":"Maria Silva","nick":"maria.silva","description":"Uma pessoa criativa e dedicada.","birthday":"1988-01-10","twoFactor":false,"password":"senhaSegura1"}
                        """,
                UpdateProfileRequest.class);

        final var command = request.toCommand(
                UUID.fromString("550e8400-e29b-41d4-a716-446655440000"), "203.0.113.10");
        assertThat(command.password()).isEqualTo("senhaSegura1");
        assertThat(command.address()).isEqualTo("203.0.113.10");
        assertThat(command.type()).isEqualTo(Profile.Type.WRITER);
    }

    @Test
    @DisplayName("PatchProfileRequest mapeia password e endereço")
    void patchProfileRequestMapsPasswordAndAddress() {
        final var request = JsonMapper.builder().build().readValue(
                """
                        {"type":"MASTER","password":"senhaSegura1"}
                        """,
                PatchProfileRequest.class);

        final var command = request.toCommand(
                UUID.fromString("550e8400-e29b-41d4-a716-446655440000"), "203.0.113.10");
        assertThat(command.type()).isEqualTo(Profile.Type.MASTER);
        assertThat(command.password()).isEqualTo("senhaSegura1");
        assertThat(command.address()).isEqualTo("203.0.113.10");
    }

    @Test
    @DisplayName("PasswordChangeRequest mapeia o perfil da sessão e o endereço")
    void changeOwnPasswordRequestBecomesCommand() {
        final var profileId = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");
        final var command = new PasswordChangeRequest("senhaAtual12", "senhaNovaSegura1", true)
                .toCommand(profileId, "203.0.113.10");

        assertThat(command.profileId()).isEqualTo(profileId);
        assertThat(command.currentPassword()).isEqualTo("senhaAtual12");
        assertThat(command.newPassword()).isEqualTo("senhaNovaSegura1");
        assertThat(command.signoutAllSessions()).isTrue();
        assertThat(command.address()).isEqualTo("203.0.113.10");
    }

    @Test
    @DisplayName("PasswordChangeRequest sem signoutAllSessions mapeia false")
    void changeOwnPasswordRequestOmitsSignoutAllSessionsAsFalse() {
        final var request = JsonMapper.builder().build().readValue(
                """
                        {"currentPassword":"senhaAtual12","newPassword":"senhaNovaSegura1"}
                        """,
                PasswordChangeRequest.class);

        assertThat(request.signoutAllSessions()).isFalse();
        assertThat(request.toCommand(UUID.randomUUID(), "203.0.113.10").signoutAllSessions()).isFalse();
    }

    @Test
    @DisplayName("PasswordChangeRequest com signoutAllSessions true entra no command")
    void changeOwnPasswordRequestSignoutAllSessionsTrueBecomesCommand() {
        final var profileId = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");
        final var request = JsonMapper.builder().build().readValue(
                """
                        {"currentPassword":"senhaAtual12","newPassword":"senhaNovaSegura1","signoutAllSessions":true}
                        """,
                PasswordChangeRequest.class);

        assertThat(request.signoutAllSessions()).isTrue();
        assertThat(request.toCommand(profileId, "203.0.113.10").signoutAllSessions()).isTrue();
    }

    @Test
    @DisplayName("PasswordChangeRequest com signoutAllSessions nulo mapeia false")
    void changeOwnPasswordRequestNullSignoutAllSessionsBecomesFalse() {
        final var request = JsonMapper.builder().build().readValue(
                """
                        {"currentPassword":"senhaAtual12","newPassword":"senhaNovaSegura1","signoutAllSessions":null}
                        """,
                PasswordChangeRequest.class);

        assertThat(request.signoutAllSessions()).isFalse();
    }

    @Test
    @DisplayName("PasswordChangeRequest ignora propriedades desconhecidas")
    void changeOwnPasswordRequestIgnoresUnknownProperties() {
        final var request = JsonMapper.builder().build().readValue(
                """
                        {"currentPassword":"senhaAtual12","newPassword":"senhaNovaSegura1","id":"x"}
                        """,
                PasswordChangeRequest.class);

        assertThat(request.currentPassword()).isEqualTo("senhaAtual12");
        assertThat(request.newPassword()).isEqualTo("senhaNovaSegura1");
        assertThat(request.signoutAllSessions()).isFalse();
    }

    @Test
    @DisplayName("EmailChangeConfirmRequest mapeia o perfil da sessão e o endereço")
    void confirmChangeEmailRequestBecomesCommand() {
        final var profileId = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");
        final var command = new EmailChangeConfirmRequest("123456", "novo@example.com")
                .toCommand(profileId, "203.0.113.10");

        assertThat(command.profileId()).isEqualTo(profileId);
        assertThat(command.code()).isEqualTo("123456");
        assertThat(command.newEmail()).isEqualTo("novo@example.com");
        assertThat(command.address()).isEqualTo("203.0.113.10");
    }

    @Test
    @DisplayName("EmailChangeConfirmRequest ignora propriedades desconhecidas")
    void confirmChangeEmailRequestIgnoresUnknownProperties() {
        final var request = JsonMapper.builder().build().readValue(
                """
                        {"code":"123456","newEmail":"novo@example.com","id":"x"}
                        """,
                EmailChangeConfirmRequest.class);

        assertThat(request.code()).isEqualTo("123456");
        assertThat(request.newEmail()).isEqualTo("novo@example.com");
    }

    @Test
    @DisplayName("ChangeEmailRequest mapeia o perfil da sessão e o endereço")
    void changeEmailRequestBecomesCommand() {
        final var profileId = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");
        final var command = new ChangeEmailRequest("654321").toCommand(profileId, "203.0.113.10");

        assertThat(command.profileId()).isEqualTo(profileId);
        assertThat(command.code()).isEqualTo("654321");
        assertThat(command.address()).isEqualTo("203.0.113.10");
    }

    @Test
    @DisplayName("ChangeEmailRequest ignora propriedades desconhecidas")
    void changeEmailRequestIgnoresUnknownProperties() {
        final var request = JsonMapper.builder().build().readValue(
                """
                        {"code":"654321","id":"x"}
                        """,
                ChangeEmailRequest.class);

        assertThat(request.code()).isEqualTo("654321");
    }

}
