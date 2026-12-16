package com.sajitar.backend.adapter.out.persistence.note;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NoteJpaRepository extends JpaRepository<NoteJpaEntity, UUID> {

    String VISIBLE = """
            and (
              :viewerIsMaster
              or profile_id = :viewerId
              or (
                not hide
                and not exists (
                  select 1 from relationship blocked_pair
                  where blocked_pair.type = cast('BLOCKED' as relationship_type)
                    and (
                      (blocked_pair.origin_id = note.profile_id and blocked_pair.target_id = :viewerId)
                      or (blocked_pair.origin_id = :viewerId and blocked_pair.target_id = note.profile_id)
                    )
                )
                and (
                  type = cast('PUBLIC' as note_type)
                  or (
                    type = cast('PROTECTED' as note_type)
                    and exists (
                      select 1 from relationship accepted_pair
                      where accepted_pair.origin_id = :viewerId
                        and accepted_pair.target_id = note.profile_id
                        and accepted_pair.type = cast('ACCEPTED' as relationship_type)
                        and not accepted_pair.hide
                    )
                  )
                )
              )
            )
            """;

    @Query(nativeQuery = true, value = "select * from note where profile_id = :profileId " + VISIBLE
            + " order by id asc limit :limit")
    List<NoteJpaEntity> findPageByProfileId(
            final @Param("profileId") UUID profileId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where profile_id = :profileId and id > :lastSeenId "
            + VISIBLE + " order by id asc limit :limit")
    List<NoteJpaEntity> findPageByProfileIdAfter(
            final @Param("profileId") UUID profileId,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where profile_id = :profileId " + VISIBLE
            + " order by id desc limit :limit")
    List<NoteJpaEntity> findPageByProfileIdDescending(
            final @Param("profileId") UUID profileId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where profile_id = :profileId and id < :lastSeenId "
            + VISIBLE + " order by id desc limit :limit")
    List<NoteJpaEntity> findPageByProfileIdDescendingAfter(
            final @Param("profileId") UUID profileId,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where profile_id = :profileId and type = cast(:type as note_type) "
            + VISIBLE + " order by id asc limit :limit")
    List<NoteJpaEntity> findPageByProfileIdAndType(
            final @Param("profileId") UUID profileId,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where profile_id = :profileId and type = cast(:type as note_type) "
            + "and id > :lastSeenId " + VISIBLE + " order by id asc limit :limit")
    List<NoteJpaEntity> findPageByProfileIdAndTypeAfter(
            final @Param("profileId") UUID profileId,
            final @Param("type") String type,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where profile_id = :profileId and type = cast(:type as note_type) "
            + VISIBLE + " order by id desc limit :limit")
    List<NoteJpaEntity> findPageByProfileIdAndTypeDescending(
            final @Param("profileId") UUID profileId,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where profile_id = :profileId and type = cast(:type as note_type) "
            + "and id < :lastSeenId " + VISIBLE + " order by id desc limit :limit")
    List<NoteJpaEntity> findPageByProfileIdAndTypeDescendingAfter(
            final @Param("profileId") UUID profileId,
            final @Param("type") String type,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select count(*) from note where profile_id = :profileId and id > :lastSeenId "
            + VISIBLE)
    long countByProfileIdAndIdAfter(
            final @Param("profileId") UUID profileId,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster);

    @Query(nativeQuery = true, value = "select count(*) from note where profile_id = :profileId and id < :lastSeenId "
            + VISIBLE)
    long countByProfileIdAndIdBefore(
            final @Param("profileId") UUID profileId,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster);

    @Query(nativeQuery = true, value = "select count(*) from note where profile_id = :profileId "
            + "and type = cast(:type as note_type) and id > :lastSeenId " + VISIBLE)
    long countByProfileIdAndTypeAndIdAfter(
            final @Param("profileId") UUID profileId,
            final @Param("type") String type,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster);

    @Query(nativeQuery = true, value = "select count(*) from note where profile_id = :profileId "
            + "and type = cast(:type as note_type) and id < :lastSeenId " + VISIBLE)
    long countByProfileIdAndTypeAndIdBefore(
            final @Param("profileId") UUID profileId,
            final @Param("type") String type,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster);

    @Query(nativeQuery = true, value = "select * from note where true " + VISIBLE + " order by id asc limit :limit")
    List<NoteJpaEntity> findPage(
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where id > :lastSeenId " + VISIBLE
            + " order by id asc limit :limit")
    List<NoteJpaEntity> findPageAfter(
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where true " + VISIBLE + " order by id desc limit :limit")
    List<NoteJpaEntity> findPageDescending(
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where id < :lastSeenId " + VISIBLE
            + " order by id desc limit :limit")
    List<NoteJpaEntity> findPageDescendingAfter(
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where type = cast(:type as note_type) " + VISIBLE
            + " order by id asc limit :limit")
    List<NoteJpaEntity> findPageByType(
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where type = cast(:type as note_type) and id > :lastSeenId "
            + VISIBLE + " order by id asc limit :limit")
    List<NoteJpaEntity> findPageByTypeAfter(
            final @Param("type") String type,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where type = cast(:type as note_type) " + VISIBLE
            + " order by id desc limit :limit")
    List<NoteJpaEntity> findPageByTypeDescending(
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where type = cast(:type as note_type) and id < :lastSeenId "
            + VISIBLE + " order by id desc limit :limit")
    List<NoteJpaEntity> findPageByTypeDescendingAfter(
            final @Param("type") String type,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select count(*) from note where id > :lastSeenId " + VISIBLE)
    long countByIdAfter(
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster);

    @Query(nativeQuery = true, value = "select count(*) from note where id < :lastSeenId " + VISIBLE)
    long countByIdBefore(
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster);

    @Query(nativeQuery = true, value = "select count(*) from note where type = cast(:type as note_type) and id > :lastSeenId "
            + VISIBLE)
    long countByTypeAndIdAfter(
            final @Param("type") String type,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster);

    @Query(nativeQuery = true, value = "select count(*) from note where type = cast(:type as note_type) and id < :lastSeenId "
            + VISIBLE)
    long countByTypeAndIdBefore(
            final @Param("type") String type,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster);

}
