package com.sajitar.backend.adapter.out.persistence.profile;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

import com.sajitar.backend.domain.model.checker.Checker;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.model.relationship.Relationship;
import com.sajitar.backend.domain.port.profile.ProfilePageCriteria;
import com.sajitar.backend.domain.port.profile.ProfileRepository;
import com.sajitar.backend.domain.port.profile.RelatedProfilePageCriteria;

import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
class ProfilePersistenceAdapter implements ProfileRepository {

    private final ProfileJpaRepository jpa;

    @Override
    public Profile save(final Profile profile) {
        return ProfilePersistenceMapper.toDomain(jpa.save(ProfilePersistenceMapper.toEntity(profile)));
    }

    @Override
    public Optional<Profile> findById(final UUID id) {
        return jpa.findById(id).map(ProfilePersistenceMapper::toDomain);
    }

    @Override
    public Optional<Profile> findByEmail(final String email) {
        return jpa.findByEmail(email).map(ProfilePersistenceMapper::toDomain);
    }

    @Override
    public Optional<Profile> findByNick(final String nick) {
        return jpa.findByNick(nick).map(ProfilePersistenceMapper::toDomain);
    }

    @Override
    public List<UUID> findUnverifiedCreatedBefore(final Instant cutoff) {
        return jpa.findUnverifiedCreatedBefore(
                Checker.Type.VERIFY_EMAIL.name(),
                uuidV7At(cutoff));
    }

    @Override
    public void deleteById(final UUID id) {
        jpa.deleteById(id);
    }

    @Override
    public List<Profile> findPage(final ProfilePageCriteria criteria) {
        return findEntities(criteria).stream().map(ProfilePersistenceMapper::toDomain).toList();
    }

    @Override
    public long countAfterCursor(final ProfilePageCriteria criteria) {
        if (criteria.hasNickFilter()) {
            return countNick(criteria, likePattern(criteria.nickContains()));
        }
        if (criteria.hasNameFilter()) {
            return countName(criteria, likePattern(criteria.nameContains()));
        }
        return countPlain(criteria);
    }

    private String likePattern(final String text) {
        return "%" + jpa.purify(text) + "%";
    }

    private long countPlain(final ProfilePageCriteria criteria) {
        final var name = criteria.lastSeenName();
        final var id = criteria.lastSeenId();
        final var viewerId = criteria.viewerProfileId();
        if (!criteria.includeReaders()) {
            return criteria.reverse()
                    ? jpa.countListedAllDescendingAfter(name, id, viewerId)
                    : jpa.countListedAllAscendingAfter(name, id, viewerId);
        }
        if (criteria.type() != null) {
            return countPlainTyped(criteria, name, id, viewerId, criteria.type().name());
        }
        return countPlainMaster(criteria, name, id, viewerId);
    }

    private long countPlainMaster(
            final ProfilePageCriteria criteria,
            final String name,
            final UUID id,
            final UUID viewerId) {
        final var verified = criteria.verified();
        if (criteria.reverse()) {
            if (verified == null) {
                return jpa.countMasterAllDescendingAfter(name, id, viewerId);
            }
            return verified
                    ? jpa.countMasterAllVerifiedDescendingAfter(name, id, viewerId)
                    : jpa.countMasterAllUnverifiedDescendingAfter(name, id, viewerId);
        }
        if (verified == null) {
            return jpa.countMasterAllAscendingAfter(name, id, viewerId);
        }
        return verified
                ? jpa.countMasterAllVerifiedAscendingAfter(name, id, viewerId)
                : jpa.countMasterAllUnverifiedAscendingAfter(name, id, viewerId);
    }

    private long countPlainTyped(
            final ProfilePageCriteria criteria,
            final String name,
            final UUID id,
            final UUID viewerId,
            final String type) {
        final var verified = criteria.verified();
        if (criteria.reverse()) {
            if (verified == null) {
                return jpa.countTypedAllDescendingAfter(name, id, type, viewerId);
            }
            return verified
                    ? jpa.countTypedAllVerifiedDescendingAfter(name, id, type, viewerId)
                    : jpa.countTypedAllUnverifiedDescendingAfter(name, id, type, viewerId);
        }
        if (verified == null) {
            return jpa.countTypedAllAscendingAfter(name, id, type, viewerId);
        }
        return verified
                ? jpa.countTypedAllVerifiedAscendingAfter(name, id, type, viewerId)
                : jpa.countTypedAllUnverifiedAscendingAfter(name, id, type, viewerId);
    }

