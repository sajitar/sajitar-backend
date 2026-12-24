package com.sajitar.backend.domain.port.note;

import java.util.UUID;

import com.sajitar.backend.domain.model.note.Note;

public record NotePageCriteria(
        UUID profileId,
        UUID noteId,
        Note.Type type,
        UUID lastSeenId,
        int limit,
        boolean reverse,
        UUID viewerId,
        boolean master,
        boolean subnote) {

    public boolean hasCursor() {
        return lastSeenId != null;
    }

    public boolean hasTypeFilter() {
        return type != null;
    }

    public boolean hasProfileFilter() {
        return profileId != null;
    }

    public boolean hasNoteFilter() {
        return noteId != null;
    }

    public NotePageCriteria withCursor(final UUID lastSeenId, final boolean reverse) {
        return new NotePageCriteria(
                profileId, noteId, type, lastSeenId, limit, reverse, viewerId, master, subnote);
    }

}
