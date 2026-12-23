package com.sajitar.backend.adapter.out.persistence.profile;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProfileJpaRepository extends JpaRepository<ProfileJpaEntity, UUID> {

    Optional<ProfileJpaEntity> findByEmail(String email);

    Optional<ProfileJpaEntity> findByNick(String nick);

    @Query(nativeQuery = true, value = "select purify(:text)")
    String purify(final @Param("text") String text);

    @Query(nativeQuery = true, value = """
            select p.id from profile p
            inner join checker c on c.profile_id = p.id and c.type = CAST(:verifyEmail AS checker_type)
            where p.id < :cutoffId
            """)
    List<UUID> findUnverifiedCreatedBefore(
            final @Param("verifyEmail") String verifyEmail,
            final @Param("cutoffId") UUID cutoffId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where id <> :viewerId
            order by (name_purified, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterAllAscending(
            final @Param("limit") int limit,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where (name_purified, id) > (purify(:lastSeenName), :lastSeenId)
              and id <> :viewerId
            order by (name_purified, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterAllAscendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where id <> :viewerId
            order by (name_purified, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterAllDescending(
            final @Param("limit") int limit,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where (name_purified, id) < (purify(:lastSeenName), :lastSeenId)
              and id <> :viewerId
            order by (name_purified, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterAllDescendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            order by (name_purified, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterAllVerifiedAscending(
            final @Param("limit") int limit,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where (name_purified, id) > (purify(:lastSeenName), :lastSeenId)
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            order by (name_purified, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterAllVerifiedAscendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            order by (name_purified, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterAllVerifiedDescending(
            final @Param("limit") int limit,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where (name_purified, id) < (purify(:lastSeenName), :lastSeenId)
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            order by (name_purified, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterAllVerifiedDescendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select profile.* from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and profile.id <> :viewerId
            order by (profile.name_purified, profile.id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterAllUnverifiedAscending(
            final @Param("limit") int limit,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select profile.* from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and (profile.name_purified, profile.id) > (purify(:lastSeenName), :lastSeenId)
              and profile.id <> :viewerId
            order by (profile.name_purified, profile.id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterAllUnverifiedAscendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select profile.* from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and profile.id <> :viewerId
            order by (profile.name_purified, profile.id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterAllUnverifiedDescending(
            final @Param("limit") int limit,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select profile.* from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and (profile.name_purified, profile.id) < (purify(:lastSeenName), :lastSeenId)
              and profile.id <> :viewerId
            order by (profile.name_purified, profile.id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterAllUnverifiedDescendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type <> CAST('READER' AS profile_type)
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and not exists (
                select 1 from relationship r
                where r.origin_id = profile.id
                  and r.target_id = :viewerId
                  and r.type = CAST('BLOCKED' AS relationship_type)
              )
              and id <> :viewerId
            order by (name_purified, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findListedAllAscending(
            final @Param("limit") int limit,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type <> CAST('READER' AS profile_type)
              and (name_purified, id) > (purify(:lastSeenName), :lastSeenId)
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and not exists (
                select 1 from relationship r
                where r.origin_id = profile.id
                  and r.target_id = :viewerId
                  and r.type = CAST('BLOCKED' AS relationship_type)
              )
              and id <> :viewerId
            order by (name_purified, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findListedAllAscendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type <> CAST('READER' AS profile_type)
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and not exists (
                select 1 from relationship r
                where r.origin_id = profile.id
                  and r.target_id = :viewerId
                  and r.type = CAST('BLOCKED' AS relationship_type)
              )
              and id <> :viewerId
            order by (name_purified, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findListedAllDescending(
            final @Param("limit") int limit,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type <> CAST('READER' AS profile_type)
              and (name_purified, id) < (purify(:lastSeenName), :lastSeenId)
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and not exists (
                select 1 from relationship r
                where r.origin_id = profile.id
                  and r.target_id = :viewerId
                  and r.type = CAST('BLOCKED' AS relationship_type)
              )
              and id <> :viewerId
            order by (name_purified, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findListedAllDescendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type = CAST(:type AS profile_type)
              and id <> :viewerId
            order by (name_purified, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedAllAscending(
            final @Param("limit") int limit,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type = CAST(:type AS profile_type)
              and (name_purified, id) > (purify(:lastSeenName), :lastSeenId)
              and id <> :viewerId
            order by (name_purified, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedAllAscendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type = CAST(:type AS profile_type)
              and id <> :viewerId
            order by (name_purified, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedAllDescending(
            final @Param("limit") int limit,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type = CAST(:type AS profile_type)
              and (name_purified, id) < (purify(:lastSeenName), :lastSeenId)
              and id <> :viewerId
            order by (name_purified, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedAllDescendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type = CAST(:type AS profile_type)
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            order by (name_purified, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedAllVerifiedAscending(
            final @Param("limit") int limit,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type = CAST(:type AS profile_type)
              and (name_purified, id) > (purify(:lastSeenName), :lastSeenId)
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            order by (name_purified, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedAllVerifiedAscendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type = CAST(:type AS profile_type)
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            order by (name_purified, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedAllVerifiedDescending(
            final @Param("limit") int limit,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type = CAST(:type AS profile_type)
              and (name_purified, id) < (purify(:lastSeenName), :lastSeenId)
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            order by (name_purified, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedAllVerifiedDescendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select profile.* from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and profile.type = CAST(:type AS profile_type)
              and profile.id <> :viewerId
            order by (profile.name_purified, profile.id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedAllUnverifiedAscending(
            final @Param("limit") int limit,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select profile.* from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and profile.type = CAST(:type AS profile_type)
              and (profile.name_purified, profile.id) > (purify(:lastSeenName), :lastSeenId)
              and profile.id <> :viewerId
            order by (profile.name_purified, profile.id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedAllUnverifiedAscendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select profile.* from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and profile.type = CAST(:type AS profile_type)
              and profile.id <> :viewerId
            order by (profile.name_purified, profile.id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedAllUnverifiedDescending(
            final @Param("limit") int limit,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select profile.* from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and profile.type = CAST(:type AS profile_type)
              and (profile.name_purified, profile.id) < (purify(:lastSeenName), :lastSeenId)
              and profile.id <> :viewerId
            order by (profile.name_purified, profile.id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedAllUnverifiedDescendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where name_purified like :pattern
              and id <> :viewerId
            order by (name_purified, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterNameAscending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where (name_purified, id) > (purify(:lastSeenName), :lastSeenId)
              and name_purified like :pattern
              and id <> :viewerId
            order by (name_purified, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterNameAscendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where name_purified like :pattern
              and id <> :viewerId
            order by (name_purified, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterNameDescending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where (name_purified, id) < (purify(:lastSeenName), :lastSeenId)
              and name_purified like :pattern
              and id <> :viewerId
            order by (name_purified, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterNameDescendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where name_purified like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            order by (name_purified, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterNameVerifiedAscending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where (name_purified, id) > (purify(:lastSeenName), :lastSeenId)
              and name_purified like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            order by (name_purified, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterNameVerifiedAscendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where name_purified like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            order by (name_purified, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterNameVerifiedDescending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where (name_purified, id) < (purify(:lastSeenName), :lastSeenId)
              and name_purified like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            order by (name_purified, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterNameVerifiedDescendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select profile.* from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and profile.name_purified like :pattern
              and profile.id <> :viewerId
            order by (profile.name_purified, profile.id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterNameUnverifiedAscending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select profile.* from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and (profile.name_purified, profile.id) > (purify(:lastSeenName), :lastSeenId)
              and profile.name_purified like :pattern
              and profile.id <> :viewerId
            order by (profile.name_purified, profile.id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterNameUnverifiedAscendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select profile.* from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and profile.name_purified like :pattern
              and profile.id <> :viewerId
            order by (profile.name_purified, profile.id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterNameUnverifiedDescending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select profile.* from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and (profile.name_purified, profile.id) < (purify(:lastSeenName), :lastSeenId)
              and profile.name_purified like :pattern
              and profile.id <> :viewerId
            order by (profile.name_purified, profile.id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterNameUnverifiedDescendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type <> CAST('READER' AS profile_type)
              and name_purified like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and not exists (
                select 1 from relationship r
                where r.origin_id = profile.id
                  and r.target_id = :viewerId
                  and r.type = CAST('BLOCKED' AS relationship_type)
              )
              and id <> :viewerId
            order by (name_purified, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findListedNameAscending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type <> CAST('READER' AS profile_type)
              and (name_purified, id) > (purify(:lastSeenName), :lastSeenId)
              and name_purified like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and not exists (
                select 1 from relationship r
                where r.origin_id = profile.id
                  and r.target_id = :viewerId
                  and r.type = CAST('BLOCKED' AS relationship_type)
              )
              and id <> :viewerId
            order by (name_purified, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findListedNameAscendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type <> CAST('READER' AS profile_type)
              and name_purified like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and not exists (
                select 1 from relationship r
                where r.origin_id = profile.id
                  and r.target_id = :viewerId
                  and r.type = CAST('BLOCKED' AS relationship_type)
              )
              and id <> :viewerId
            order by (name_purified, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findListedNameDescending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type <> CAST('READER' AS profile_type)
              and (name_purified, id) < (purify(:lastSeenName), :lastSeenId)
              and name_purified like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and not exists (
                select 1 from relationship r
                where r.origin_id = profile.id
                  and r.target_id = :viewerId
                  and r.type = CAST('BLOCKED' AS relationship_type)
              )
              and id <> :viewerId
            order by (name_purified, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findListedNameDescendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type = CAST(:type AS profile_type)
              and name_purified like :pattern
              and id <> :viewerId
            order by (name_purified, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedNameAscending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type = CAST(:type AS profile_type)
              and (name_purified, id) > (purify(:lastSeenName), :lastSeenId)
              and name_purified like :pattern
              and id <> :viewerId
            order by (name_purified, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedNameAscendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type = CAST(:type AS profile_type)
              and name_purified like :pattern
              and id <> :viewerId
            order by (name_purified, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedNameDescending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type = CAST(:type AS profile_type)
              and (name_purified, id) < (purify(:lastSeenName), :lastSeenId)
              and name_purified like :pattern
              and id <> :viewerId
            order by (name_purified, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedNameDescendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type = CAST(:type AS profile_type)
              and name_purified like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            order by (name_purified, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedNameVerifiedAscending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type = CAST(:type AS profile_type)
              and (name_purified, id) > (purify(:lastSeenName), :lastSeenId)
              and name_purified like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            order by (name_purified, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedNameVerifiedAscendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type = CAST(:type AS profile_type)
              and name_purified like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            order by (name_purified, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedNameVerifiedDescending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type = CAST(:type AS profile_type)
              and (name_purified, id) < (purify(:lastSeenName), :lastSeenId)
              and name_purified like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            order by (name_purified, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedNameVerifiedDescendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select profile.* from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and profile.type = CAST(:type AS profile_type)
              and profile.name_purified like :pattern
              and profile.id <> :viewerId
            order by (profile.name_purified, profile.id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedNameUnverifiedAscending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select profile.* from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and profile.type = CAST(:type AS profile_type)
              and (profile.name_purified, profile.id) > (purify(:lastSeenName), :lastSeenId)
              and profile.name_purified like :pattern
              and profile.id <> :viewerId
            order by (profile.name_purified, profile.id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedNameUnverifiedAscendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select profile.* from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and profile.type = CAST(:type AS profile_type)
              and profile.name_purified like :pattern
              and profile.id <> :viewerId
            order by (profile.name_purified, profile.id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedNameUnverifiedDescending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select profile.* from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and profile.type = CAST(:type AS profile_type)
              and (profile.name_purified, profile.id) < (purify(:lastSeenName), :lastSeenId)
              and profile.name_purified like :pattern
              and profile.id <> :viewerId
            order by (profile.name_purified, profile.id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedNameUnverifiedDescendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where nick like :pattern
              and id <> :viewerId
            order by (nick, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterNickAscending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where (nick, id) > (purify(:lastSeenNick), :lastSeenId)
              and nick like :pattern
              and id <> :viewerId
            order by (nick, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterNickAscendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where nick like :pattern
              and id <> :viewerId
            order by (nick, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterNickDescending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where (nick, id) < (purify(:lastSeenNick), :lastSeenId)
              and nick like :pattern
              and id <> :viewerId
            order by (nick, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterNickDescendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where nick like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            order by (nick, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterNickVerifiedAscending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where (nick, id) > (purify(:lastSeenNick), :lastSeenId)
              and nick like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            order by (nick, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterNickVerifiedAscendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where nick like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            order by (nick, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterNickVerifiedDescending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where (nick, id) < (purify(:lastSeenNick), :lastSeenId)
              and nick like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            order by (nick, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterNickVerifiedDescendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select profile.* from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and profile.nick like :pattern
              and profile.id <> :viewerId
            order by (profile.nick, profile.id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterNickUnverifiedAscending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select profile.* from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and (profile.nick, profile.id) > (purify(:lastSeenNick), :lastSeenId)
              and profile.nick like :pattern
              and profile.id <> :viewerId
            order by (profile.nick, profile.id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterNickUnverifiedAscendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select profile.* from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and profile.nick like :pattern
              and profile.id <> :viewerId
            order by (profile.nick, profile.id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterNickUnverifiedDescending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select profile.* from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and (profile.nick, profile.id) < (purify(:lastSeenNick), :lastSeenId)
              and profile.nick like :pattern
              and profile.id <> :viewerId
            order by (profile.nick, profile.id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findMasterNickUnverifiedDescendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type <> CAST('READER' AS profile_type)
              and nick like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and not exists (
                select 1 from relationship r
                where r.origin_id = profile.id
                  and r.target_id = :viewerId
                  and r.type = CAST('BLOCKED' AS relationship_type)
              )
              and id <> :viewerId
            order by (nick, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findListedNickAscending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type <> CAST('READER' AS profile_type)
              and (nick, id) > (purify(:lastSeenNick), :lastSeenId)
              and nick like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and not exists (
                select 1 from relationship r
                where r.origin_id = profile.id
                  and r.target_id = :viewerId
                  and r.type = CAST('BLOCKED' AS relationship_type)
              )
              and id <> :viewerId
            order by (nick, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findListedNickAscendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type <> CAST('READER' AS profile_type)
              and nick like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and not exists (
                select 1 from relationship r
                where r.origin_id = profile.id
                  and r.target_id = :viewerId
                  and r.type = CAST('BLOCKED' AS relationship_type)
              )
              and id <> :viewerId
            order by (nick, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findListedNickDescending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type <> CAST('READER' AS profile_type)
              and (nick, id) < (purify(:lastSeenNick), :lastSeenId)
              and nick like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and not exists (
                select 1 from relationship r
                where r.origin_id = profile.id
                  and r.target_id = :viewerId
                  and r.type = CAST('BLOCKED' AS relationship_type)
              )
              and id <> :viewerId
            order by (nick, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findListedNickDescendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type = CAST(:type AS profile_type)
              and nick like :pattern
              and id <> :viewerId
            order by (nick, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedNickAscending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type = CAST(:type AS profile_type)
              and (nick, id) > (purify(:lastSeenNick), :lastSeenId)
              and nick like :pattern
              and id <> :viewerId
            order by (nick, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedNickAscendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type = CAST(:type AS profile_type)
              and nick like :pattern
              and id <> :viewerId
            order by (nick, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedNickDescending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type = CAST(:type AS profile_type)
              and (nick, id) < (purify(:lastSeenNick), :lastSeenId)
              and nick like :pattern
              and id <> :viewerId
            order by (nick, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedNickDescendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type = CAST(:type AS profile_type)
              and nick like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            order by (nick, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedNickVerifiedAscending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type = CAST(:type AS profile_type)
              and (nick, id) > (purify(:lastSeenNick), :lastSeenId)
              and nick like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            order by (nick, id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedNickVerifiedAscendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type = CAST(:type AS profile_type)
              and nick like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            order by (nick, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedNickVerifiedDescending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select * from profile
            where type = CAST(:type AS profile_type)
              and (nick, id) < (purify(:lastSeenNick), :lastSeenId)
              and nick like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            order by (nick, id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedNickVerifiedDescendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select profile.* from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and profile.type = CAST(:type AS profile_type)
              and profile.nick like :pattern
              and profile.id <> :viewerId
            order by (profile.nick, profile.id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedNickUnverifiedAscending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select profile.* from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and profile.type = CAST(:type AS profile_type)
              and (profile.nick, profile.id) > (purify(:lastSeenNick), :lastSeenId)
              and profile.nick like :pattern
              and profile.id <> :viewerId
            order by (profile.nick, profile.id) asc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedNickUnverifiedAscendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select profile.* from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and profile.type = CAST(:type AS profile_type)
              and profile.nick like :pattern
              and profile.id <> :viewerId
            order by (profile.nick, profile.id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedNickUnverifiedDescending(
            final @Param("limit") int limit,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select profile.* from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and profile.type = CAST(:type AS profile_type)
              and (profile.nick, profile.id) < (purify(:lastSeenNick), :lastSeenId)
              and profile.nick like :pattern
              and profile.id <> :viewerId
            order by (profile.nick, profile.id) desc
            limit :limit
            """)
    List<ProfileJpaEntity> findTypedNickUnverifiedDescendingAfter(
            final @Param("limit") int limit,
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = "select count(*) from profile")
    long countForFindAll();

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where
                name_purified like '%' || purify(:name) || '%'
                and (:includeUnverified or not exists (
                    select 1 from checker c
                    where c.profile_id = profile.id and c.type = CAST(:verifyEmail AS checker_type)
                ))
                and (:includeReaders or type <> CAST(:reader AS profile_type)) and (:includeReaders or not exists (select 1 from relationship r where r.origin_id = profile.id and r.target_id = :viewerId and r.type = CAST('BLOCKED' AS relationship_type))) and id <> :viewerId and (:unfilteredType or type = CAST(:type AS profile_type)) and (:unfilteredVerified or (exists (select 1 from checker c where c.profile_id = profile.id and c.type = CAST(:verifyEmail AS checker_type)) = (not :verified)))
            """)
    long countForFindByNameContainingIgnoreCase(
            final @Param("name") String name,
            final @Param("includeUnverified") boolean includeUnverified,
            final @Param("verifyEmail") String verifyEmail,
            final @Param("includeReaders") boolean includeReaders,
            final @Param("reader") String reader,
            final @Param("viewerId") UUID viewerId,
            final @Param("unfilteredType") boolean unfilteredType,
            final @Param("type") String type,
            final @Param("unfilteredVerified") boolean unfilteredVerified,
            final @Param("verified") boolean verified);

    @Query(nativeQuery = true, value = """
            select * from profile
            where nick = purify(:nick)
            and (:includeUnverified or not exists (
                select 1 from checker c
                where c.profile_id = profile.id and c.type = CAST(:verifyEmail AS checker_type)
            ))
            and (:includeReaders or type <> CAST(:reader AS profile_type)) and (:includeReaders or not exists (select 1 from relationship r where r.origin_id = profile.id and r.target_id = :viewerId and r.type = CAST('BLOCKED' AS relationship_type))) and id <> :viewerId and (:unfilteredType or type = CAST(:type AS profile_type)) and (:unfilteredVerified or (exists (select 1 from checker c where c.profile_id = profile.id and c.type = CAST(:verifyEmail AS checker_type)) = (not :verified)))
            """)
    List<ProfileJpaEntity> findByNickEqual(
            final @Param("nick") String nick,
            final @Param("includeUnverified") boolean includeUnverified,
            final @Param("verifyEmail") String verifyEmail,
            final @Param("includeReaders") boolean includeReaders,
            final @Param("reader") String reader,
            final @Param("viewerId") UUID viewerId,
            final @Param("unfilteredType") boolean unfilteredType,
            final @Param("type") String type,
            final @Param("unfilteredVerified") boolean unfilteredVerified,
            final @Param("verified") boolean verified);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where (name_purified, id) > (purify(:lastSeenName), :lastSeenId)
              and id <> :viewerId
            """)
    long countMasterAllAscendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where (name_purified, id) > (purify(:lastSeenName), :lastSeenId)
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            """)
    long countMasterAllVerifiedAscendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and (profile.name_purified, profile.id) > (purify(:lastSeenName), :lastSeenId)
              and profile.id <> :viewerId
            """)
    long countMasterAllUnverifiedAscendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where type <> CAST('READER' AS profile_type)
              and (name_purified, id) > (purify(:lastSeenName), :lastSeenId)
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and not exists (
                select 1 from relationship r
                where r.origin_id = profile.id
                  and r.target_id = :viewerId
                  and r.type = CAST('BLOCKED' AS relationship_type)
              )
              and id <> :viewerId
            """)
    long countListedAllAscendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where type = CAST(:type AS profile_type)
              and (name_purified, id) > (purify(:lastSeenName), :lastSeenId)
              and id <> :viewerId
            """)
    long countTypedAllAscendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where type = CAST(:type AS profile_type)
              and (name_purified, id) > (purify(:lastSeenName), :lastSeenId)
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            """)
    long countTypedAllVerifiedAscendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and profile.type = CAST(:type AS profile_type)
              and (profile.name_purified, profile.id) > (purify(:lastSeenName), :lastSeenId)
              and profile.id <> :viewerId
            """)
    long countTypedAllUnverifiedAscendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where (name_purified, id) < (purify(:lastSeenName), :lastSeenId)
              and id <> :viewerId
            """)
    long countMasterAllDescendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where (name_purified, id) < (purify(:lastSeenName), :lastSeenId)
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            """)
    long countMasterAllVerifiedDescendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and (profile.name_purified, profile.id) < (purify(:lastSeenName), :lastSeenId)
              and profile.id <> :viewerId
            """)
    long countMasterAllUnverifiedDescendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where type <> CAST('READER' AS profile_type)
              and (name_purified, id) < (purify(:lastSeenName), :lastSeenId)
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and not exists (
                select 1 from relationship r
                where r.origin_id = profile.id
                  and r.target_id = :viewerId
                  and r.type = CAST('BLOCKED' AS relationship_type)
              )
              and id <> :viewerId
            """)
    long countListedAllDescendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where type = CAST(:type AS profile_type)
              and (name_purified, id) < (purify(:lastSeenName), :lastSeenId)
              and id <> :viewerId
            """)
    long countTypedAllDescendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where type = CAST(:type AS profile_type)
              and (name_purified, id) < (purify(:lastSeenName), :lastSeenId)
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            """)
    long countTypedAllVerifiedDescendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and profile.type = CAST(:type AS profile_type)
              and (profile.name_purified, profile.id) < (purify(:lastSeenName), :lastSeenId)
              and profile.id <> :viewerId
            """)
    long countTypedAllUnverifiedDescendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where (name_purified, id) > (purify(:lastSeenName), :lastSeenId)
              and name_purified like :pattern
              and id <> :viewerId
            """)
    long countMasterNameAscendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where (name_purified, id) > (purify(:lastSeenName), :lastSeenId)
              and name_purified like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            """)
    long countMasterNameVerifiedAscendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and (profile.name_purified, profile.id) > (purify(:lastSeenName), :lastSeenId)
              and profile.name_purified like :pattern
              and profile.id <> :viewerId
            """)
    long countMasterNameUnverifiedAscendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where type <> CAST('READER' AS profile_type)
              and (name_purified, id) > (purify(:lastSeenName), :lastSeenId)
              and name_purified like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and not exists (
                select 1 from relationship r
                where r.origin_id = profile.id
                  and r.target_id = :viewerId
                  and r.type = CAST('BLOCKED' AS relationship_type)
              )
              and id <> :viewerId
            """)
    long countListedNameAscendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where type = CAST(:type AS profile_type)
              and (name_purified, id) > (purify(:lastSeenName), :lastSeenId)
              and name_purified like :pattern
              and id <> :viewerId
            """)
    long countTypedNameAscendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where type = CAST(:type AS profile_type)
              and (name_purified, id) > (purify(:lastSeenName), :lastSeenId)
              and name_purified like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            """)
    long countTypedNameVerifiedAscendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and profile.type = CAST(:type AS profile_type)
              and (profile.name_purified, profile.id) > (purify(:lastSeenName), :lastSeenId)
              and profile.name_purified like :pattern
              and profile.id <> :viewerId
            """)
    long countTypedNameUnverifiedAscendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where (name_purified, id) < (purify(:lastSeenName), :lastSeenId)
              and name_purified like :pattern
              and id <> :viewerId
            """)
    long countMasterNameDescendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where (name_purified, id) < (purify(:lastSeenName), :lastSeenId)
              and name_purified like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            """)
    long countMasterNameVerifiedDescendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and (profile.name_purified, profile.id) < (purify(:lastSeenName), :lastSeenId)
              and profile.name_purified like :pattern
              and profile.id <> :viewerId
            """)
    long countMasterNameUnverifiedDescendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where type <> CAST('READER' AS profile_type)
              and (name_purified, id) < (purify(:lastSeenName), :lastSeenId)
              and name_purified like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and not exists (
                select 1 from relationship r
                where r.origin_id = profile.id
                  and r.target_id = :viewerId
                  and r.type = CAST('BLOCKED' AS relationship_type)
              )
              and id <> :viewerId
            """)
    long countListedNameDescendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where type = CAST(:type AS profile_type)
              and (name_purified, id) < (purify(:lastSeenName), :lastSeenId)
              and name_purified like :pattern
              and id <> :viewerId
            """)
    long countTypedNameDescendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where type = CAST(:type AS profile_type)
              and (name_purified, id) < (purify(:lastSeenName), :lastSeenId)
              and name_purified like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            """)
    long countTypedNameVerifiedDescendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and profile.type = CAST(:type AS profile_type)
              and (profile.name_purified, profile.id) < (purify(:lastSeenName), :lastSeenId)
              and profile.name_purified like :pattern
              and profile.id <> :viewerId
            """)
    long countTypedNameUnverifiedDescendingAfter(
            final @Param("lastSeenName") String lastSeenName,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where (nick, id) > (purify(:lastSeenNick), :lastSeenId)
              and nick like :pattern
              and id <> :viewerId
            """)
    long countMasterNickAscendingAfter(
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where (nick, id) > (purify(:lastSeenNick), :lastSeenId)
              and nick like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            """)
    long countMasterNickVerifiedAscendingAfter(
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and (profile.nick, profile.id) > (purify(:lastSeenNick), :lastSeenId)
              and profile.nick like :pattern
              and profile.id <> :viewerId
            """)
    long countMasterNickUnverifiedAscendingAfter(
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where type <> CAST('READER' AS profile_type)
              and (nick, id) > (purify(:lastSeenNick), :lastSeenId)
              and nick like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and not exists (
                select 1 from relationship r
                where r.origin_id = profile.id
                  and r.target_id = :viewerId
                  and r.type = CAST('BLOCKED' AS relationship_type)
              )
              and id <> :viewerId
            """)
    long countListedNickAscendingAfter(
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where type = CAST(:type AS profile_type)
              and (nick, id) > (purify(:lastSeenNick), :lastSeenId)
              and nick like :pattern
              and id <> :viewerId
            """)
    long countTypedNickAscendingAfter(
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where type = CAST(:type AS profile_type)
              and (nick, id) > (purify(:lastSeenNick), :lastSeenId)
              and nick like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            """)
    long countTypedNickVerifiedAscendingAfter(
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and profile.type = CAST(:type AS profile_type)
              and (profile.nick, profile.id) > (purify(:lastSeenNick), :lastSeenId)
              and profile.nick like :pattern
              and profile.id <> :viewerId
            """)
    long countTypedNickUnverifiedAscendingAfter(
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where (nick, id) < (purify(:lastSeenNick), :lastSeenId)
              and nick like :pattern
              and id <> :viewerId
            """)
    long countMasterNickDescendingAfter(
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where (nick, id) < (purify(:lastSeenNick), :lastSeenId)
              and nick like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            """)
    long countMasterNickVerifiedDescendingAfter(
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and (profile.nick, profile.id) < (purify(:lastSeenNick), :lastSeenId)
              and profile.nick like :pattern
              and profile.id <> :viewerId
            """)
    long countMasterNickUnverifiedDescendingAfter(
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where type <> CAST('READER' AS profile_type)
              and (nick, id) < (purify(:lastSeenNick), :lastSeenId)
              and nick like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and not exists (
                select 1 from relationship r
                where r.origin_id = profile.id
                  and r.target_id = :viewerId
                  and r.type = CAST('BLOCKED' AS relationship_type)
              )
              and id <> :viewerId
            """)
    long countListedNickDescendingAfter(
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where type = CAST(:type AS profile_type)
              and (nick, id) < (purify(:lastSeenNick), :lastSeenId)
              and nick like :pattern
              and id <> :viewerId
            """)
    long countTypedNickDescendingAfter(
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from profile
            where type = CAST(:type AS profile_type)
              and (nick, id) < (purify(:lastSeenNick), :lastSeenId)
              and nick like :pattern
              and not exists (
                select 1 from checker c
                where c.profile_id = profile.id
                  and c.type = CAST('VERIFY_EMAIL' AS checker_type)
              )
              and id <> :viewerId
            """)
    long countTypedNickVerifiedDescendingAfter(
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    @Query(nativeQuery = true, value = """
            select count(*) from checker c
            join profile on profile.id = c.profile_id
            where c.type = CAST('VERIFY_EMAIL' AS checker_type)
              and profile.type = CAST(:type AS profile_type)
              and (profile.nick, profile.id) < (purify(:lastSeenNick), :lastSeenId)
              and profile.nick like :pattern
              and profile.id <> :viewerId
            """)
    long countTypedNickUnverifiedDescendingAfter(
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("pattern") String pattern,
            final @Param("type") String type,
            final @Param("viewerId") UUID viewerId);

    default List<ProfileJpaEntity> findAllAscending(final int limit, final UUID viewerId) {
        return findMasterAllAscending(limit, viewerId);
    }

    default List<ProfileJpaEntity> findAllAscendingAfter(
            final int limit,
            final String lastSeenName,
            final UUID lastSeenId,
            final UUID viewerId) {
        return findMasterAllAscendingAfter(limit, lastSeenName, lastSeenId, viewerId);
    }

    default List<ProfileJpaEntity> findAllDescending(final int limit, final UUID viewerId) {
        return findMasterAllDescending(limit, viewerId);
    }

    default List<ProfileJpaEntity> findAllDescendingAfter(
            final int limit,
            final String lastSeenName,
            final UUID lastSeenId,
            final UUID viewerId) {
        return findMasterAllDescendingAfter(limit, lastSeenName, lastSeenId, viewerId);
    }

    default List<ProfileJpaEntity> findByNameContainingIgnoreCaseAscending(
            final int limit,
            final String name,
            final UUID viewerId) {
        return findMasterNameAscending(limit, "%" + purify(name) + "%", viewerId);
    }

    default List<ProfileJpaEntity> findByNameContainingIgnoreCaseAscendingAfter(
            final int limit,
            final String lastSeenName,
            final UUID lastSeenId,
            final String name,
            final UUID viewerId) {
        return findMasterNameAscendingAfter(limit, lastSeenName, lastSeenId, "%" + purify(name) + "%", viewerId);
    }

    default List<ProfileJpaEntity> findByNameContainingIgnoreCaseDescending(
            final int limit,
            final String name,
            final UUID viewerId) {
        return findMasterNameDescending(limit, "%" + purify(name) + "%", viewerId);
    }

    default List<ProfileJpaEntity> findByNameContainingIgnoreCaseDescendingAfter(
            final int limit,
            final String lastSeenName,
            final UUID lastSeenId,
            final String name,
            final UUID viewerId) {
        return findMasterNameDescendingAfter(limit, lastSeenName, lastSeenId, "%" + purify(name) + "%", viewerId);
    }

    default List<ProfileJpaEntity> findAllAscending(
            final int limit,
            final boolean includeUnverified,
            final String verifyEmail,
            final boolean includeReaders,
            final String reader,
            final UUID viewerId,
            final boolean unfilteredType,
            final String type,
            final boolean unfilteredVerified,
            final boolean verified) {
        if (!includeReaders) {
            return findListedAllAscending(limit, viewerId);
        }
        if (!unfilteredType) {
            if (unfilteredVerified) {
                return findTypedAllAscending(limit, type, viewerId);
            }
            return verified
                    ? findTypedAllVerifiedAscending(limit, type, viewerId)
                    : findTypedAllUnverifiedAscending(limit, type, viewerId);
        }
        if (unfilteredVerified) {
            return findMasterAllAscending(limit, viewerId);
        }
        return verified
                ? findMasterAllVerifiedAscending(limit, viewerId)
                : findMasterAllUnverifiedAscending(limit, viewerId);
    }

    default List<ProfileJpaEntity> findByNickContainingAscending(
            final int limit,
            final String nick,
            final boolean includeUnverified,
            final String verifyEmail,
            final boolean includeReaders,
            final String reader,
            final UUID viewerId,
            final boolean unfilteredType,
            final String type,
            final boolean unfilteredVerified,
            final boolean verified) {
        final var pattern = "%" + purify(nick) + "%";
        if (!includeReaders) {
            return findListedNickAscending(limit, pattern, viewerId);
        }
        if (!unfilteredType) {
            if (unfilteredVerified) {
                return findTypedNickAscending(limit, pattern, type, viewerId);
            }
            return verified
                    ? findTypedNickVerifiedAscending(limit, pattern, type, viewerId)
                    : findTypedNickUnverifiedAscending(limit, pattern, type, viewerId);
        }
        if (unfilteredVerified) {
            return findMasterNickAscending(limit, pattern, viewerId);
        }
        return verified
                ? findMasterNickVerifiedAscending(limit, pattern, viewerId)
                : findMasterNickUnverifiedAscending(limit, pattern, viewerId);
    }

    default List<ProfileJpaEntity> findByNickContainingAscendingAfter(
            final int limit,
            final String lastSeenNick,
            final UUID lastSeenId,
            final String nick,
            final boolean includeUnverified,
            final String verifyEmail,
            final boolean includeReaders,
            final String reader,
            final UUID viewerId,
            final boolean unfilteredType,
            final String type,
            final boolean unfilteredVerified,
            final boolean verified) {
        final var pattern = "%" + purify(nick) + "%";
        if (!includeReaders) {
            return findListedNickAscendingAfter(limit, lastSeenNick, lastSeenId, pattern, viewerId);
        }
        if (!unfilteredType) {
            if (unfilteredVerified) {
                return findTypedNickAscendingAfter(limit, lastSeenNick, lastSeenId, pattern, type, viewerId);
            }
            return verified
                    ? findTypedNickVerifiedAscendingAfter(limit, lastSeenNick, lastSeenId, pattern, type, viewerId)
                    : findTypedNickUnverifiedAscendingAfter(limit, lastSeenNick, lastSeenId, pattern, type, viewerId);
        }
        if (unfilteredVerified) {
            return findMasterNickAscendingAfter(limit, lastSeenNick, lastSeenId, pattern, viewerId);
        }
        return verified
                ? findMasterNickVerifiedAscendingAfter(limit, lastSeenNick, lastSeenId, pattern, viewerId)
                : findMasterNickUnverifiedAscendingAfter(limit, lastSeenNick, lastSeenId, pattern, viewerId);
    }

    default List<ProfileJpaEntity> findByNickContainingDescending(
            final int limit,
            final String nick,
            final boolean includeUnverified,
            final String verifyEmail,
            final boolean includeReaders,
            final String reader,
            final UUID viewerId,
            final boolean unfilteredType,
            final String type,
            final boolean unfilteredVerified,
            final boolean verified) {
        final var pattern = "%" + purify(nick) + "%";
        if (!includeReaders) {
            return findListedNickDescending(limit, pattern, viewerId);
        }
        if (!unfilteredType) {
            if (unfilteredVerified) {
                return findTypedNickDescending(limit, pattern, type, viewerId);
            }
            return verified
                    ? findTypedNickVerifiedDescending(limit, pattern, type, viewerId)
                    : findTypedNickUnverifiedDescending(limit, pattern, type, viewerId);
        }
        if (unfilteredVerified) {
            return findMasterNickDescending(limit, pattern, viewerId);
        }
        return verified
                ? findMasterNickVerifiedDescending(limit, pattern, viewerId)
                : findMasterNickUnverifiedDescending(limit, pattern, viewerId);
    }

    default List<ProfileJpaEntity> findByNickContainingDescendingAfter(
            final int limit,
            final String lastSeenNick,
            final UUID lastSeenId,
            final String nick,
            final boolean includeUnverified,
            final String verifyEmail,
            final boolean includeReaders,
            final String reader,
            final UUID viewerId,
            final boolean unfilteredType,
            final String type,
            final boolean unfilteredVerified,
            final boolean verified) {
        final var pattern = "%" + purify(nick) + "%";
        if (!includeReaders) {
            return findListedNickDescendingAfter(limit, lastSeenNick, lastSeenId, pattern, viewerId);
        }
        if (!unfilteredType) {
            if (unfilteredVerified) {
                return findTypedNickDescendingAfter(limit, lastSeenNick, lastSeenId, pattern, type, viewerId);
            }
            return verified
                    ? findTypedNickVerifiedDescendingAfter(limit, lastSeenNick, lastSeenId, pattern, type, viewerId)
                    : findTypedNickUnverifiedDescendingAfter(limit, lastSeenNick, lastSeenId, pattern, type, viewerId);
        }
        if (unfilteredVerified) {
            return findMasterNickDescendingAfter(limit, lastSeenNick, lastSeenId, pattern, viewerId);
        }
        return verified
                ? findMasterNickVerifiedDescendingAfter(limit, lastSeenNick, lastSeenId, pattern, viewerId)
                : findMasterNickUnverifiedDescendingAfter(limit, lastSeenNick, lastSeenId, pattern, viewerId);
    }

    default long countForFindAllAscendingAfter(
            final String lastSeenName,
            final UUID lastSeenId,
            final UUID viewerId) {
        return countMasterAllAscendingAfter(lastSeenName, lastSeenId, viewerId);
    }

    default long countForFindAllDescendingAfter(
            final String lastSeenName,
            final UUID lastSeenId,
            final UUID viewerId) {
        return countMasterAllDescendingAfter(lastSeenName, lastSeenId, viewerId);
    }

    default long countForFindAllAscendingAfter(
            final String lastSeenName,
            final UUID lastSeenId,
            final boolean includeUnverified,
            final String verifyEmail,
            final boolean includeReaders,
            final String reader,
            final UUID viewerId,
            final boolean unfilteredType,
            final String type,
            final boolean unfilteredVerified,
            final boolean verified) {
        if (!includeReaders) {
            return countListedAllAscendingAfter(lastSeenName, lastSeenId, viewerId);
        }
        if (!unfilteredType) {
            if (unfilteredVerified) {
                return countTypedAllAscendingAfter(lastSeenName, lastSeenId, type, viewerId);
            }
            return verified
                    ? countTypedAllVerifiedAscendingAfter(lastSeenName, lastSeenId, type, viewerId)
                    : countTypedAllUnverifiedAscendingAfter(lastSeenName, lastSeenId, type, viewerId);
        }
        if (unfilteredVerified) {
            return countMasterAllAscendingAfter(lastSeenName, lastSeenId, viewerId);
        }
        return verified
                ? countMasterAllVerifiedAscendingAfter(lastSeenName, lastSeenId, viewerId)
                : countMasterAllUnverifiedAscendingAfter(lastSeenName, lastSeenId, viewerId);
    }

    default long countForFindByNameContainingIgnoreCaseAscendingAfter(
            final String lastSeenName,
            final UUID lastSeenId,
            final String name,
            final UUID viewerId) {
        return countMasterNameAscendingAfter(lastSeenName, lastSeenId, "%" + purify(name) + "%", viewerId);
    }

    default long countForFindByNameContainingIgnoreCaseDescendingAfter(
            final String lastSeenName,
            final UUID lastSeenId,
            final String name,
            final UUID viewerId) {
        return countMasterNameDescendingAfter(lastSeenName, lastSeenId, "%" + purify(name) + "%", viewerId);
    }

    default long countForFindByNickContainingAscendingAfter(
            final String lastSeenNick,
            final UUID lastSeenId,
            final String nick,
            final boolean includeUnverified,
            final String verifyEmail,
            final boolean includeReaders,
            final String reader,
            final UUID viewerId,
            final boolean unfilteredType,
            final String type,
            final boolean unfilteredVerified,
            final boolean verified) {
        final var pattern = "%" + purify(nick) + "%";
        if (!includeReaders) {
            return countListedNickAscendingAfter(lastSeenNick, lastSeenId, pattern, viewerId);
        }
        if (!unfilteredType) {
            if (unfilteredVerified) {
                return countTypedNickAscendingAfter(lastSeenNick, lastSeenId, pattern, type, viewerId);
            }
            return verified
                    ? countTypedNickVerifiedAscendingAfter(lastSeenNick, lastSeenId, pattern, type, viewerId)
                    : countTypedNickUnverifiedAscendingAfter(lastSeenNick, lastSeenId, pattern, type, viewerId);
        }
        if (unfilteredVerified) {
            return countMasterNickAscendingAfter(lastSeenNick, lastSeenId, pattern, viewerId);
        }
        return verified
                ? countMasterNickVerifiedAscendingAfter(lastSeenNick, lastSeenId, pattern, viewerId)
                : countMasterNickUnverifiedAscendingAfter(lastSeenNick, lastSeenId, pattern, viewerId);
    }

    default long countForFindByNickContainingDescendingAfter(
            final String lastSeenNick,
            final UUID lastSeenId,
            final String nick,
            final boolean includeUnverified,
            final String verifyEmail,
            final boolean includeReaders,
            final String reader,
            final UUID viewerId,
            final boolean unfilteredType,
            final String type,
            final boolean unfilteredVerified,
            final boolean verified) {
        final var pattern = "%" + purify(nick) + "%";
        if (!includeReaders) {
            return countListedNickDescendingAfter(lastSeenNick, lastSeenId, pattern, viewerId);
        }
        if (!unfilteredType) {
            if (unfilteredVerified) {
                return countTypedNickDescendingAfter(lastSeenNick, lastSeenId, pattern, type, viewerId);
            }
            return verified
                    ? countTypedNickVerifiedDescendingAfter(lastSeenNick, lastSeenId, pattern, type, viewerId)
                    : countTypedNickUnverifiedDescendingAfter(lastSeenNick, lastSeenId, pattern, type, viewerId);
        }
        if (unfilteredVerified) {
            return countMasterNickDescendingAfter(lastSeenNick, lastSeenId, pattern, viewerId);
        }
        return verified
                ? countMasterNickVerifiedDescendingAfter(lastSeenNick, lastSeenId, pattern, viewerId)
                : countMasterNickUnverifiedDescendingAfter(lastSeenNick, lastSeenId, pattern, viewerId);
    }

    String RELATED_ENDS = """
            from relationship
            join profile on (
                (:contextAsOrigin and profile.id = relationship.target_id)
                or (:contextAsTarget and profile.id = relationship.origin_id)
            )
            where (
                (:contextAsOrigin and relationship.origin_id = :contextId)
                or (:contextAsTarget and relationship.target_id = :contextId)
            )
            """;

    String RELATED_SEARCH_VISIBLE = """
            and (
              :viewerIsMaster
              or (
                not relationship.hide
                and not exists (
                  select 1 from checker end_verify
                  where end_verify.type = cast('VERIFY_EMAIL' as checker_type)
                    and (
                      end_verify.profile_id = relationship.origin_id
                      or end_verify.profile_id = relationship.target_id
                    )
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
            """;

    String RELATED_COUNT_VISIBLE = """
            and (
              :viewerIsMaster
              or (
                not relationship.hide
                and not exists (
                  select 1 from checker end_verify
                  where end_verify.profile_id = relationship.origin_id
                    and end_verify.type = cast('VERIFY_EMAIL' as checker_type)
                )
                and not exists (
                  select 1 from checker end_verify
                  where end_verify.profile_id = relationship.target_id
                    and end_verify.type = cast('VERIFY_EMAIL' as checker_type)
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
            """;

    String RELATED_PROFILE = """
            and (
              :includeUnverified
              or not exists (
                select 1 from checker related_verify
                where related_verify.profile_id = profile.id
                  and related_verify.type = cast('VERIFY_EMAIL' as checker_type)
              )
            )
            and (
              :includeReaders
              or profile.type <> cast('READER' as profile_type)
              or profile.id = :viewerId
            )
            and (
              :includeReaders
              or not exists (
                select 1 from relationship blocked_origin
                where blocked_origin.origin_id = profile.id
                  and blocked_origin.target_id = :viewerId
                  and blocked_origin.type = cast('BLOCKED' as relationship_type)
              )
            )
            and (:unfilteredProfileType or profile.type = cast(:profileType as profile_type))
            and (:unfilteredRelationshipType or relationship.type = cast(:relationshipType as relationship_type))
            and (:skipName or profile.name_purified like :namePattern)
            and (:skipNick or profile.nick like :nickPattern)
            and (:skipExact or profile.nick = purify(:exactNick))
            and (
              :skipNameCursor
              or (:ascending and (profile.name_purified, profile.id) > (purify(:lastSeenName), :lastSeenId))
              or (:descending and (profile.name_purified, profile.id) < (purify(:lastSeenName), :lastSeenId))
            )
            and (
              :skipNickCursor
              or (:ascending and (profile.nick, profile.id) > (purify(:lastSeenNick), :lastSeenId))
              or (:descending and (profile.nick, profile.id) < (purify(:lastSeenNick), :lastSeenId))
            )
            """;

    String RELATED_ORDER = """
            order by
              case when :nickOrder and :ascending then profile.nick end asc,
              case when :nickOrder and :ascending then profile.id end asc,
              case when :nickOrder and :descending then profile.nick end desc,
              case when :nickOrder and :descending then profile.id end desc,
              case when :nameOrder and :ascending then profile.name_purified end asc,
              case when :nameOrder and :ascending then profile.id end asc,
              case when :nameOrder and :descending then profile.name_purified end desc,
              case when :nameOrder and :descending then profile.id end desc
            limit :limit
            """;

    @Query(nativeQuery = true, value = "select profile.* " + RELATED_ENDS + RELATED_SEARCH_VISIBLE + RELATED_PROFILE
            + RELATED_ORDER)
    List<ProfileJpaEntity> findRelated(
            final @Param("contextId") UUID contextId,
            final @Param("contextAsOrigin") boolean contextAsOrigin,
            final @Param("contextAsTarget") boolean contextAsTarget,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("includeUnverified") boolean includeUnverified,
            final @Param("includeReaders") boolean includeReaders,
            final @Param("unfilteredProfileType") boolean unfilteredProfileType,
            final @Param("profileType") String profileType,
            final @Param("unfilteredRelationshipType") boolean unfilteredRelationshipType,
            final @Param("relationshipType") String relationshipType,
            final @Param("skipName") boolean skipName,
            final @Param("namePattern") String namePattern,
            final @Param("skipNick") boolean skipNick,
            final @Param("nickPattern") String nickPattern,
            final @Param("skipExact") boolean skipExact,
            final @Param("exactNick") String exactNick,
            final @Param("skipNameCursor") boolean skipNameCursor,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("skipNickCursor") boolean skipNickCursor,
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("ascending") boolean ascending,
            final @Param("descending") boolean descending,
            final @Param("nickOrder") boolean nickOrder,
            final @Param("nameOrder") boolean nameOrder,
            final @Param("limit") int limit);

    @Query(nativeQuery = true, value = "select count(*) " + RELATED_ENDS + RELATED_COUNT_VISIBLE + RELATED_PROFILE)
    long countRelated(
            final @Param("contextId") UUID contextId,
            final @Param("contextAsOrigin") boolean contextAsOrigin,
            final @Param("contextAsTarget") boolean contextAsTarget,
            final @Param("viewerId") UUID viewerId,
            final @Param("viewerIsMaster") boolean viewerIsMaster,
            final @Param("includeUnverified") boolean includeUnverified,
            final @Param("includeReaders") boolean includeReaders,
            final @Param("unfilteredProfileType") boolean unfilteredProfileType,
            final @Param("profileType") String profileType,
            final @Param("unfilteredRelationshipType") boolean unfilteredRelationshipType,
            final @Param("relationshipType") String relationshipType,
            final @Param("skipName") boolean skipName,
            final @Param("namePattern") String namePattern,
            final @Param("skipNick") boolean skipNick,
            final @Param("nickPattern") String nickPattern,
            final @Param("skipExact") boolean skipExact,
            final @Param("exactNick") String exactNick,
            final @Param("skipNameCursor") boolean skipNameCursor,
            final @Param("lastSeenName") String lastSeenName,
            final @Param("skipNickCursor") boolean skipNickCursor,
            final @Param("lastSeenNick") String lastSeenNick,
            final @Param("lastSeenId") UUID lastSeenId,
            final @Param("ascending") boolean ascending,
            final @Param("descending") boolean descending);

}
