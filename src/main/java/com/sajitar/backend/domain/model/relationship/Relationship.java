package com.sajitar.backend.domain.model.relationship;

import java.util.Objects;
import java.util.UUID;

import com.sajitar.backend.domain.exception.InvalidRelationshipTypeException;

import lombok.With;

public record Relationship(
        UUID originId,
        UUID targetId,
        @With Type type,
        boolean hide) {

    public Relationship {
        if (originId != null && originId.equals(targetId)) {
            throw new IllegalArgumentException("originId must differ from targetId");
        }
    }

    public static Relationship create(final UUID originId, final UUID targetId, final Type type) {
        return new Relationship(originId, targetId, type, false);
    }

    public boolean visibleTo(final UUID viewerId, final boolean master) {
        if (master) {
            return true;
        }
        if (hide) {
            return false;
        }
        if (type == Type.BLOCKED && targetId.equals(viewerId)) {
            return false;
        }
        if (originId.equals(viewerId) || targetId.equals(viewerId)) {
            return true;
        }
        return type == Type.ACCEPTED;
    }

    public UUID sortId(final boolean byOrigin) {
        return byOrigin ? targetId : originId;
    }

    @Override
    public boolean equals(final Object object) {
        return object instanceof final Relationship other
                && Objects.equals(originId, other.originId)
                && Objects.equals(targetId, other.targetId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(originId, targetId);
    }

    public enum Type {

        PENDING,
        ACCEPTED,
        BLOCKED;

        public static Type parse(final String raw) {
            if (raw == null) {
                throw InvalidRelationshipTypeException.unknown("null");
            }
            try {
                return Type.valueOf(raw);
            } catch (final IllegalArgumentException _) {
                throw InvalidRelationshipTypeException.unknown(raw);
            }
        }

    }

}
