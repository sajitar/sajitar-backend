package com.sajitar.backend.application.usecase.relationship;

import java.time.LocalDate;
import java.util.UUID;

import com.sajitar.backend.application.command.PatchValue;
import com.sajitar.backend.application.command.relationship.CreateRelationshipCommand;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.model.relationship.Relationship;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import lombok.experimental.UtilityClass;

@UtilityClass
final class RelationshipUseCaseFixture {

    static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    static final UUID ORIGIN = UUID.fromString("0198d979-b161-7000-58c8-f0adba7416cd");

    static final UUID TARGET = UUID.fromString("0198dea0-0d61-7000-5742-4ff23951c1c6");

    static final UUID OTHER = UUID.fromString("0198e8ec-c561-7000-04a7-63e9b10b1266");

    static Profile profile(final UUID id, final Profile.Type type) {
        return new Profile(
                id,
                type,
                "Nome Silva",
                "nome.silva",
                null,
                LocalDate.parse("1990-01-01"),
                "user@example.com",
                "hash",
                type.includes(Profile.Type.MASTER),
                null);
    }

    static Relationship pending() {
        return Relationship.create(ORIGIN, TARGET, Relationship.Type.PENDING);
    }

    static CreateRelationshipCommand create(final UUID targetId, final PatchValue<String> type) {
        return new CreateRelationshipCommand(targetId, type);
    }

}
