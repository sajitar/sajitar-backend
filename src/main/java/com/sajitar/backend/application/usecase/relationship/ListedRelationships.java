package com.sajitar.backend.application.usecase.relationship;

import com.sajitar.backend.application.page.Page;
import com.sajitar.backend.domain.model.relationship.Relationship;

public record ListedRelationships(Page<Relationship> page, boolean master) {

}
