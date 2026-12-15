package com.sajitar.backend.domain.port.relationship;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.sajitar.backend.domain.model.relationship.Relationship;

public interface RelationshipRepository {

    Relationship save(Relationship relationship);

    Optional<Relationship> findByPair(UUID originId, UUID targetId);

    void deleteByPair(UUID originId, UUID targetId);

    List<Relationship> findPage(RelationshipPageCriteria criteria);

    long countAfterCursor(RelationshipPageCriteria criteria);

    boolean blocks(UUID originId, UUID targetId);

}
