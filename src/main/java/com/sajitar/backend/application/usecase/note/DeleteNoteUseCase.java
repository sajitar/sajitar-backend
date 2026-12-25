package com.sajitar.backend.application.usecase.note;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.sajitar.backend.application.Constraints;
import com.sajitar.backend.application.command.note.DeleteNoteCommand;
import com.sajitar.backend.domain.exception.ForbiddenNoteException;
import com.sajitar.backend.domain.exception.NoteNotFoundException;
import com.sajitar.backend.domain.port.note.NoteRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.relationship.RelationshipRepository;

import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DeleteNoteUseCase {

    private final NoteRepository notes;

    private final ProfileRepository profiles;

    private final RelationshipRepository relationships;

    private final Validator validator;

    public void execute(final DeleteNoteCommand command, final UUID viewerProfileId) {
        Constraints.requireValid(validator, command);
        final var existing = notes.findById(command.id()).orElseThrow(NoteNotFoundException::new);
        if (existing.subnote()) {
            throw new NoteNotFoundException();
        }
        final var master = NoteVisibility.master(profiles, viewerProfileId);
        if (!NoteVisibility.visible(relationships, existing, viewerProfileId, master)) {
            throw new NoteNotFoundException();
        }
        if (!existing.profileId().equals(viewerProfileId) && !master) {
            throw new ForbiddenNoteException();
        }
        notes.deleteById(command.id());
    }

}
