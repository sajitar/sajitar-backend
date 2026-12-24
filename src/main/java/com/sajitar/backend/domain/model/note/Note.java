package com.sajitar.backend.domain.model.note;

import java.util.Objects;
import java.util.UUID;

import com.fasterxml.uuid.Generators;
import com.fasterxml.uuid.impl.TimeBasedEpochGenerator;
import com.sajitar.backend.domain.exception.InvalidNoteTypeException;

import lombok.With;

public record Note(
        UUID id,
        UUID profileId,
        UUID noteId,
        @With Note.Type type,
        @With String content,
        boolean edited,
        boolean hide) {

    private static final TimeBasedEpochGenerator ID_GENERATOR = Generators.timeBasedEpochGenerator();

    public static Note create(final UUID profileId, final Type type, final String content, final boolean hide) {
        return create(profileId, null, type, content, hide);
    }

    public static Note create(
            final UUID profileId,
            final UUID noteId,
            final Type type,
            final String content,
            final boolean hide) {
        return new Note(ID_GENERATOR.generate(), profileId, noteId, type, content, false, hide);
    }

    public boolean root() {
        return noteId == null;
    }

    public boolean subnote() {
        return noteId != null;
    }

    public Note markEdited() {
        return edited ? this : new Note(id, profileId, noteId, type, content, true, hide);
    }

    public boolean visibleTo(
            final UUID viewerId,
            final boolean master,
            final boolean accepted,
            final boolean blocked) {
        if (profileId.equals(viewerId)) {
            return true;
        }
        if (master) {
            return true;
        }
        if (hide) {
            return false;
        }
        if (blocked) {
            return false;
        }
        if (type == Type.PRIVATE) {
            return false;
        }
        if (type == Type.PUBLIC) {
            return true;
        }
        return accepted;
    }

    public boolean subnoteVisibleTo(
            final UUID viewerId,
            final boolean master,
            final Note parent,
            final boolean accepted,
            final boolean blocked,
            final boolean parentAccepted,
            final boolean parentBlocked) {
        if (profileId.equals(viewerId)) {
            return true;
        }
        if (parent.profileId().equals(viewerId)) {
            return true;
        }
        if (master) {
            return true;
        }
        return visibleTo(viewerId, false, accepted, blocked)
                && parent.visibleTo(viewerId, false, parentAccepted, parentBlocked);
    }

    @Override
    public boolean equals(final Object object) {
        return object instanceof final Note other && Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }

    public enum Type {

        PUBLIC,
        PROTECTED,
        PRIVATE;

        public static Type parse(final String raw) {
            if (raw == null) {
                throw new InvalidNoteTypeException("null");
            }
            try {
                return Type.valueOf(raw);
            } catch (final IllegalArgumentException _) {
                throw new InvalidNoteTypeException(raw);
            }
        }

    }

}
