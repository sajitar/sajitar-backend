package com.sajitar.backend.application.usecase.note;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.sajitar.backend.application.Constraints;
import com.sajitar.backend.application.command.note.CreateNoteCommand;
import com.sajitar.backend.domain.exception.ForbiddenNoteProfileException;
import com.sajitar.backend.domain.exception.ProfileUnavailableException;
import com.sajitar.backend.domain.model.note.Note;
import com.sajitar.backend.domain.port.note.NoteRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;

import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CreateNoteUseCase {

    private final NoteRepository notes;

    private final ProfileRepository profiles;

    private final Validator validator;

    public Note execute(final CreateNoteCommand command, final UUID viewerProfileId) {
        Constraints.requireValid(validator, command);
        if (!command.profileId().equals(viewerProfileId)) {
            throw new ForbiddenNoteProfileException();
        }
        profiles.findById(command.profileId()).orElseThrow(ProfileUnavailableException::new);
        return notes.save(Note.create(command.profileId(), command.type(), command.content()));
    }

}
