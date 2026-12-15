package com.sajitar.backend.application.usecase.relationship;

import java.util.Optional;

import org.springframework.stereotype.Service;

import com.sajitar.backend.application.Constraints;
import com.sajitar.backend.application.query.relationship.GetRelationshipQuery;
import com.sajitar.backend.domain.port.checker.CheckerRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.relationship.RelationshipRepository;

import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class GetRelationshipUseCase {

    private final RelationshipRepository relationships;

    private final ProfileRepository profiles;

    private final CheckerRepository checkers;

    private final Validator validator;

    public Optional<VisibleRelationship> execute(final GetRelationshipQuery query) {
        Constraints.requireValid(validator, query);
        final var found = relationships.findByPair(query.originId(), query.targetId());
        if (found.isEmpty()) {
            return Optional.empty();
        }
        final var relationship = found.get();
        if (query.type() != null && relationship.type() != query.type()) {
            return Optional.empty();
        }
        final var viewer = RelationshipGuard.viewer(profiles, query.viewerId());
        final var master = RelationshipGuard.master(viewer);
        RelationshipGuard.requireVerified(checkers, relationship.originId(), relationship.targetId(), master);
        if (!relationship.visibleTo(query.viewerId(), master)) {
            return Optional.empty();
        }
        return Optional.of(new VisibleRelationship(relationship, master));
    }

}
