package com.sajitar.backend.application.usecase.note;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.sajitar.backend.application.Constraints;
import com.sajitar.backend.domain.port.note.NoteRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.relationship.RelationshipRepository;

import jakarta.validation.Validator;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class GetNoteUseCase {

    private final NoteRepository notes;

    private final ProfileRepository profiles;

    private final RelationshipRepository relationships;

    private final Validator validator;

    public Optional<VisibleNote> execute(final UUID id, final UUID viewerId) {
        Constraints.requireValid(validator, new IdQuery(id));
        final var found = notes.findById(id);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        final var note = found.get();
        if (note.subnote()) {
            return Optional.empty();
        }
        final var master = NoteVisibility.master(profiles, viewerId);
        if (!NoteVisibility.visible(relationships, note, viewerId, master)) {
            return Optional.empty();
        }
        return Optional.of(new VisibleNote(note, master));
    }

    private record IdQuery(@NotNull(message = "{validation.not-null}") UUID id) {
    }

}
