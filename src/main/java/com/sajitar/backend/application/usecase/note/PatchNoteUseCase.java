package com.sajitar.backend.application.usecase.note;

import java.util.Objects;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.sajitar.backend.application.Constraints;
import com.sajitar.backend.application.command.note.PatchNoteCommand;
import com.sajitar.backend.domain.exception.ForbiddenNoteException;
import com.sajitar.backend.domain.exception.NoteNotFoundException;
import com.sajitar.backend.domain.port.note.NoteRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.relationship.RelationshipRepository;
import com.sajitar.backend.domain.validation.note.Content;

import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PatchNoteUseCase {

    private final NoteRepository notes;

    private final ProfileRepository profiles;

    private final RelationshipRepository relationships;

    private final Validator validator;

    public VisibleNote execute(final PatchNoteCommand command, final UUID viewerProfileId) {
        Constraints.requireValid(validator, command);
        if (command.content().isPresent()) {
            Content.Validation.validate(validator, command.content().orElse(null));
        }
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
        if (!command.hasChanges()) {
            return new VisibleNote(existing, master);
        }
        final var nextType = command.type() != null ? command.type() : existing.type();
        final var nextContent = command.content().orElse(existing.content());
        if (existing.type() == nextType && Objects.equals(existing.content(), nextContent)) {
            return new VisibleNote(existing, master);
        }
        return new VisibleNote(notes.save(existing.withType(nextType).withContent(nextContent).markEdited()), master);
    }

}
