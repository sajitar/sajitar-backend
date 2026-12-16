package com.sajitar.backend.application.usecase.note;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.sajitar.backend.application.Constraints;
import com.sajitar.backend.application.page.Page;
import com.sajitar.backend.application.query.note.ListNotesQuery;
import com.sajitar.backend.domain.port.note.NoteRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;

import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ListNotesUseCase {

    private final NoteRepository notes;

    private final ProfileRepository profiles;

    private final Validator validator;

    public ListedNotes execute(final ListNotesQuery query, final UUID viewerId) {
        Constraints.requireValid(validator, query);
        final var master = NoteVisibility.master(profiles, viewerId);
        final var criteria = query.toCriteria(viewerId, master);
        final var content = notes.findPage(criteria);
        if (content.isEmpty()) {
            return new ListedNotes(Page.empty(query.reverse()), master);
        }
        final var last = content.getLast();
        final long following = notes.countAfterCursor(criteria.withCursor(last.id(), query.reverse()));
        final long preceding = query.hasCursor()
                ? notes.countAfterCursor(criteria.withCursor(content.getFirst().id(), !query.reverse()))
                : 0L;
        return new ListedNotes(new Page<>(content, preceding, following, query.reverse()), master);
    }

}
