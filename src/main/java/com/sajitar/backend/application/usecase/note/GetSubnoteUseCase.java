package com.sajitar.backend.application.usecase.note;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.sajitar.backend.application.Constraints;
import com.sajitar.backend.domain.model.note.Note;
import com.sajitar.backend.domain.port.note.NoteRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.relationship.RelationshipRepository;

import jakarta.validation.Validator;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class GetSubnoteUseCase {

    private final NoteRepository notes;

    private final ProfileRepository profiles;

    private final RelationshipRepository relationships;

    private final Validator validator;

    public Optional<VisibleNote> execute(final UUID id, final UUID viewerId) {
        Constraints.requireValid(validator, new IdQuery(id));
        final var found = notes.findById(id);
        if (found.isEmpty() || found.get().root()) {
            return Optional.empty();
        }
        final var subnote = found.get();
        final var master = NoteVisibility.master(profiles, viewerId);
        if (!visible(subnote, viewerId, master)) {
            return Optional.empty();
        }
        return Optional.of(new VisibleNote(subnote, master));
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

    private record IdQuery(@NotNull(message = "{validation.not-null}") UUID id) {
    }

}
