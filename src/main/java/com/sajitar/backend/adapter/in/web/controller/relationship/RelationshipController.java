package com.sajitar.backend.adapter.in.web.controller.relationship;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import com.sajitar.backend.adapter.in.web.contract.relationship.CreateRelationshipRequest;
import com.sajitar.backend.adapter.in.web.contract.relationship.PatchRelationshipRequest;
import com.sajitar.backend.adapter.in.web.contract.relationship.RelationshipApi;
import com.sajitar.backend.adapter.in.web.contract.relationship.RelationshipPageResponse;
import com.sajitar.backend.adapter.in.web.contract.relationship.RelationshipResponse;
import com.sajitar.backend.application.command.relationship.DeleteRelationshipCommand;
import com.sajitar.backend.application.query.relationship.GetRelationshipQuery;
import com.sajitar.backend.application.query.relationship.ListRelationshipsQuery;
import com.sajitar.backend.application.usecase.relationship.DeleteRelationshipUseCase;
import com.sajitar.backend.application.usecase.relationship.GetRelationshipUseCase;
import com.sajitar.backend.application.usecase.relationship.ListRelationshipsUseCase;
import com.sajitar.backend.application.usecase.relationship.CreateRelationshipUseCase;
import com.sajitar.backend.application.usecase.relationship.PatchRelationshipUseCase;
import com.sajitar.backend.domain.model.relationship.Relationship;
import com.sajitar.backend.domain.model.token.Session;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@RestController
public class RelationshipController implements RelationshipApi {

    private final CreateRelationshipUseCase createRelationship;

    private final PatchRelationshipUseCase patchRelationship;

    private final DeleteRelationshipUseCase deleteRelationship;

    private final GetRelationshipUseCase getRelationship;

    private final ListRelationshipsUseCase listRelationships;

    @Override
    public ResponseEntity<RelationshipResponse> postRelationship(
            final UUID targetId, final Session session, final CreateRelationshipRequest request) {
        final var body = request == null ? new CreateRelationshipRequest(null) : request;
        final var created = createRelationship.execute(body.toCommand(targetId), session.profileId());
        return ResponseEntity.ok(RelationshipResponse.from(
                created.relationship(), session.profileId(), created.master()));
    }

    @Override
    public ResponseEntity<RelationshipResponse> patchRelationship(
            final UUID originId,
            final UUID targetId,
            final Session session,
            final PatchRelationshipRequest request) {
        final var body = request == null ? new PatchRelationshipRequest(null) : request;
        final var updated = patchRelationship.execute(body.toCommand(originId, targetId), session.profileId());
        return ResponseEntity.ok(RelationshipResponse.from(
                updated.relationship(), session.profileId(), updated.master()));
    }

    @Override
    public ResponseEntity<Void> deleteRelationship(
            final UUID originId, final UUID targetId, final Session session) {
        deleteRelationship.execute(new DeleteRelationshipCommand(originId, targetId), session.profileId());
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<?> getRelationships(
            final UUID originId,
            final UUID targetId,
            final String type,
            final UUID lastSeenOriginId,
            final UUID lastSeenTargetId,
            final int limit,
            final boolean reverse,
            final Session session) {
        if (originId == null && targetId == null) {
            throw listRelationships.invalid(new ListRelationshipsQuery(
                    null, null, null, null, limit, reverse, session.profileId()));
        }
        final var parsed = type == null ? null : Relationship.Type.parse(type);
        if (originId != null && targetId != null) {
            return ResponseEntity.of(getRelationship
                    .execute(new GetRelationshipQuery(originId, targetId, parsed, session.profileId()))
                    .map(view -> RelationshipResponse.from(
                            view.relationship(), session.profileId(), view.master())));
        }
        final UUID cursor = originId != null ? lastSeenTargetId : lastSeenOriginId;
        final var listed = listRelationships.execute(new ListRelationshipsQuery(
                originId, targetId, parsed, cursor, limit, reverse, session.profileId()));
        if (listed.page().isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(RelationshipPageResponse.from(
                listed.page(), session.profileId(), listed.master()));
    }

}
