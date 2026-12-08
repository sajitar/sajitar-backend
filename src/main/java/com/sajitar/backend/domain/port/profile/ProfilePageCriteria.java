package com.sajitar.backend.domain.port.profile;

import java.util.UUID;

import com.sajitar.backend.domain.model.profile.Profile;

public record ProfilePageCriteria(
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
        UUID viewerProfileId,
        Profile.Type type,
        Boolean verified) {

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

    public ProfilePageCriteria withCursor(final String lastSeenName, final UUID lastSeenId, final boolean reverse) {
        return new ProfilePageCriteria(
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
                viewerProfileId,
                type,
                verified);
    }

    public ProfilePageCriteria withNickCursor(final String lastSeenNick, final UUID lastSeenId, final boolean reverse) {
        return new ProfilePageCriteria(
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
                viewerProfileId,
                type,
                verified);
    }

}
