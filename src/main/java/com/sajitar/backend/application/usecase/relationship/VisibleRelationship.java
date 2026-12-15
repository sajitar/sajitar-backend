package com.sajitar.backend.application.usecase.relationship;

import com.sajitar.backend.domain.model.relationship.Relationship;

public record VisibleRelationship(Relationship relationship, boolean master) {

}
