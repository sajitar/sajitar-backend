package com.sajitar.backend.domain.port.profile;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.sajitar.backend.domain.model.profile.Profile;

public interface ProfileRepository {

    Profile save(Profile profile);

    Optional<Profile> findById(UUID id);

    Optional<Profile> findByEmail(String email);

    Optional<Profile> findByNick(String nick);

    List<UUID> findUnverifiedCreatedBefore(Instant cutoff);

    void deleteById(UUID id);

    List<Profile> findPage(ProfilePageCriteria criteria);

    long countAfterCursor(ProfilePageCriteria criteria);

    List<Profile> findRelatedPage(RelatedProfilePageCriteria criteria);

    long countRelatedAfterCursor(RelatedProfilePageCriteria criteria);

}
