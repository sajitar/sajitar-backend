package com.sajitar.backend.domain.port.profile;

import java.util.UUID;

import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.model.relationship.Relationship;

public record RelatedProfilePageCriteria(
        UUID contextId,
        boolean contextAsOrigin,
        Relationship.Type relationshipType,
        Profile.Type profileType,
        String nameContains,
        String nickContains,
        boolean exact,
        String lastSeenName,
        String lastSeenNick,
        UUID lastSeenId,
        int limit,
        boolean reverse,
        boolean includeUnverified,
        boolean includeReaders,
        UUID viewerProfileId) {

    public boolean hasNameFilter() {
        return nameContains != null && !nameContains.isBlank();
    }

    public boolean hasNickFilter() {
        return nickContains != null && !nickContains.isBlank();
    }

    public boolean hasCursor() {
        return lastSeenName != null && !lastSeenName.isBlank() && lastSeenId != null;
    }

    public boolean hasNickCursor() {
        return lastSeenNick != null && !lastSeenNick.isBlank() && lastSeenId != null;
    }

    public RelatedProfilePageCriteria withCursor(
            final String lastSeenName,
            final UUID lastSeenId,
            final boolean reverse) {
        return new RelatedProfilePageCriteria(
                contextId,
                contextAsOrigin,
                relationshipType,
                profileType,
                nameContains,
                nickContains,
                exact,
                lastSeenName,
                lastSeenNick,
                lastSeenId,
                limit,
                reverse,
                includeUnverified,
                includeReaders,
                viewerProfileId);
    }

    public RelatedProfilePageCriteria withNickCursor(
            final String lastSeenNick,
            final UUID lastSeenId,
            final boolean reverse) {
        return new RelatedProfilePageCriteria(
                contextId,
                contextAsOrigin,
                relationshipType,
                profileType,
                nameContains,
                nickContains,
                exact,
                lastSeenName,
                lastSeenNick,
                lastSeenId,
                limit,
                reverse,
                includeUnverified,
                includeReaders,
                viewerProfileId);
    }

}
