package com.sajitar.backend.adapter.out.persistence.relationship;

import java.io.Serializable;
import java.util.UUID;

import com.sajitar.backend.domain.model.relationship.Relationship;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@Entity
@Builder
@Table(name = "relationship")
@IdClass(RelationshipId.class)
@EqualsAndHashCode(of = { "originId", "targetId" })
@NoArgsConstructor
@AllArgsConstructor
public class RelationshipJpaEntity implements Serializable {

    @Id
    @Column(nullable = false)
    private UUID originId;

    @Id
    @Column(nullable = false)
    private UUID targetId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, columnDefinition = "relationship_type")
    private Relationship.Type type;

    @Column(nullable = false)
    private boolean hide;

}
