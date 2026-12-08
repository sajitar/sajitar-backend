package com.sajitar.backend.application.query.profile;

import java.util.UUID;

import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.port.profile.ProfilePageCriteria;
import com.sajitar.backend.domain.validation.Limit;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record ListProfilesQuery(
        @Limit Integer limit,
        @NotNull Boolean reverse,
        String name,
        String nick,
        Boolean exact,
        Profile.Type type,
        Boolean verified,
        @Valid ProfileCursor cursor,
        @Valid NickCursor nickCursor,
        @NotNull UUID viewerProfileId) {

    public boolean hasNameFilter() {
        return name != null && !name.isBlank();
    }

    public boolean hasNickFilter() {
        return nick != null && !nick.isBlank();
    }

    public boolean hasExact() {
        return Boolean.TRUE.equals(exact);
    }

    public boolean hasCursor() {
        return cursor != null;
    }

    public boolean hasNickCursor() {
        return nickCursor != null;
    }

    public ProfilePageCriteria toCriteria(final boolean includeUnverified) {
        final var nickFragment = hasNickFilter() && !hasExact();
        return new ProfilePageCriteria(
                hasNameFilter() ? name : null,
                hasNickFilter() ? nick : null,
                hasExact(),
                nickFragment || hasExact() ? null : (hasCursor() ? cursor.lastSeenName() : null),
                nickFragment && hasNickCursor() ? nickCursor.lastSeenNick() : null,
                nickFragment
                        ? (hasNickCursor() ? nickCursor.lastSeenId() : null)
                        : (hasExact() || !hasCursor() ? null : cursor.lastSeenId()),
                limit,
                reverse,
                includeUnverified,
                includeUnverified,
                viewerProfileId,
                type,
                verified);
    }

}
