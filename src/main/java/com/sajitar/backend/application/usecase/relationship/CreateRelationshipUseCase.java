package com.sajitar.backend.application.usecase.relationship;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.sajitar.backend.application.Constraints;
import com.sajitar.backend.application.command.relationship.CreateRelationshipCommand;
import com.sajitar.backend.domain.exception.DuplicateRelationshipException;
import com.sajitar.backend.domain.exception.ForbiddenRelationshipBlockException;
import com.sajitar.backend.domain.exception.ForbiddenRelationshipException;
import com.sajitar.backend.domain.exception.RelationshipNotFoundException;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.model.relationship.Relationship;
import com.sajitar.backend.domain.port.checker.CheckerRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.relationship.RelationshipRepository;

import jakarta.validation.Validator;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CreateRelationshipUseCase {

    private final RelationshipRepository relationships;

    private final ProfileRepository profiles;

    private final CheckerRepository checkers;

    private final Validator validator;

    public VisibleRelationship execute(final CreateRelationshipCommand command, final UUID viewerId) {
        Constraints.requireValid(validator, command);
        Constraints.requireValid(validator, new Viewer(viewerId));
        if (command.targetId().equals(viewerId)) {
            throw RelationshipRejection.sameTarget(validator, command.targetId());
        }
        final var resolved = command.resolvedType();
        final var viewer = RelationshipGuard.viewer(profiles, viewerId);
        if (viewer.type() == Profile.Type.READER) {
            throw ForbiddenRelationshipException.reader();
        }
        final var target = profiles.findById(command.targetId()).orElseThrow(RelationshipNotFoundException::new);
        final var master = RelationshipGuard.master(viewer);
        RelationshipGuard.requireVerified(checkers, viewerId, target.id(), master);
        if (target.type() == Profile.Type.READER) {
            if (!master) {
                throw new RelationshipNotFoundException();
            }
            throw RelationshipRejection.readerTarget(validator, target.id());
        }
        if (resolved == Relationship.Type.BLOCKED && target.type().includes(Profile.Type.MASTER)) {
            throw new ForbiddenRelationshipBlockException();
        }
        if (relationships.findByPair(viewerId, target.id()).isPresent()) {
            throw new DuplicateRelationshipException();
        }
        final var saved = relationships.save(Relationship.create(viewerId, target.id(), resolved));
        return new VisibleRelationship(saved, master);
    }

    private record Viewer(@NotNull(message = "{validation.not-null}") UUID viewerId) {
    }

}
