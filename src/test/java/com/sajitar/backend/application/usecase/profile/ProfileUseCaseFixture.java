package com.sajitar.backend.application.usecase.profile;

import java.time.LocalDate;
import java.util.UUID;

import com.sajitar.backend.application.command.profile.CreateProfileCommand;
import com.sajitar.backend.application.command.profile.PatchProfileCommand;
import com.sajitar.backend.application.command.profile.UpdateProfileCommand;
import com.sajitar.backend.domain.model.profile.Profile;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import lombok.experimental.UtilityClass;

@UtilityClass
final class ProfileUseCaseFixture {

    static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    static final UUID ID = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");

    static final UUID VIEWER_ID = UUID.fromString("550e8400-e29b-41d4-a716-446655440001");

    static final String NAME = "Maria Silva";

    static final String NICK = "maria.silva";

    static final String DESCRIPTION = "Uma pessoa criativa e dedicada.";

    static final LocalDate BIRTHDAY = LocalDate.parse("1988-01-10");

    static final String EMAIL = "user@example.com";

    static final String NEW_EMAIL = "novo@example.com";

    static final String PASSWORD = "12345678";

    static final String ADDRESS = "203.0.113.10";

    static final String NEW_PASSWORD = "novaSenhaSegura";

    static CreateProfileCommand validCreateCommand() {
        return new CreateProfileCommand(Profile.Type.READER, NAME, NICK, DESCRIPTION, BIRTHDAY, EMAIL, PASSWORD);
    }

    static UpdateProfileCommand validUpdateCommand() {
        return new UpdateProfileCommand(ID, Profile.Type.READER, NAME, NICK, DESCRIPTION, BIRTHDAY, false);
    }

    static PatchProfileCommand emptyPatchCommand() {
        return new PatchProfileCommand(ID, null, null, null, null, null);
    }

    static Profile persistedProfile() {
        return new Profile(ID, Profile.Type.READER, NAME, NICK, DESCRIPTION, BIRTHDAY, EMAIL, "$2a$10$hashedPasswordHashValue012345678901", false, null);
    }

    static Profile persistedMaster(final UUID id) {
        return new Profile(id, Profile.Type.MASTER, NAME, NICK, DESCRIPTION, BIRTHDAY, EMAIL, "$2a$10$hashedPasswordHashValue012345678901", true, null);
    }

}
