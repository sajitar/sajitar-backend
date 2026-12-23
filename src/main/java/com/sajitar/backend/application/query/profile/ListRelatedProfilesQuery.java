package com.sajitar.backend.application.query.profile;

import java.util.UUID;

import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.model.relationship.Relationship;
import com.sajitar.backend.domain.port.profile.RelatedProfilePageCriteria;
import com.sajitar.backend.domain.validation.Limit;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record ListRelatedProfilesQuery(
        @NotNull UUID contextId,
        boolean contextAsOrigin,
        @Limit Integer limit,
        @NotNull Boolean reverse,
        String name,
        String nick,
        Boolean exact,
        Profile.Type profileType,
        Relationship.Type relationshipType,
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

    public RelatedProfilePageCriteria toCriteria(final boolean master) {
        final var nickFragment = hasNickFilter() && !hasExact();
        return new RelatedProfilePageCriteria(
                contextId,
                contextAsOrigin,
                relationshipType,
                profileType,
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
                master,
                master,
                viewerProfileId);
    }

}
