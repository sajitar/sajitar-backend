package com.sajitar.backend.application.usecase.note;

import java.time.LocalDate;
import java.util.UUID;

import com.sajitar.backend.application.command.note.CreateNoteCommand;
import com.sajitar.backend.application.command.note.PatchNoteCommand;
import com.sajitar.backend.application.command.note.UpdateNoteCommand;
import com.sajitar.backend.domain.model.note.Note;
import com.sajitar.backend.domain.model.profile.Profile;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import lombok.experimental.UtilityClass;

@UtilityClass
final class NoteUseCaseFixture {

    static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    static final UUID ID = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");

    static final UUID PROFILE_ID = UUID.fromString("01989bad-6161-7000-0ae9-f440b10578ec");

    static final UUID VIEWER_ID = UUID.fromString("0198d979-b161-7000-58c8-f0adba7416cd");

    static final UUID PARENT_ID = UUID.fromString("019c3000-a111-7000-8000-111111111111");

    static final UUID SUBNOTE_ID = UUID.fromString("019c3000-a211-7000-8000-aaaaaaaaaaaa");

    static final String CONTENT = "Uma nota.";

    static CreateNoteCommand validCreateCommand() {
        return new CreateNoteCommand(PROFILE_ID, Note.Type.PUBLIC, CONTENT);
    }

    static UpdateNoteCommand identicalUpdateCommand() {
        return new UpdateNoteCommand(ID, Note.Type.PUBLIC, CONTENT);
    }

    static PatchNoteCommand emptyPatchCommand() {
        return new PatchNoteCommand(ID, null, null);
    }

    static Note persistedPublic() {
        return new Note(ID, PROFILE_ID, null, Note.Type.PUBLIC, CONTENT, false, false);
    }

    static Note persistedProtected() {
        return new Note(
                UUID.fromString("550e8400-e29b-41d4-a716-446655440001"),
                PROFILE_ID,
                null,
                Note.Type.PROTECTED,
                "Outra nota.",
                false,
                false);
    }

    static Note persisted(final Note.Type type, final boolean hide) {
        return new Note(ID, PROFILE_ID, null, type, CONTENT, false, hide);
    }

    static Note persistedParent() {
        return new Note(PARENT_ID, PROFILE_ID, null, Note.Type.PUBLIC, CONTENT, false, false);
    }

    static Note persistedSubnote() {
        return new Note(SUBNOTE_ID, PROFILE_ID, PARENT_ID, Note.Type.PUBLIC, CONTENT, false, false);
    }

    static Note persistedSubnote(final UUID authorId, final Note.Type type, final boolean hide) {
        return new Note(SUBNOTE_ID, authorId, PARENT_ID, type, CONTENT, false, hide);
    }

    static Profile profile(final Profile.Type type) {
        return new Profile(
                PROFILE_ID,
                type,
                "Maria Silva",
                "maria.silva",
                "Uma pessoa criativa e dedicada.",
                LocalDate.parse("1988-01-10"),
                "user@example.com",
                "$2a$10$hashedPasswordHashValue012345678901",
                type.includes(Profile.Type.MASTER),
                null);
    }

    static Profile availableProfile() {
        return profile(Profile.Type.READER);
    }

}
