package com.sajitar.backend.adapter.out.persistence.relationship;

import java.io.Serializable;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RelationshipId implements Serializable {

    private UUID originId;

    private UUID targetId;

}