    private long countName(final ProfilePageCriteria criteria, final String pattern) {
        final var name = criteria.lastSeenName();
        final var id = criteria.lastSeenId();
        final var viewerId = criteria.viewerProfileId();
        if (!criteria.includeReaders()) {
            return criteria.reverse()
                    ? jpa.countListedNameDescendingAfter(name, id, pattern, viewerId)
                    : jpa.countListedNameAscendingAfter(name, id, pattern, viewerId);
        }
        if (criteria.type() != null) {
            return countNameTyped(criteria, name, id, pattern, viewerId, criteria.type().name());
        }
        return countNameMaster(criteria, name, id, pattern, viewerId);
    }

    private long countNameMaster(
            final ProfilePageCriteria criteria,
            final String name,
            final UUID id,
            final String pattern,
            final UUID viewerId) {
        final var verified = criteria.verified();
        if (criteria.reverse()) {
            if (verified == null) {
                return jpa.countMasterNameDescendingAfter(name, id, pattern, viewerId);
            }
            return verified
                    ? jpa.countMasterNameVerifiedDescendingAfter(name, id, pattern, viewerId)
                    : jpa.countMasterNameUnverifiedDescendingAfter(name, id, pattern, viewerId);
        }
        if (verified == null) {
            return jpa.countMasterNameAscendingAfter(name, id, pattern, viewerId);
        }
        return verified
                ? jpa.countMasterNameVerifiedAscendingAfter(name, id, pattern, viewerId)
                : jpa.countMasterNameUnverifiedAscendingAfter(name, id, pattern, viewerId);
    }

    private long countNameTyped(
            final ProfilePageCriteria criteria,
            final String name,
            final UUID id,
            final String pattern,
            final UUID viewerId,
            final String type) {
        final var verified = criteria.verified();
        if (criteria.reverse()) {
            if (verified == null) {
                return jpa.countTypedNameDescendingAfter(name, id, pattern, type, viewerId);
            }
            return verified
                    ? jpa.countTypedNameVerifiedDescendingAfter(name, id, pattern, type, viewerId)
                    : jpa.countTypedNameUnverifiedDescendingAfter(name, id, pattern, type, viewerId);
        }
        if (verified == null) {
            return jpa.countTypedNameAscendingAfter(name, id, pattern, type, viewerId);
        }
        return verified
                ? jpa.countTypedNameVerifiedAscendingAfter(name, id, pattern, type, viewerId)
                : jpa.countTypedNameUnverifiedAscendingAfter(name, id, pattern, type, viewerId);
    }

    private long countNick(final ProfilePageCriteria criteria, final String pattern) {
        final var nick = criteria.lastSeenNick();
        final var id = criteria.lastSeenId();
        final var viewerId = criteria.viewerProfileId();
        if (!criteria.includeReaders()) {
            return criteria.reverse()
                    ? jpa.countListedNickDescendingAfter(nick, id, pattern, viewerId)
                    : jpa.countListedNickAscendingAfter(nick, id, pattern, viewerId);
        }
        if (criteria.type() != null) {
            return countNickTyped(criteria, nick, id, pattern, viewerId, criteria.type().name());
        }
        return countNickMaster(criteria, nick, id, pattern, viewerId);
    }

    private long countNickMaster(
            final ProfilePageCriteria criteria,
            final String nick,
            final UUID id,
            final String pattern,
            final UUID viewerId) {
        final var verified = criteria.verified();
        if (criteria.reverse()) {
            if (verified == null) {
                return jpa.countMasterNickDescendingAfter(nick, id, pattern, viewerId);
            }
            return verified
                    ? jpa.countMasterNickVerifiedDescendingAfter(nick, id, pattern, viewerId)
                    : jpa.countMasterNickUnverifiedDescendingAfter(nick, id, pattern, viewerId);
        }
        if (verified == null) {
            return jpa.countMasterNickAscendingAfter(nick, id, pattern, viewerId);
        }
        return verified
                ? jpa.countMasterNickVerifiedAscendingAfter(nick, id, pattern, viewerId)
                : jpa.countMasterNickUnverifiedAscendingAfter(nick, id, pattern, viewerId);
    }

