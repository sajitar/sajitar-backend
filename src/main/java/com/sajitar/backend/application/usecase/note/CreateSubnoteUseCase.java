package com.sajitar.backend.application.usecase.note;

import org.springframework.stereotype.Service;

import com.sajitar.backend.application.Constraints;
import com.sajitar.backend.application.command.note.CreateSubnoteCommand;
import com.sajitar.backend.domain.exception.ProfileUnavailableException;
import com.sajitar.backend.domain.exception.SubnoteNotFoundException;
import com.sajitar.backend.domain.model.note.Note;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.port.note.NoteRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.relationship.RelationshipRepository;

import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CreateSubnoteUseCase {

    private final NoteRepository notes;

    private final ProfileRepository profiles;

    private final RelationshipRepository relationships;

    private final Validator validator;

    public VisibleNote execute(final CreateSubnoteCommand command) {
        Constraints.requireValid(validator, command);
        final var profile = profiles.findById(command.profileId()).orElseThrow(ProfileUnavailableException::new);
        final var parent = notes.findById(command.noteId()).orElseThrow(SubnoteNotFoundException::new);
        if (parent.subnote()) {
            throw new SubnoteNotFoundException();
        }
        final var master = profile.type().includes(Profile.Type.MASTER);
        if (!NoteVisibility.visible(relationships, parent, command.profileId(), master)) {
            throw new SubnoteNotFoundException();
        }
        final var saved = notes.save(Note.create(
                command.profileId(),
                command.noteId(),
                command.type(),
                command.content(),
                profile.type() == Profile.Type.READER));
        return new VisibleNote(saved, master);
    }

}
