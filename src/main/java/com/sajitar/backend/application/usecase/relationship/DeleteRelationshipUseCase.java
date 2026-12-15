package com.sajitar.backend.application.usecase.relationship;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.sajitar.backend.application.Constraints;
import com.sajitar.backend.application.command.relationship.DeleteRelationshipCommand;
import com.sajitar.backend.domain.exception.ForbiddenRelationshipException;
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
public class DeleteRelationshipUseCase {

    private final RelationshipRepository relationships;

    private final ProfileRepository profiles;

    private final CheckerRepository checkers;

    private final Validator validator;

    public void execute(final DeleteRelationshipCommand command, final UUID viewerId) {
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
        if (existing.type() == Relationship.Type.BLOCKED && !existing.originId().equals(viewerId)) {
            throw ForbiddenRelationshipException.notEndpoint();
        }
        relationships.deleteByPair(existing.originId(), existing.targetId());
    }

    private record Viewer(@NotNull(message = "{validation.not-null}") UUID viewerId) {
    }

}