    private long countNickTyped(
            final ProfilePageCriteria criteria,
            final String nick,
            final UUID id,
            final String pattern,
            final UUID viewerId,
            final String type) {
        final var verified = criteria.verified();
        if (criteria.reverse()) {
            if (verified == null) {
                return jpa.countTypedNickDescendingAfter(nick, id, pattern, type, viewerId);
            }
            return verified
                    ? jpa.countTypedNickVerifiedDescendingAfter(nick, id, pattern, type, viewerId)
                    : jpa.countTypedNickUnverifiedDescendingAfter(nick, id, pattern, type, viewerId);
        }
        if (verified == null) {
            return jpa.countTypedNickAscendingAfter(nick, id, pattern, type, viewerId);
        }
        return verified
                ? jpa.countTypedNickVerifiedAscendingAfter(nick, id, pattern, type, viewerId)
                : jpa.countTypedNickUnverifiedAscendingAfter(nick, id, pattern, type, viewerId);
    }

    private List<ProfileJpaEntity> findEntities(final ProfilePageCriteria criteria) {
        if (criteria.exact()) {
            return findExact(criteria);
        }
        if (criteria.hasNickFilter()) {
            return findNick(criteria, likePattern(criteria.nickContains()));
        }
        if (criteria.hasNameFilter()) {
            return findName(criteria, likePattern(criteria.nameContains()));
        }
        return findPlain(criteria);
    }

    private List<ProfileJpaEntity> findExact(final ProfilePageCriteria criteria) {
        final var unfilteredType = criteria.type() == null;
        final var filteredType = unfilteredType ? unfilteredType() : criteria.type().name();
        final var unfilteredVerified = criteria.verified() == null;
        final var verifiedFilter = Boolean.TRUE.equals(criteria.verified());
        return jpa.findByNickEqual(
                criteria.nickContains(),
                criteria.includeUnverified(),
                verifyEmailType(),
                criteria.includeReaders(),
                readerType(),
                criteria.viewerProfileId(),
                unfilteredType,
                filteredType,
                unfilteredVerified,
                verifiedFilter);
    }

    private List<ProfileJpaEntity> findPlain(final ProfilePageCriteria criteria) {
        final var limit = criteria.limit();
        final var viewerId = criteria.viewerProfileId();
        if (!criteria.includeReaders()) {
            return findPlainListed(criteria, limit, viewerId);
        }
        if (criteria.type() != null) {
            return findPlainTyped(criteria, limit, viewerId, criteria.type().name());
        }
        return findPlainMaster(criteria, limit, viewerId);
    }

    private List<ProfileJpaEntity> findPlainListed(
            final ProfilePageCriteria criteria,
            final int limit,
            final UUID viewerId) {
        if (criteria.hasCursor()) {
            final var name = criteria.lastSeenName();
            final var id = criteria.lastSeenId();
            return criteria.reverse()
                    ? jpa.findListedAllDescendingAfter(limit, name, id, viewerId)
                    : jpa.findListedAllAscendingAfter(limit, name, id, viewerId);
        }
        return criteria.reverse()
                ? jpa.findListedAllDescending(limit, viewerId)
                : jpa.findListedAllAscending(limit, viewerId);
    }

    private List<ProfileJpaEntity> findPlainMaster(
            final ProfilePageCriteria criteria,
            final int limit,
            final UUID viewerId) {
        final var verified = criteria.verified();
        if (criteria.hasCursor()) {
            if (criteria.reverse()) {
                final var name = criteria.lastSeenName();
                final var id = criteria.lastSeenId();
                if (verified == null) {
                    return jpa.findMasterAllDescendingAfter(limit, name, id, viewerId);
                }
                return verified
                        ? jpa.findMasterAllVerifiedDescendingAfter(limit, name, id, viewerId)
                        : jpa.findMasterAllUnverifiedDescendingAfter(limit, name, id, viewerId);
            }
            final var name = criteria.lastSeenName();
            final var id = criteria.lastSeenId();
            if (verified == null) {
                return jpa.findMasterAllAscendingAfter(limit, name, id, viewerId);
            }
            return verified
                    ? jpa.findMasterAllVerifiedAscendingAfter(limit, name, id, viewerId)
                    : jpa.findMasterAllUnverifiedAscendingAfter(limit, name, id, viewerId);
        }
        if (criteria.reverse()) {
            if (verified == null) {
                return jpa.findMasterAllDescending(limit, viewerId);
            }
            return verified
                    ? jpa.findMasterAllVerifiedDescending(limit, viewerId)
                    : jpa.findMasterAllUnverifiedDescending(limit, viewerId);
        }
        if (verified == null) {
            return jpa.findMasterAllAscending(limit, viewerId);
        }
        return verified
                ? jpa.findMasterAllVerifiedAscending(limit, viewerId)
                : jpa.findMasterAllUnverifiedAscending(limit, viewerId);
    }

