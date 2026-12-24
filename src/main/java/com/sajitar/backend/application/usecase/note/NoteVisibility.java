package com.sajitar.backend.application.usecase.note;

import java.util.UUID;

import com.sajitar.backend.domain.model.note.Note;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.model.relationship.Relationship;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.relationship.RelationshipRepository;

import lombok.experimental.UtilityClass;

@UtilityClass
final class NoteVisibility {

    static boolean master(final ProfileRepository profiles, final UUID viewerId) {
        return profiles.findById(viewerId)
                .map(profile -> profile.type().includes(Profile.Type.MASTER))
                .orElse(false);
    }

    static boolean visible(
            final RelationshipRepository relationships,
            final Note note,
            final UUID viewerId,
            final boolean master) {
        return note.visibleTo(
                viewerId,
                master,
                accepted(relationships, viewerId, note.profileId()),
                blocked(relationships, viewerId, note.profileId()));
    }

    static boolean subnoteVisible(
            final RelationshipRepository relationships,
            final Note subnote,
            final Note parent,
            final UUID viewerId,
            final boolean master) {
        return subnote.subnoteVisibleTo(
                viewerId,
                master,
                parent,
                accepted(relationships, viewerId, subnote.profileId()),
                blocked(relationships, viewerId, subnote.profileId()),
                accepted(relationships, viewerId, parent.profileId()),
                blocked(relationships, viewerId, parent.profileId()));
    }

    private static boolean accepted(
            final RelationshipRepository relationships,
            final UUID viewerId,
            final UUID authorId) {
        return relationships.findByPair(viewerId, authorId)
                .filter(pair -> pair.type() == Relationship.Type.ACCEPTED && !pair.hide())
                .isPresent();
    }

    private static boolean blocked(
            final RelationshipRepository relationships,
            final UUID viewerId,
            final UUID authorId) {
        return relationships.blocks(authorId, viewerId) || relationships.blocks(viewerId, authorId);
    }

}
