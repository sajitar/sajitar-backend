package com.sajitar.backend.application.usecase.relationship;

import org.springframework.stereotype.Service;

import com.sajitar.backend.application.Constraints;
import com.sajitar.backend.application.page.Page;
import com.sajitar.backend.application.query.relationship.ListRelationshipsQuery;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.relationship.RelationshipRepository;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ListRelationshipsUseCase {

    private final RelationshipRepository relationships;

    private final ProfileRepository profiles;

    private final Validator validator;

    public ConstraintViolationException invalid(final ListRelationshipsQuery query) {
        return new ConstraintViolationException(validator.validate(query));
    }

    public ListedRelationships execute(final ListRelationshipsQuery query) {
        Constraints.requireValid(validator, query);
        final var viewer = RelationshipGuard.viewer(profiles, query.viewerId());
        final var master = RelationshipGuard.master(viewer);
        final var criteria = query.toCriteria(master);
        final var content = relationships.findPage(criteria);
        if (content.isEmpty()) {
            return new ListedRelationships(Page.empty(query.reverse()), master);
        }
        final var byOrigin = query.byOrigin();
        final var last = content.getLast().sortId(byOrigin);
        final long following = relationships.countAfterCursor(criteria.withCursor(last, query.reverse()));
        final long preceding = query.hasCursor()
                ? relationships.countAfterCursor(
                        criteria.withCursor(content.getFirst().sortId(byOrigin), !query.reverse()))
                : 0L;
        return new ListedRelationships(new Page<>(content, preceding, following, query.reverse()), master);
    }

}