    private List<ProfileJpaEntity> findPlainTyped(
            final ProfilePageCriteria criteria,
            final int limit,
            final UUID viewerId,
            final String type) {
        final var verified = criteria.verified();
        if (criteria.hasCursor()) {
            if (criteria.reverse()) {
                final var name = criteria.lastSeenName();
                final var id = criteria.lastSeenId();
                if (verified == null) {
                    return jpa.findTypedAllDescendingAfter(limit, name, id, type, viewerId);
                }
                return verified
                        ? jpa.findTypedAllVerifiedDescendingAfter(limit, name, id, type, viewerId)
                        : jpa.findTypedAllUnverifiedDescendingAfter(limit, name, id, type, viewerId);
            }
            final var name = criteria.lastSeenName();
            final var id = criteria.lastSeenId();
            if (verified == null) {
                return jpa.findTypedAllAscendingAfter(limit, name, id, type, viewerId);
            }
            return verified
                    ? jpa.findTypedAllVerifiedAscendingAfter(limit, name, id, type, viewerId)
                    : jpa.findTypedAllUnverifiedAscendingAfter(limit, name, id, type, viewerId);
        }
        if (criteria.reverse()) {
            if (verified == null) {
                return jpa.findTypedAllDescending(limit, type, viewerId);
            }
            return verified
                    ? jpa.findTypedAllVerifiedDescending(limit, type, viewerId)
                    : jpa.findTypedAllUnverifiedDescending(limit, type, viewerId);
        }
        if (verified == null) {
            return jpa.findTypedAllAscending(limit, type, viewerId);
        }
        return verified
                ? jpa.findTypedAllVerifiedAscending(limit, type, viewerId)
                : jpa.findTypedAllUnverifiedAscending(limit, type, viewerId);
    }

    private List<ProfileJpaEntity> findName(final ProfilePageCriteria criteria, final String pattern) {
        final var limit = criteria.limit();
        final var viewerId = criteria.viewerProfileId();
        if (!criteria.includeReaders()) {
            return findNameListed(criteria, limit, pattern, viewerId);
        }
        if (criteria.type() != null) {
            return findNameTyped(criteria, limit, pattern, viewerId, criteria.type().name());
        }
        return findNameMaster(criteria, limit, pattern, viewerId);
    }

    private List<ProfileJpaEntity> findNameListed(
            final ProfilePageCriteria criteria,
            final int limit,
            final String pattern,
            final UUID viewerId) {
        if (criteria.hasCursor()) {
            final var name = criteria.lastSeenName();
            final var id = criteria.lastSeenId();
            return criteria.reverse()
                    ? jpa.findListedNameDescendingAfter(limit, name, id, pattern, viewerId)
                    : jpa.findListedNameAscendingAfter(limit, name, id, pattern, viewerId);
        }
        return criteria.reverse()
                ? jpa.findListedNameDescending(limit, pattern, viewerId)
                : jpa.findListedNameAscending(limit, pattern, viewerId);
    }

