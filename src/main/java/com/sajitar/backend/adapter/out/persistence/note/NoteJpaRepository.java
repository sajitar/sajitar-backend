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

    @Query(nativeQuery = true, value = "select * from note where note_id is null and profile_id = :profileId " + VISIBLE
            + " order by id asc limit :limit")
    List<NoteJpaEntity> findPageByProfileId(
            final @Param("profileId") UUID profileId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where note_id is null and profile_id = :profileId and id > :lastSeenId "
            + VISIBLE + " order by id asc limit :limit")
    List<NoteJpaEntity> findPageByProfileIdAfter(
            final @Param("profileId") UUID profileId,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where note_id is null and profile_id = :profileId " + VISIBLE
            + " order by id desc limit :limit")
    List<NoteJpaEntity> findPageByProfileIdDescending(
            final @Param("profileId") UUID profileId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where note_id is null and profile_id = :profileId and id < :lastSeenId "
            + VISIBLE + " order by id desc limit :limit")
    List<NoteJpaEntity> findPageByProfileIdDescendingAfter(
            final @Param("profileId") UUID profileId,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where note_id is null and profile_id = :profileId and type = cast(:type as note_type) "
            + VISIBLE + " order by id asc limit :limit")
    List<NoteJpaEntity> findPageByProfileIdAndType(
            final @Param("profileId") UUID profileId,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where note_id is null and profile_id = :profileId and type = cast(:type as note_type) "
            + "and id > :lastSeenId " + VISIBLE + " order by id asc limit :limit")
    List<NoteJpaEntity> findPageByProfileIdAndTypeAfter(
            final @Param("profileId") UUID profileId,
            final @Param("type") String type,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where note_id is null and profile_id = :profileId and type = cast(:type as note_type) "
            + VISIBLE + " order by id desc limit :limit")
    List<NoteJpaEntity> findPageByProfileIdAndTypeDescending(
            final @Param("profileId") UUID profileId,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where note_id is null and profile_id = :profileId and type = cast(:type as note_type) "
            + "and id < :lastSeenId " + VISIBLE + " order by id desc limit :limit")
    List<NoteJpaEntity> findPageByProfileIdAndTypeDescendingAfter(
            final @Param("profileId") UUID profileId,
            final @Param("type") String type,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select count(*) from note where note_id is null and profile_id = :profileId and id > :lastSeenId "
            + VISIBLE)
    long countByProfileIdAndIdAfter(
            final @Param("profileId") UUID profileId,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster);

    @Query(nativeQuery = true, value = "select count(*) from note where note_id is null and profile_id = :profileId and id < :lastSeenId "
            + VISIBLE)
    long countByProfileIdAndIdBefore(
            final @Param("profileId") UUID profileId,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster);

    @Query(nativeQuery = true, value = "select count(*) from note where note_id is null and profile_id = :profileId "
            + "and type = cast(:type as note_type) and id > :lastSeenId " + VISIBLE)
    long countByProfileIdAndTypeAndIdAfter(
            final @Param("profileId") UUID profileId,
            final @Param("type") String type,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster);

    @Query(nativeQuery = true, value = "select count(*) from note where note_id is null and profile_id = :profileId "
            + "and type = cast(:type as note_type) and id < :lastSeenId " + VISIBLE)
    long countByProfileIdAndTypeAndIdBefore(
            final @Param("profileId") UUID profileId,
            final @Param("type") String type,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster);

    @Query(nativeQuery = true, value = "select * from note where note_id is null and true " + VISIBLE + " order by id asc limit :limit")
    List<NoteJpaEntity> findPage(
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where note_id is null and id > :lastSeenId " + VISIBLE
            + " order by id asc limit :limit")
    List<NoteJpaEntity> findPageAfter(
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where note_id is null and true " + VISIBLE + " order by id desc limit :limit")
    List<NoteJpaEntity> findPageDescending(
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where note_id is null and id < :lastSeenId " + VISIBLE
            + " order by id desc limit :limit")
    List<NoteJpaEntity> findPageDescendingAfter(
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where note_id is null and type = cast(:type as note_type) " + VISIBLE
            + " order by id asc limit :limit")
    List<NoteJpaEntity> findPageByType(
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where note_id is null and type = cast(:type as note_type) and id > :lastSeenId "
            + VISIBLE + " order by id asc limit :limit")
    List<NoteJpaEntity> findPageByTypeAfter(
            final @Param("type") String type,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where note_id is null and type = cast(:type as note_type) " + VISIBLE
            + " order by id desc limit :limit")
    List<NoteJpaEntity> findPageByTypeDescending(
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where note_id is null and type = cast(:type as note_type) and id < :lastSeenId "
            + VISIBLE + " order by id desc limit :limit")
    List<NoteJpaEntity> findPageByTypeDescendingAfter(
            final @Param("type") String type,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select count(*) from note where note_id is null and id > :lastSeenId " + VISIBLE)
    long countByIdAfter(
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster);

    @Query(nativeQuery = true, value = "select count(*) from note where note_id is null and id < :lastSeenId " + VISIBLE)
    long countByIdBefore(
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster);

    @Query(nativeQuery = true, value = "select count(*) from note where note_id is null and type = cast(:type as note_type) and id > :lastSeenId "
            + VISIBLE)
    long countByTypeAndIdAfter(
            final @Param("type") String type,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster);

    @Query(nativeQuery = true, value = "select count(*) from note where note_id is null and type = cast(:type as note_type) and id < :lastSeenId "
            + VISIBLE)
    long countByTypeAndIdBefore(
            final @Param("type") String type,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster);

    String SUBNOTE_VISIBLE = """
            and (
              :viewerIsMaster
              or note.profile_id = :viewerId
              or exists (
                select 1 from note parent_owner
                where parent_owner.id = note.note_id
                  and parent_owner.profile_id = :viewerId
              )
              or (
                not note.hide
                and not exists (
                  select 1 from relationship blocked_pair
                  where blocked_pair.type = cast('BLOCKED' as relationship_type)
                    and (
                      (blocked_pair.origin_id = note.profile_id and blocked_pair.target_id = :viewerId)
                      or (blocked_pair.origin_id = :viewerId and blocked_pair.target_id = note.profile_id)
                    )
                )
                and (
                  note.type = cast('PUBLIC' as note_type)
                  or (
                    note.type = cast('PROTECTED' as note_type)
                    and exists (
                      select 1 from relationship accepted_pair
                      where accepted_pair.origin_id = :viewerId
                        and accepted_pair.target_id = note.profile_id
                        and accepted_pair.type = cast('ACCEPTED' as relationship_type)
                        and not accepted_pair.hide
                    )
                  )
                )
                and exists (
                  select 1 from note parent
                  where parent.id = note.note_id
                    and not parent.hide
                    and not exists (
                      select 1 from relationship parent_blocked
                      where parent_blocked.type = cast('BLOCKED' as relationship_type)
                        and (
                          (parent_blocked.origin_id = parent.profile_id and parent_blocked.target_id = :viewerId)
                          or (parent_blocked.origin_id = :viewerId and parent_blocked.target_id = parent.profile_id)
                        )
                    )
                    and (
                      parent.type = cast('PUBLIC' as note_type)
                      or (
                        parent.type = cast('PROTECTED' as note_type)
                        and exists (
                          select 1 from relationship parent_accepted
                          where parent_accepted.origin_id = :viewerId
                            and parent_accepted.target_id = parent.profile_id
                            and parent_accepted.type = cast('ACCEPTED' as relationship_type)
                            and not parent_accepted.hide
                        )
                      )
                    )
                )
              )
            )
            """;

    String SUBNOTE_SCOPE = " note_id is not null and (cast(:noteId as uuid) is null or note_id = :noteId) ";

    @Query(nativeQuery = true, value = "select * from note where" + SUBNOTE_SCOPE + "and profile_id = :profileId "
            + SUBNOTE_VISIBLE + " order by id asc limit :limit")
    List<NoteJpaEntity> findSubnotePageByProfileId(
            final @Param("profileId") UUID profileId,
            final @Param("noteId") UUID noteId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where" + SUBNOTE_SCOPE
            + "and profile_id = :profileId and id > :lastSeenId " + SUBNOTE_VISIBLE + " order by id asc limit :limit")
    List<NoteJpaEntity> findSubnotePageByProfileIdAfter(
            final @Param("profileId") UUID profileId,
            final @Param("noteId") UUID noteId,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where" + SUBNOTE_SCOPE + "and profile_id = :profileId "
            + SUBNOTE_VISIBLE + " order by id desc limit :limit")
    List<NoteJpaEntity> findSubnotePageByProfileIdDescending(
            final @Param("profileId") UUID profileId,
            final @Param("noteId") UUID noteId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where" + SUBNOTE_SCOPE
            + "and profile_id = :profileId and id < :lastSeenId " + SUBNOTE_VISIBLE + " order by id desc limit :limit")
    List<NoteJpaEntity> findSubnotePageByProfileIdDescendingAfter(
            final @Param("profileId") UUID profileId,
            final @Param("noteId") UUID noteId,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where" + SUBNOTE_SCOPE
            + "and profile_id = :profileId and type = cast(:type as note_type) " + SUBNOTE_VISIBLE
            + " order by id asc limit :limit")
    List<NoteJpaEntity> findSubnotePageByProfileIdAndType(
            final @Param("profileId") UUID profileId,
            final @Param("noteId") UUID noteId,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where" + SUBNOTE_SCOPE
            + "and profile_id = :profileId and type = cast(:type as note_type) and id > :lastSeenId " + SUBNOTE_VISIBLE
            + " order by id asc limit :limit")
    List<NoteJpaEntity> findSubnotePageByProfileIdAndTypeAfter(
            final @Param("profileId") UUID profileId,
            final @Param("noteId") UUID noteId,
            final @Param("type") String type,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where" + SUBNOTE_SCOPE
            + "and profile_id = :profileId and type = cast(:type as note_type) " + SUBNOTE_VISIBLE
            + " order by id desc limit :limit")
    List<NoteJpaEntity> findSubnotePageByProfileIdAndTypeDescending(
            final @Param("profileId") UUID profileId,
            final @Param("noteId") UUID noteId,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where" + SUBNOTE_SCOPE
            + "and profile_id = :profileId and type = cast(:type as note_type) and id < :lastSeenId " + SUBNOTE_VISIBLE
            + " order by id desc limit :limit")
    List<NoteJpaEntity> findSubnotePageByProfileIdAndTypeDescendingAfter(
            final @Param("profileId") UUID profileId,
            final @Param("noteId") UUID noteId,
            final @Param("type") String type,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select count(*) from note where" + SUBNOTE_SCOPE
            + "and profile_id = :profileId and id > :lastSeenId " + SUBNOTE_VISIBLE)
    long countSubnotesByProfileIdAndIdAfter(
            final @Param("profileId") UUID profileId,
            final @Param("noteId") UUID noteId,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster);

    @Query(nativeQuery = true, value = "select count(*) from note where" + SUBNOTE_SCOPE
            + "and profile_id = :profileId and id < :lastSeenId " + SUBNOTE_VISIBLE)
    long countSubnotesByProfileIdAndIdBefore(
            final @Param("profileId") UUID profileId,
            final @Param("noteId") UUID noteId,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster);

    @Query(nativeQuery = true, value = "select count(*) from note where" + SUBNOTE_SCOPE
            + "and profile_id = :profileId and type = cast(:type as note_type) and id > :lastSeenId " + SUBNOTE_VISIBLE)
    long countSubnotesByProfileIdAndTypeAndIdAfter(
            final @Param("profileId") UUID profileId,
            final @Param("noteId") UUID noteId,
            final @Param("type") String type,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster);

    @Query(nativeQuery = true, value = "select count(*) from note where" + SUBNOTE_SCOPE
            + "and profile_id = :profileId and type = cast(:type as note_type) and id < :lastSeenId " + SUBNOTE_VISIBLE)
    long countSubnotesByProfileIdAndTypeAndIdBefore(
            final @Param("profileId") UUID profileId,
            final @Param("noteId") UUID noteId,
            final @Param("type") String type,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster);

    @Query(nativeQuery = true, value = "select * from note where" + SUBNOTE_SCOPE + SUBNOTE_VISIBLE
            + " order by id asc limit :limit")
    List<NoteJpaEntity> findSubnotePage(
            final @Param("noteId") UUID noteId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where" + SUBNOTE_SCOPE + "and id > :lastSeenId "
            + SUBNOTE_VISIBLE + " order by id asc limit :limit")
    List<NoteJpaEntity> findSubnotePageAfter(
            final @Param("noteId") UUID noteId,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where" + SUBNOTE_SCOPE + SUBNOTE_VISIBLE
            + " order by id desc limit :limit")
    List<NoteJpaEntity> findSubnotePageDescending(
            final @Param("noteId") UUID noteId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where" + SUBNOTE_SCOPE + "and id < :lastSeenId "
            + SUBNOTE_VISIBLE + " order by id desc limit :limit")
    List<NoteJpaEntity> findSubnotePageDescendingAfter(
            final @Param("noteId") UUID noteId,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where" + SUBNOTE_SCOPE
            + "and type = cast(:type as note_type) " + SUBNOTE_VISIBLE + " order by id asc limit :limit")
    List<NoteJpaEntity> findSubnotePageByType(
            final @Param("noteId") UUID noteId,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where" + SUBNOTE_SCOPE
            + "and type = cast(:type as note_type) and id > :lastSeenId " + SUBNOTE_VISIBLE
            + " order by id asc limit :limit")
    List<NoteJpaEntity> findSubnotePageByTypeAfter(
            final @Param("noteId") UUID noteId,
            final @Param("type") String type,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where" + SUBNOTE_SCOPE
            + "and type = cast(:type as note_type) " + SUBNOTE_VISIBLE + " order by id desc limit :limit")
    List<NoteJpaEntity> findSubnotePageByTypeDescending(
            final @Param("noteId") UUID noteId,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select * from note where" + SUBNOTE_SCOPE
            + "and type = cast(:type as note_type) and id < :lastSeenId " + SUBNOTE_VISIBLE
            + " order by id desc limit :limit")
    List<NoteJpaEntity> findSubnotePageByTypeDescendingAfter(
            final @Param("noteId") UUID noteId,
            final @Param("type") String type,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select count(*) from note where" + SUBNOTE_SCOPE + "and id > :lastSeenId "
            + SUBNOTE_VISIBLE)
    long countSubnotesByIdAfter(
            final @Param("noteId") UUID noteId,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster);

    @Query(nativeQuery = true, value = "select count(*) from note where" + SUBNOTE_SCOPE + "and id < :lastSeenId "
            + SUBNOTE_VISIBLE)
    long countSubnotesByIdBefore(
            final @Param("noteId") UUID noteId,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster);

    @Query(nativeQuery = true, value = "select count(*) from note where" + SUBNOTE_SCOPE
            + "and type = cast(:type as note_type) and id > :lastSeenId " + SUBNOTE_VISIBLE)
    long countSubnotesByTypeAndIdAfter(
            final @Param("noteId") UUID noteId,
            final @Param("type") String type,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster);

    @Query(nativeQuery = true, value = "select count(*) from note where" + SUBNOTE_SCOPE
            + "and type = cast(:type as note_type) and id < :lastSeenId " + SUBNOTE_VISIBLE)
    long countSubnotesByTypeAndIdBefore(
            final @Param("noteId") UUID noteId,
            final @Param("type") String type,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster);

}
