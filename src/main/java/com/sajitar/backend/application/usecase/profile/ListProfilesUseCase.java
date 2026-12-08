package com.sajitar.backend.application.usecase.profile;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.sajitar.backend.application.Constraints;
import com.sajitar.backend.application.page.Page;
import com.sajitar.backend.application.query.profile.ListProfilesQuery;
import com.sajitar.backend.domain.exception.ForbiddenProfileTypeException;
import com.sajitar.backend.domain.exception.ForbiddenProfileVerifiedException;
import com.sajitar.backend.domain.exception.InvalidProfileSearchException;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.port.profile.ProfileRepository;

import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ListProfilesUseCase {

    private final ProfileRepository profiles;

    private final Validator validator;

    public Page<Profile> execute(final ListProfilesQuery query) {
        Constraints.requireValid(validator, query);
        rejectInvalidSearch(query);
        final var master = profiles.findById(query.viewerProfileId())
                .map(viewer -> viewer.type().includes(Profile.Type.MASTER))
                .orElse(false);
        if (query.type() != null && !master) {
            throw new ForbiddenProfileTypeException();
        }
        if (query.verified() != null && !master) {
            throw new ForbiddenProfileVerifiedException();
        }
        final var criteria = query.toCriteria(master);
        final var content = profiles.findPage(criteria);
        if (query.hasExact()) {
            return content.isEmpty() ? Page.empty(false) : new Page<>(List.of(content.getFirst()), 0, 0, false);
        }
        if (content.isEmpty()) {
            return Page.empty(query.reverse());
        }
        if (query.hasNickFilter()) {
            final var last = content.getLast();
            final long following = profiles.countAfterCursor(
                    criteria.withNickCursor(last.nick(), last.id(), query.reverse()));
            final long preceding = query.hasNickCursor()
                    ? profiles.countAfterCursor(criteria.withNickCursor(
                            content.getFirst().nick(), content.getFirst().id(), !query.reverse()))
                    : 0L;
            return new Page<>(content, preceding, following, query.reverse());
        }
        final var last = content.getLast();
        final long following = profiles.countAfterCursor(
                criteria.withCursor(last.name(), last.id(), query.reverse()));
        final long preceding = query.hasCursor()
                ? profiles.countAfterCursor(
                        criteria.withCursor(content.getFirst().name(), content.getFirst().id(), !query.reverse()))
                : 0L;
        return new Page<>(content, preceding, following, query.reverse());
    }

    private static void rejectInvalidSearch(final ListProfilesQuery query) {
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