    private List<ProfileJpaEntity> findNameMaster(
            final ProfilePageCriteria criteria,
            final int limit,
            final String pattern,
            final UUID viewerId) {
        final var verified = criteria.verified();
        if (criteria.hasCursor()) {
            if (criteria.reverse()) {
                final var name = criteria.lastSeenName();
                final var id = criteria.lastSeenId();
                if (verified == null) {
                    return jpa.findMasterNameDescendingAfter(limit, name, id, pattern, viewerId);
                }
                return verified
                        ? jpa.findMasterNameVerifiedDescendingAfter(limit, name, id, pattern, viewerId)
                        : jpa.findMasterNameUnverifiedDescendingAfter(limit, name, id, pattern, viewerId);
            }
            final var name = criteria.lastSeenName();
            final var id = criteria.lastSeenId();
            if (verified == null) {
                return jpa.findMasterNameAscendingAfter(limit, name, id, pattern, viewerId);
            }
            return verified
                    ? jpa.findMasterNameVerifiedAscendingAfter(limit, name, id, pattern, viewerId)
                    : jpa.findMasterNameUnverifiedAscendingAfter(limit, name, id, pattern, viewerId);
        }
        if (criteria.reverse()) {
            if (verified == null) {
                return jpa.findMasterNameDescending(limit, pattern, viewerId);
            }
            return verified
                    ? jpa.findMasterNameVerifiedDescending(limit, pattern, viewerId)
                    : jpa.findMasterNameUnverifiedDescending(limit, pattern, viewerId);
        }
        if (verified == null) {
            return jpa.findMasterNameAscending(limit, pattern, viewerId);
        }
        return verified
                ? jpa.findMasterNameVerifiedAscending(limit, pattern, viewerId)
                : jpa.findMasterNameUnverifiedAscending(limit, pattern, viewerId);
    }

    private List<ProfileJpaEntity> findNameTyped(
            final ProfilePageCriteria criteria,
            final int limit,
            final String pattern,
            final UUID viewerId,
            final String type) {
        final var verified = criteria.verified();
        if (criteria.hasCursor()) {
            if (criteria.reverse()) {
                final var name = criteria.lastSeenName();
                final var id = criteria.lastSeenId();
                if (verified == null) {
                    return jpa.findTypedNameDescendingAfter(limit, name, id, pattern, type, viewerId);
                }
                return verified
                        ? jpa.findTypedNameVerifiedDescendingAfter(limit, name, id, pattern, type, viewerId)
                        : jpa.findTypedNameUnverifiedDescendingAfter(limit, name, id, pattern, type, viewerId);
            }
            final var name = criteria.lastSeenName();
            final var id = criteria.lastSeenId();
            if (verified == null) {
                return jpa.findTypedNameAscendingAfter(limit, name, id, pattern, type, viewerId);
            }
            return verified
                    ? jpa.findTypedNameVerifiedAscendingAfter(limit, name, id, pattern, type, viewerId)
                    : jpa.findTypedNameUnverifiedAscendingAfter(limit, name, id, pattern, type, viewerId);
        }
        if (criteria.reverse()) {
            if (verified == null) {
                return jpa.findTypedNameDescending(limit, pattern, type, viewerId);
            }
            return verified
                    ? jpa.findTypedNameVerifiedDescending(limit, pattern, type, viewerId)
                    : jpa.findTypedNameUnverifiedDescending(limit, pattern, type, viewerId);
        }
        if (verified == null) {
            return jpa.findTypedNameAscending(limit, pattern, type, viewerId);
        }
        return verified
                ? jpa.findTypedNameVerifiedAscending(limit, pattern, type, viewerId)
                : jpa.findTypedNameUnverifiedAscending(limit, pattern, type, viewerId);
    }

    private List<ProfileJpaEntity> findNick(final ProfilePageCriteria criteria, final String pattern) {
        final var limit = criteria.limit();
        final var viewerId = criteria.viewerProfileId();
        if (!criteria.includeReaders()) {
            return findNickListed(criteria, limit, pattern, viewerId);
        }
        if (criteria.type() != null) {
            return findNickTyped(criteria, limit, pattern, viewerId, criteria.type().name());
        }
        return findNickMaster(criteria, limit, pattern, viewerId);
    }

    private List<ProfileJpaEntity> findNickListed(
            final ProfilePageCriteria criteria,
            final int limit,
            final String pattern,
            final UUID viewerId) {
        if (criteria.hasNickCursor()) {
            final var nick = criteria.lastSeenNick();
            final var id = criteria.lastSeenId();
            return criteria.reverse()
                    ? jpa.findListedNickDescendingAfter(limit, nick, id, pattern, viewerId)
                    : jpa.findListedNickAscendingAfter(limit, nick, id, pattern, viewerId);
        }
        return criteria.reverse()
                ? jpa.findListedNickDescending(limit, pattern, viewerId)
                : jpa.findListedNickAscending(limit, pattern, viewerId);
    }

