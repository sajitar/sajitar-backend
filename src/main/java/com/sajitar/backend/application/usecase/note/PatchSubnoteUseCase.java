package com.sajitar.backend.application.usecase.note;

import java.util.Objects;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.sajitar.backend.application.Constraints;
import com.sajitar.backend.application.command.note.PatchSubnoteCommand;
import com.sajitar.backend.domain.exception.ForbiddenSubnoteException;
import com.sajitar.backend.domain.exception.SubnoteNotFoundException;
import com.sajitar.backend.domain.model.note.Note;
import com.sajitar.backend.domain.port.note.NoteRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.relationship.RelationshipRepository;
import com.sajitar.backend.domain.validation.note.Content;

import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PatchSubnoteUseCase {

    private final NoteRepository notes;

    private final ProfileRepository profiles;

    private final RelationshipRepository relationships;

    private final Validator validator;

    public VisibleNote execute(final PatchSubnoteCommand command, final UUID viewerProfileId) {
        Constraints.requireValid(validator, command);
        if (command.content().isPresent()) {
            Content.Validation.validate(validator, command.content().orElse(null));
        }
        final var existing = notes.findById(command.id()).orElseThrow(SubnoteNotFoundException::new);
        if (existing.root()) {
            throw new SubnoteNotFoundException();
        }
        final var master = NoteVisibility.master(profiles, viewerProfileId);
        if (!visible(existing, viewerProfileId, master)) {
            throw new SubnoteNotFoundException();
        }
        if (!existing.profileId().equals(viewerProfileId) || !parentVisible(existing, viewerProfileId, master)) {
            throw new ForbiddenSubnoteException();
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

    private boolean visible(final Note subnote, final UUID viewerId, final boolean master) {
        if (subnote.profileId().equals(viewerId) || master) {
            return true;
        }
        final var parent = notes.findById(subnote.noteId());
        if (parent.isEmpty()) {
            return false;
        }
        return NoteVisibility.subnoteVisible(relationships, subnote, parent.get(), viewerId, master);
    }

    private boolean parentVisible(final Note subnote, final UUID viewerId, final boolean master) {
        final var parent = notes.findById(subnote.noteId());
        return parent.isPresent() && NoteVisibility.visible(relationships, parent.get(), viewerId, master);
    }

}
