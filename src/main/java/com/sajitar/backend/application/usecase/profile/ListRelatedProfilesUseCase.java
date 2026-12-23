package com.sajitar.backend.application.usecase.profile;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.sajitar.backend.application.Constraints;
import com.sajitar.backend.application.page.Page;
import com.sajitar.backend.application.query.profile.ListRelatedProfilesQuery;
import com.sajitar.backend.domain.exception.ForbiddenProfileTypeException;
import com.sajitar.backend.domain.exception.InvalidProfileSearchException;
import com.sajitar.backend.domain.exception.ProfileNotFoundException;
import com.sajitar.backend.domain.model.checker.Checker;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.port.checker.CheckerRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.relationship.RelationshipRepository;

import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ListRelatedProfilesUseCase {

    private final ProfileRepository profiles;

    private final CheckerRepository checkers;

    private final RelationshipRepository relationships;

    private final Validator validator;

    public Page<Profile> execute(final ListRelatedProfilesQuery query) {
        Constraints.requireValid(validator, query);
        rejectInvalidSearch(query);
        final var master = profiles.findById(query.viewerProfileId())
                .map(viewer -> viewer.type().includes(Profile.Type.MASTER))
                .orElse(false);
        if (query.profileType() != null && !master) {
            throw new ForbiddenProfileTypeException("profileType");
        }
        if (hiddenContext(query, master)) {
            throw new ProfileNotFoundException();
        }
        final var criteria = query.toCriteria(master);
        final var content = profiles.findRelatedPage(criteria);
        if (query.hasExact()) {
            return content.isEmpty() ? Page.empty(false) : new Page<>(List.of(content.getFirst()), 0, 0, false);
        }
        if (content.isEmpty()) {
            return Page.empty(query.reverse());
        }
        if (query.hasNickFilter()) {
            final var last = content.getLast();
            final long following = profiles.countRelatedAfterCursor(
                    criteria.withNickCursor(last.nick(), last.id(), query.reverse()));
            final long preceding = query.hasNickCursor()
                    ? profiles.countRelatedAfterCursor(criteria.withNickCursor(
                            content.getFirst().nick(), content.getFirst().id(), !query.reverse()))
                    : 0L;
            return new Page<>(content, preceding, following, query.reverse());
        }
        final var last = content.getLast();
        final long following = profiles.countRelatedAfterCursor(
                criteria.withCursor(last.name(), last.id(), query.reverse()));
        final long preceding = query.hasCursor()
                ? profiles.countRelatedAfterCursor(
                        criteria.withCursor(content.getFirst().name(), content.getFirst().id(), !query.reverse()))
                : 0L;
        return new Page<>(content, preceding, following, query.reverse());
    }

    private boolean hiddenContext(final ListRelatedProfilesQuery query, final boolean master) {
        final var found = profiles.findById(query.contextId());
        if (found.isEmpty()) {
            return true;
        }
        if (master) {
            return false;
        }
        if (relationships.blocks(query.contextId(), query.viewerProfileId())) {
            return true;
        }
        if (found.get().type() == Profile.Type.READER && !query.contextId().equals(query.viewerProfileId())) {
            return true;
        }
        return checkers.findByProfileIdAndType(query.contextId(), Checker.Type.VERIFY_EMAIL).isPresent();
    }

    private static void rejectInvalidSearch(final ListRelatedProfilesQuery query) {
        if (query.hasNameFilter() && query.hasNickFilter()) {
            throw new InvalidProfileSearchException(Map.of("nick", List.of("validation.nick.excluded-by-name")));
        }
        if (query.hasNameFilter() && query.hasExact()) {
            throw new InvalidProfileSearchException(Map.of("exact", List.of("validation.exact.excluded-by-name")));
        }
        if (query.hasExact() && !query.hasNickFilter()) {
            throw new InvalidProfileSearchException(Map.of("nick", List.of("validation.nick.required")));
        }
    }

}