    private List<ProfileJpaEntity> findNickMaster(
            final ProfilePageCriteria criteria,
            final int limit,
            final String pattern,
            final UUID viewerId) {
        final var verified = criteria.verified();
        if (criteria.hasNickCursor()) {
            if (criteria.reverse()) {
                final var nick = criteria.lastSeenNick();
                final var id = criteria.lastSeenId();
                if (verified == null) {
                    return jpa.findMasterNickDescendingAfter(limit, nick, id, pattern, viewerId);
                }
                return verified
                        ? jpa.findMasterNickVerifiedDescendingAfter(limit, nick, id, pattern, viewerId)
                        : jpa.findMasterNickUnverifiedDescendingAfter(limit, nick, id, pattern, viewerId);
            }
            final var nick = criteria.lastSeenNick();
            final var id = criteria.lastSeenId();
            if (verified == null) {
                return jpa.findMasterNickAscendingAfter(limit, nick, id, pattern, viewerId);
            }
            return verified
                    ? jpa.findMasterNickVerifiedAscendingAfter(limit, nick, id, pattern, viewerId)
                    : jpa.findMasterNickUnverifiedAscendingAfter(limit, nick, id, pattern, viewerId);
        }
        if (criteria.reverse()) {
            if (verified == null) {
                return jpa.findMasterNickDescending(limit, pattern, viewerId);
            }
            return verified
                    ? jpa.findMasterNickVerifiedDescending(limit, pattern, viewerId)
                    : jpa.findMasterNickUnverifiedDescending(limit, pattern, viewerId);
        }
        if (verified == null) {
            return jpa.findMasterNickAscending(limit, pattern, viewerId);
        }
        return verified
                ? jpa.findMasterNickVerifiedAscending(limit, pattern, viewerId)
                : jpa.findMasterNickUnverifiedAscending(limit, pattern, viewerId);
    }

    private List<ProfileJpaEntity> findNickTyped(
            final ProfilePageCriteria criteria,
            final int limit,
            final String pattern,
            final UUID viewerId,
            final String type) {
        final var verified = criteria.verified();
        if (criteria.hasNickCursor()) {
            if (criteria.reverse()) {
                final var nick = criteria.lastSeenNick();
                final var id = criteria.lastSeenId();
                if (verified == null) {
                    return jpa.findTypedNickDescendingAfter(limit, nick, id, pattern, type, viewerId);
                }
                return verified
                        ? jpa.findTypedNickVerifiedDescendingAfter(limit, nick, id, pattern, type, viewerId)
                        : jpa.findTypedNickUnverifiedDescendingAfter(limit, nick, id, pattern, type, viewerId);
            }
            final var nick = criteria.lastSeenNick();
            final var id = criteria.lastSeenId();
            if (verified == null) {
                return jpa.findTypedNickAscendingAfter(limit, nick, id, pattern, type, viewerId);
            }
            return verified
                    ? jpa.findTypedNickVerifiedAscendingAfter(limit, nick, id, pattern, type, viewerId)
                    : jpa.findTypedNickUnverifiedAscendingAfter(limit, nick, id, pattern, type, viewerId);
        }
        if (criteria.reverse()) {
            if (verified == null) {
                return jpa.findTypedNickDescending(limit, pattern, type, viewerId);
            }
            return verified
                    ? jpa.findTypedNickVerifiedDescending(limit, pattern, type, viewerId)
                    : jpa.findTypedNickUnverifiedDescending(limit, pattern, type, viewerId);
        }
        if (verified == null) {
            return jpa.findTypedNickAscending(limit, pattern, type, viewerId);
        }
        return verified
                ? jpa.findTypedNickVerifiedAscending(limit, pattern, type, viewerId)
                : jpa.findTypedNickUnverifiedAscending(limit, pattern, type, viewerId);
    }

    private static String verifyEmailType() {
        return Checker.Type.VERIFY_EMAIL.name();
    }

    private static String readerType() {
        return Profile.Type.READER.name();
    }

    private static String unfilteredType() {
        return Profile.Type.MASTER.name();
    }

    static UUID uuidV7At(final Instant instant) {
        return Checker.uuidV7At(instant);
    }

    private static final UUID ABSENT_CURSOR_ID = new UUID(0L, 0L);

