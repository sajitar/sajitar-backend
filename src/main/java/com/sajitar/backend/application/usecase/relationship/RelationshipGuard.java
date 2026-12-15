package com.sajitar.backend.application.usecase.relationship;

import java.util.UUID;

import com.sajitar.backend.domain.exception.RelationshipNotFoundException;
import com.sajitar.backend.domain.exception.UnverifiedRelationshipException;
import com.sajitar.backend.domain.model.checker.Checker;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.port.checker.CheckerRepository;
import com.sajitar.backend.domain.port.profile.ProfileRepository;

import lombok.experimental.UtilityClass;

@UtilityClass
final class RelationshipGuard {

    static Profile viewer(final ProfileRepository profiles, final UUID viewerId) {
        return profiles.findById(viewerId).orElseThrow(RelationshipNotFoundException::new);
    }

    static boolean master(final Profile viewer) {
        return viewer.type().includes(Profile.Type.MASTER);
    }

    static void requireVerified(
            final CheckerRepository checkers,
            final UUID originId,
            final UUID targetId,
            final boolean master) {
        final var origin = checkers.findByProfileIdAndType(originId, Checker.Type.VERIFY_EMAIL).isPresent();
        final var target = checkers.findByProfileIdAndType(targetId, Checker.Type.VERIFY_EMAIL).isPresent();
        if (!origin && !target) {
            return;
        }
        if (!master) {
            throw new RelationshipNotFoundException();
        }
        throw UnverifiedRelationshipException.of(origin, target);
    }

}
