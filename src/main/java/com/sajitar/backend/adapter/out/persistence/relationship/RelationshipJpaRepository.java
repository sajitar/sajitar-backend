package com.sajitar.backend.adapter.out.persistence.relationship;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RelationshipJpaRepository extends JpaRepository<RelationshipJpaEntity, RelationshipId> {

    String VISIBLE = """
            and (
              :viewerIsMaster
              or (
                not hide
                and not exists (
                  select 1 from checker c
                  where c.type = cast('VERIFY_EMAIL' as checker_type)
                    and (c.profile_id = relationship.origin_id or c.profile_id = relationship.target_id)
                )
                and not (
                  relationship.type = cast('BLOCKED' as relationship_type)
                  and relationship.target_id = :viewerId
                )
                and (
                  relationship.origin_id = :viewerId
                  or relationship.target_id = :viewerId
                  or relationship.type = cast('ACCEPTED' as relationship_type)
                )
              )
            )
            and (:unfilteredType or relationship.type = cast(:type as relationship_type))
            """;

    @Query(nativeQuery = true, value = """
            select count(*) from relationship
            where origin_id = :originId
              and target_id = :targetId
              and type = cast('BLOCKED' as relationship_type)
            """)
    long countBlocked(
            final @Param("originId") UUID originId,
            final @Param("targetId") UUID targetId);

    @Query(nativeQuery = true, value = "select * from relationship where origin_id = :originId " + VISIBLE
            + " order by target_id asc limit :limit")
    List<RelationshipJpaEntity> findOriginAscending(
            final @Param("originId") UUID originId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("unfilteredType") boolean unfilteredType,
            final @Param("type") String type,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from relationship where origin_id = :originId and target_id > :cursor "
            + VISIBLE + " order by target_id asc limit :limit")
    List<RelationshipJpaEntity> findOriginAscendingAfter(
            final @Param("originId") UUID originId,
            final @Param("cursor") UUID cursor,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("unfilteredType") boolean unfilteredType,
            final @Param("type") String type,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from relationship where origin_id = :originId " + VISIBLE
            + " order by target_id desc limit :limit")
    List<RelationshipJpaEntity> findOriginDescending(
            final @Param("originId") UUID originId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("unfilteredType") boolean unfilteredType,
            final @Param("type") String type,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from relationship where origin_id = :originId and target_id < :cursor "
            + VISIBLE + " order by target_id desc limit :limit")
    List<RelationshipJpaEntity> findOriginDescendingAfter(
            final @Param("originId") UUID originId,
            final @Param("cursor") UUID cursor,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("unfilteredType") boolean unfilteredType,
            final @Param("type") String type,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from relationship where target_id = :targetId " + VISIBLE
            + " order by origin_id asc limit :limit")
    List<RelationshipJpaEntity> findTargetAscending(
            final @Param("targetId") UUID targetId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("unfilteredType") boolean unfilteredType,
            final @Param("type") String type,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from relationship where target_id = :targetId and origin_id > :cursor "
            + VISIBLE + " order by origin_id asc limit :limit")
    List<RelationshipJpaEntity> findTargetAscendingAfter(
            final @Param("targetId") UUID targetId,
            final @Param("cursor") UUID cursor,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("unfilteredType") boolean unfilteredType,
            final @Param("type") String type,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from relationship where target_id = :targetId " + VISIBLE
            + " order by origin_id desc limit :limit")
    List<RelationshipJpaEntity> findTargetDescending(
            final @Param("targetId") UUID targetId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("unfilteredType") boolean unfilteredType,
            final @Param("type") String type,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from relationship where target_id = :targetId and origin_id < :cursor "
            + VISIBLE + " order by origin_id desc limit :limit")
    List<RelationshipJpaEntity> findTargetDescendingAfter(
            final @Param("targetId") UUID targetId,
            final @Param("cursor") UUID cursor,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("unfilteredType") boolean unfilteredType,
            final @Param("type") String type,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select count(*) from relationship where origin_id = :originId and target_id > :cursor "
            + VISIBLE)
    long countOriginAfter(
            final @Param("originId") UUID originId,
            final @Param("cursor") UUID cursor,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("unfilteredType") boolean unfilteredType,
            final @Param("type") String type);

    @Query(nativeQuery = true, value = "select count(*) from relationship where origin_id = :originId and target_id < :cursor "
            + VISIBLE)
    long countOriginBefore(
            final @Param("originId") UUID originId,
            final @Param("cursor") UUID cursor,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("unfilteredType") boolean unfilteredType,
            final @Param("type") String type);

    @Query(nativeQuery = true, value = "select count(*) from relationship where target_id = :targetId and origin_id > :cursor "
            + VISIBLE)
    long countTargetAfter(
            final @Param("targetId") UUID targetId,
            final @Param("cursor") UUID cursor,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("unfilteredType") boolean unfilteredType,
            final @Param("type") String type);

    @Query(nativeQuery = true, value = "select count(*) from relationship where target_id = :targetId and origin_id < :cursor "
            + VISIBLE)
    long countTargetBefore(
            final @Param("targetId") UUID targetId,
            final @Param("cursor") UUID cursor,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("unfilteredType") boolean unfilteredType,
            final @Param("type") String type);

}