    @Override
    public List<Profile> findRelatedPage(final RelatedProfilePageCriteria criteria) {
        final var bound = bind(criteria);
        return jpa.findRelated(
                bound.contextId(),
                bound.contextAsOrigin(),
                bound.contextAsTarget(),
                bound.viewerId(),
                bound.viewerIsMaster(),
                bound.includeUnverified(),
                bound.includeReaders(),
                bound.unfilteredProfileType(),
                bound.profileType(),
                bound.unfilteredRelationshipType(),
                bound.relationshipType(),
                bound.skipName(),
                bound.namePattern(),
                bound.skipNick(),
                bound.nickPattern(),
                bound.skipExact(),
                bound.exactNick(),
                bound.skipNameCursor(),
                bound.lastSeenName(),
                bound.skipNickCursor(),
                bound.lastSeenNick(),
                bound.lastSeenId(),
                bound.ascending(),
                bound.descending(),
                bound.nickOrder(),
                bound.nameOrder(),
                bound.limit()).stream().map(ProfilePersistenceMapper::toDomain).toList();
    }

    @Override
    public long countRelatedAfterCursor(final RelatedProfilePageCriteria criteria) {
        final var bound = bind(criteria);
        return jpa.countRelated(
                bound.contextId(),
                bound.contextAsOrigin(),
                bound.contextAsTarget(),
                bound.viewerId(),
                bound.viewerIsMaster(),
                bound.includeUnverified(),
                bound.includeReaders(),
                bound.unfilteredProfileType(),
                bound.profileType(),
                bound.unfilteredRelationshipType(),
                bound.relationshipType(),
                bound.skipName(),
                bound.namePattern(),
                bound.skipNick(),
                bound.nickPattern(),
                bound.skipExact(),
                bound.exactNick(),
                bound.skipNameCursor(),
                bound.lastSeenName(),
                bound.skipNickCursor(),
                bound.lastSeenNick(),
                bound.lastSeenId(),
                bound.ascending(),
                bound.descending());
    }

    private RelatedBinding bind(final RelatedProfilePageCriteria criteria) {
        final var unfilteredProfileType = criteria.profileType() == null;
        final var unfilteredRelationshipType = criteria.relationshipType() == null;
        final var filterNick = criteria.hasNickFilter() && !criteria.exact();
        return new RelatedBinding(
                criteria.contextId(),
                criteria.contextAsOrigin(),
                !criteria.contextAsOrigin(),
                criteria.viewerProfileId(),
                criteria.includeReaders(),
                criteria.includeUnverified(),
                criteria.includeReaders(),
                unfilteredProfileType,
                unfilteredProfileType ? Profile.Type.MASTER.name() : criteria.profileType().name(),
                unfilteredRelationshipType,
                unfilteredRelationshipType ? Relationship.Type.PENDING.name() : criteria.relationshipType().name(),
                !criteria.hasNameFilter(),
                criteria.hasNameFilter() ? likePattern(criteria.nameContains()) : "%",
                !filterNick,
                filterNick ? likePattern(criteria.nickContains()) : "%",
                !criteria.exact(),
                criteria.nickContains() == null ? "" : criteria.nickContains(),
                !criteria.hasCursor(),
                criteria.hasCursor() ? criteria.lastSeenName() : "",
                !criteria.hasNickCursor(),
                criteria.hasNickCursor() ? criteria.lastSeenNick() : "",
                criteria.lastSeenId() == null ? ABSENT_CURSOR_ID : criteria.lastSeenId(),
                !criteria.reverse(),
                criteria.reverse(),
                filterNick,
                !filterNick,
                criteria.limit());
    }

    private record RelatedBinding(
            UUID contextId,
            boolean contextAsOrigin,
            boolean contextAsTarget,
            UUID viewerId,
            boolean viewerIsMaster,
            boolean includeUnverified,
            boolean includeReaders,
            boolean unfilteredProfileType,
            String profileType,
            boolean unfilteredRelationshipType,
            String relationshipType,
            boolean skipName,
            String namePattern,
            boolean skipNick,
            String nickPattern,
            boolean skipExact,
            String exactNick,
            boolean skipNameCursor,
            String lastSeenName,
            boolean skipNickCursor,
            String lastSeenNick,
            UUID lastSeenId,
            boolean ascending,
            boolean descending,
            boolean nickOrder,
            boolean nameOrder,
            int limit) {
    }

}
