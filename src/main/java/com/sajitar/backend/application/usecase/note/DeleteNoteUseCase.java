package com.sajitar.backend.application.usecase.note;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.sajitar.backend.application.Constraints;
import com.sajitar.backend.application.command.note.DeleteNoteCommand;
import com.sajitar.backend.domain.exception.ForbiddenNoteException;
import com.sajitar.backend.domain.exception.NoteNotFoundException;
import com.sajitar.backend.domain.port.note.NoteRepository;

import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DeleteNoteUseCase {

    private final NoteRepository notes;

    private final Validator validator;

    public void execute(final DeleteNoteCommand command, final UUID viewerProfileId) {
        Constraints.requireValid(validator, command);
        final var existing = notes.findById(command.id()).orElseThrow(NoteNotFoundException::new);
        if (!existing.profileId().equals(viewerProfileId)) {
            throw new ForbiddenNoteException();
        }
        notes.deleteById(command.id());
    }

}
