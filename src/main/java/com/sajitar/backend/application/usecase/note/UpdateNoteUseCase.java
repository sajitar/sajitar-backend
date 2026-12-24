package com.sajitar.backend.application.usecase.note;

import java.util.Objects;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.sajitar.backend.application.Constraints;
import com.sajitar.backend.application.command.note.UpdateNoteCommand;
import com.sajitar.backend.domain.exception.ForbiddenNoteException;
import com.sajitar.backend.domain.exception.NoteNotFoundException;
import com.sajitar.backend.domain.model.note.Note;
import com.sajitar.backend.domain.port.note.NoteRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.relationship.RelationshipRepository;

import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UpdateNoteUseCase {

    private final NoteRepository notes;

    private final ProfileRepository profiles;

    private final RelationshipRepository relationships;

    private final Validator validator;

    public VisibleNote execute(final UpdateNoteCommand command, final UUID viewerProfileId) {
        Constraints.requireValid(validator, command);
        final var existing = notes.findById(command.id()).orElseThrow(NoteNotFoundException::new);
        if (existing.subnote()) {
            throw new NoteNotFoundException();
        }
        final var master = NoteVisibility.master(profiles, viewerProfileId);
        if (!NoteVisibility.visible(relationships, existing, viewerProfileId, master)) {
            throw new NoteNotFoundException();
        }
        if (!existing.profileId().equals(viewerProfileId)) {
            throw new ForbiddenNoteException();
        }
        return new VisibleNote(persistIfChanged(existing, command.type(), command.content()), master);
    }

    private Note persistIfChanged(final Note existing, final Note.Type nextType, final String nextContent) {
        if (existing.type() == nextType && Objects.equals(existing.content(), nextContent)) {
            return existing;
        }
        return notes.save(existing.withType(nextType).withContent(nextContent).markEdited());
    }

}
