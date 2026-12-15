package com.sajitar.backend.application.usecase.relationship;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.sajitar.backend.application.Constraints;
import com.sajitar.backend.application.command.relationship.PatchRelationshipCommand;
import com.sajitar.backend.domain.exception.ForbiddenRelationshipException;
import com.sajitar.backend.domain.exception.InvalidRelationshipTypeException;
import com.sajitar.backend.domain.exception.RelationshipNotFoundException;
import com.sajitar.backend.domain.model.relationship.Relationship;
import com.sajitar.backend.domain.port.checker.CheckerRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.relationship.RelationshipRepository;

import jakarta.validation.Validator;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PatchRelationshipUseCase {

    private final RelationshipRepository relationships;

    private final ProfileRepository profiles;

    private final CheckerRepository checkers;

    private final Validator validator;

    public VisibleRelationship execute(final PatchRelationshipCommand command, final UUID viewerId) {
        Constraints.requireValid(validator, command);
        Constraints.requireValid(validator, new Viewer(viewerId));
        if (command.originId().equals(command.targetId())) {
            throw RelationshipRejection.sameEnds(validator, command.originId(), command.targetId());
        }
        final var existing = relationships.findByPair(command.originId(), command.targetId())
                .orElseThrow(RelationshipNotFoundException::new);
        final var viewer = RelationshipGuard.viewer(profiles, viewerId);
        final var master = RelationshipGuard.master(viewer);
        RelationshipGuard.requireVerified(checkers, existing.originId(), existing.targetId(), master);
        if (!existing.visibleTo(viewerId, master)) {
            throw new RelationshipNotFoundException();
        }
        if (!existing.originId().equals(viewerId) && !existing.targetId().equals(viewerId)) {
            throw ForbiddenRelationshipException.notEndpoint();
        }
        final var requested = command.requestedType();
        final var updated = apply(existing, viewerId, requested);
        if (updated.type() == existing.type()) {
            return new VisibleRelationship(existing, master);
        }
        return new VisibleRelationship(relationships.save(updated), master);
    }

    private static Relationship apply(
            final Relationship existing, final UUID viewerId, final Relationship.Type requested) {
        if (requested == Relationship.Type.PENDING) {
            throw InvalidRelationshipTypeException.rejected(requested.name());
        }
        final var origin = existing.originId().equals(viewerId);
        if (existing.type() == Relationship.Type.BLOCKED) {
            if (origin && requested == Relationship.Type.BLOCKED) {
                return existing;
            }
            throw InvalidRelationshipTypeException.rejected(requested.name());
        }
        if (origin && requested == Relationship.Type.BLOCKED) {
            return existing.withType(Relationship.Type.BLOCKED);
        }
        if (existing.targetId().equals(viewerId) && requested == Relationship.Type.ACCEPTED) {
            return existing.type() == Relationship.Type.ACCEPTED
                    ? existing
                    : existing.withType(Relationship.Type.ACCEPTED);
        }
        throw InvalidRelationshipTypeException.rejected(requested.name());
    }

    private record Viewer(@NotNull(message = "{validation.not-null}") UUID viewerId) {
    }

}
