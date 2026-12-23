package com.sajitar.backend.adapter.in.web.controller.profile;

import static org.springframework.util.StringUtils.hasText;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import com.sajitar.backend.adapter.in.web.contract.profile.ChangeEmailRequest;
import com.sajitar.backend.adapter.in.web.contract.profile.CreateProfileRequest;
import com.sajitar.backend.adapter.in.web.contract.profile.EmailChangeConfirmRequest;
import com.sajitar.backend.adapter.in.web.contract.profile.PasswordChangeRequest;
import com.sajitar.backend.adapter.in.web.contract.profile.PasswordRecoveryConfirmRequest;
import com.sajitar.backend.adapter.in.web.contract.profile.DeleteProfileRequest;
import com.sajitar.backend.adapter.in.web.contract.profile.PatchProfileRequest;
import com.sajitar.backend.adapter.in.web.contract.profile.ProfileApi;
import com.sajitar.backend.adapter.in.web.contract.profile.ProfileDetailsResponse;
import com.sajitar.backend.adapter.in.web.contract.profile.ProfilePageResponse;
import com.sajitar.backend.adapter.in.web.contract.profile.ProfileSummaryResponse;
import com.sajitar.backend.adapter.in.web.contract.profile.RecoverPasswordRequest;
import com.sajitar.backend.adapter.in.web.contract.profile.UpdateProfileRequest;
import com.sajitar.backend.adapter.in.web.controller.token.RequestOrigins;
import com.sajitar.backend.application.command.profile.RequestChangeEmailCommand;
import com.sajitar.backend.application.command.profile.RequestProfileDeletionCommand;
import com.sajitar.backend.application.query.profile.ListProfilesQuery;
import com.sajitar.backend.application.query.profile.ListRelatedProfilesQuery;
import com.sajitar.backend.application.query.profile.NickCursor;
import com.sajitar.backend.application.query.profile.ProfileCursor;
import com.sajitar.backend.application.usecase.profile.ChangeEmailUseCase;
import com.sajitar.backend.application.usecase.profile.ChangeOwnPasswordUseCase;
import com.sajitar.backend.application.usecase.profile.ConfirmChangeEmailUseCase;
import com.sajitar.backend.application.usecase.profile.ConfirmPasswordRecoveryUseCase;
import com.sajitar.backend.application.usecase.profile.CreateProfileUseCase;
import com.sajitar.backend.application.usecase.profile.DeleteProfileUseCase;
import com.sajitar.backend.application.usecase.profile.GetProfileDetailsUseCase;
import com.sajitar.backend.application.usecase.profile.GetProfileUseCase;
import com.sajitar.backend.application.usecase.profile.ListProfilesUseCase;
import com.sajitar.backend.application.usecase.profile.ListRelatedProfilesUseCase;
import com.sajitar.backend.application.usecase.profile.PatchProfileUseCase;
import com.sajitar.backend.application.usecase.profile.RequestChangeEmailUseCase;
import com.sajitar.backend.application.usecase.profile.RequestPasswordRecoveryUseCase;
import com.sajitar.backend.application.usecase.profile.RequestProfileDeletionUseCase;
import com.sajitar.backend.application.usecase.profile.UpdateProfileUseCase;
import com.sajitar.backend.domain.exception.InvalidProfileTypeException;
import com.sajitar.backend.domain.exception.InvalidRelationshipTypeException;
import com.sajitar.backend.domain.model.profile.Profile;
import com.sajitar.backend.domain.model.relationship.Relationship;
import com.sajitar.backend.domain.model.token.Session;

import jakarta.servlet.http.HttpServletRequest;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@RestController
public class ProfileController implements ProfileApi {

    private final CreateProfileUseCase createProfile;

    private final ChangeOwnPasswordUseCase changeOwnPassword;

    private final RequestPasswordRecoveryUseCase requestPasswordRecovery;

    private final ConfirmPasswordRecoveryUseCase confirmPasswordRecovery;

    private final RequestChangeEmailUseCase requestChangeEmail;

    private final ConfirmChangeEmailUseCase confirmChangeEmail;

    private final ChangeEmailUseCase changeEmail;

    private final RequestProfileDeletionUseCase requestProfileDeletion;

    private final UpdateProfileUseCase updateProfile;

    private final PatchProfileUseCase patchProfile;

    private final DeleteProfileUseCase deleteProfile;

    private final GetProfileUseCase getProfile;

    private final GetProfileDetailsUseCase getProfileDetails;

    private final ListProfilesUseCase listProfiles;

    private final ListRelatedProfilesUseCase listRelatedProfiles;

    private final RequestOrigins origins;

    @Override
    public ResponseEntity<ProfileDetailsResponse> postProfile(
            final CreateProfileRequest request,
            final Session session) {
        final var viewerProfileId = session == null ? null : session.profileId();
        return ResponseEntity.ok(ProfileDetailsResponse.from(createProfile.execute(request.toCommand(), viewerProfileId)));
    }

    @Override
    public ResponseEntity<Void> postPasswordChange(
            final Session session,
            final PasswordChangeRequest request,
            final HttpServletRequest http) {
        changeOwnPassword.execute(request.toCommand(session.profileId(), origins.address(http)));
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<Void> postPasswordRecovery(
            final RecoverPasswordRequest request,
            final HttpServletRequest http) {
        requestPasswordRecovery.execute(request.toCommand(origins.address(http)));
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<Void> postPasswordRecoveryConfirm(
            final PasswordRecoveryConfirmRequest request,
            final HttpServletRequest http) {
        confirmPasswordRecovery.execute(request.toCommand(origins.address(http)));
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<Void> postEmailChangeCurrent(final Session session, final HttpServletRequest http) {
        requestChangeEmail.execute(new RequestChangeEmailCommand(session.profileId(), origins.address(http)));
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<Void> postEmailChangeConfirm(
            final Session session,
            final EmailChangeConfirmRequest request,
            final HttpServletRequest http) {
        confirmChangeEmail.execute(request.toCommand(session.profileId(), origins.address(http)));
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<Void> postEmailChange(
            final Session session,
            final ChangeEmailRequest request,
            final HttpServletRequest http) {
        changeEmail.execute(request.toCommand(session.profileId(), origins.address(http)));
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<Void> postProfileDeletion(final Session session, final HttpServletRequest http) {
        requestProfileDeletion.execute(new RequestProfileDeletionCommand(session.profileId(), origins.address(http)));
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<ProfileDetailsResponse> putProfile(
            final UUID id,
            final UpdateProfileRequest request,
            final Session session,
            final HttpServletRequest http) {
        return ResponseEntity.ok(ProfileDetailsResponse.from(
                updateProfile.execute(request.toCommand(id, origins.address(http)), session.profileId())));
    }

    @Override
    public ResponseEntity<ProfileDetailsResponse> patchProfile(
            final UUID id,
            final PatchProfileRequest request,
            final Session session,
            final HttpServletRequest http) {
        return ResponseEntity.ok(ProfileDetailsResponse.from(
                patchProfile.execute(request.toCommand(id, origins.address(http)), session.profileId())));
    }

    @Override
    public ResponseEntity<Void> deleteProfile(
            final UUID id,
            final DeleteProfileRequest request,
            final Session session,
            final HttpServletRequest http) {
        deleteProfile.execute(request.toCommand(id, session.profileId(), origins.address(http)));
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<ProfileSummaryResponse> getProfile(final UUID id, final Session session) {
        return ResponseEntity.of(getProfile.execute(id, session.profileId()).map(ProfileSummaryResponse::from));
    }

    @Override
    public ResponseEntity<ProfileDetailsResponse> getProfileDetails(final UUID id, final Session session) {
        return ResponseEntity.of(getProfileDetails.execute(id, session.profileId()).map(ProfileDetailsResponse::from));
    }

    @Override
    public ResponseEntity<?> getProfiles(
            final String name,
            final String nick,
            final Boolean exact,
            final String type,
            final Boolean verified,
            final String lastSeenName,
            final String lastSeenNick,
            final UUID lastSeenId,
            final int limit,
            final boolean reverse,
            final Session session) {
        final var nameText = hasText(name) ? name : null;
        final var nickText = hasText(nick) ? nick : null;
        final var exactSearch = Boolean.TRUE.equals(exact);
        final var nickSearch = nickText != null && nameText == null && !exactSearch;
        final var cursor = !nickSearch && !exactSearch && hasText(lastSeenName) && lastSeenId != null
                ? new ProfileCursor(lastSeenName, lastSeenId)
                : null;
        final var nickCursor = nickSearch && hasText(lastSeenNick) && lastSeenId != null
                ? new NickCursor(lastSeenNick, lastSeenId)
                : null;
        final var page = listProfiles.execute(new ListProfilesQuery(
                limit,
                reverse,
                nameText,
                nickText,
                exact,
                hasText(type) ? Profile.Type.parse(type) : null,
                verified,
                cursor,
                nickCursor,
                session.profileId()));
        if (page.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        if (exactSearch) {
            return ResponseEntity.ok(ProfileSummaryResponse.from(page.content().getFirst()));
        }
        return ResponseEntity.ok(ProfilePageResponse.from(page));
    }

    @Override
    public ResponseEntity<?> getRelatedProfilesByOrigin(
            final UUID id,
            final String name,
            final String nick,
            final Boolean exact,
            final String profileType,
            final String relationshipType,
            final String lastSeenName,
            final String lastSeenNick,
            final UUID lastSeenId,
            final int limit,
            final boolean reverse,
            final Session session) {
        return relatedProfiles(
                id,
                true,
                name,
                nick,
                exact,
                profileType,
                relationshipType,
                lastSeenName,
                lastSeenNick,
                lastSeenId,
                limit,
                reverse,
                session);
    }

    @Override
    public ResponseEntity<?> getRelatedProfilesByTarget(
            final UUID id,
            final String name,
            final String nick,
            final Boolean exact,
            final String profileType,
            final String relationshipType,
            final String lastSeenName,
            final String lastSeenNick,
            final UUID lastSeenId,
            final int limit,
            final boolean reverse,
            final Session session) {
        return relatedProfiles(
                id,
                false,
                name,
                nick,
                exact,
                profileType,
                relationshipType,
                lastSeenName,
                lastSeenNick,
                lastSeenId,
                limit,
                reverse,
                session);
    }

    private ResponseEntity<?> relatedProfiles(
            final UUID id,
            final boolean contextAsOrigin,
            final String name,
            final String nick,
            final Boolean exact,
            final String profileType,
            final String relationshipType,
            final String lastSeenName,
            final String lastSeenNick,
            final UUID lastSeenId,
            final int limit,
            final boolean reverse,
            final Session session) {
        final var nameText = hasText(name) ? name : null;
        final var nickText = hasText(nick) ? nick : null;
        final var exactSearch = Boolean.TRUE.equals(exact);
        final var nickSearch = nickText != null && nameText == null && !exactSearch;
        final var cursor = !nickSearch && !exactSearch && hasText(lastSeenName) && lastSeenId != null
                ? new ProfileCursor(lastSeenName, lastSeenId)
                : null;
        final var nickCursor = nickSearch && hasText(lastSeenNick) && lastSeenId != null
                ? new NickCursor(lastSeenNick, lastSeenId)
                : null;
        final var page = listRelatedProfiles.execute(new ListRelatedProfilesQuery(
                id,
                contextAsOrigin,
                limit,
                reverse,
                nameText,
                nickText,
                exact,
                parseProfileType(profileType),
                parseRelationshipType(relationshipType),
                cursor,
                nickCursor,
                session.profileId()));
        if (page.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        if (exactSearch) {
            return ResponseEntity.ok(ProfileSummaryResponse.from(page.content().getFirst()));
        }
        return ResponseEntity.ok(ProfilePageResponse.from(page));
    }

    private static Profile.Type parseProfileType(final String raw) {
        if (!hasText(raw)) {
            return null;
        }
        try {
            return Profile.Type.parse(raw);
        } catch (final InvalidProfileTypeException invalid) {
            throw new InvalidProfileTypeException("profileType", invalid.rejectedValue());
        }
    }

    private static Relationship.Type parseRelationshipType(final String raw) {
        if (!hasText(raw)) {
            return null;
        }
        try {
            return Relationship.Type.parse(raw);
        } catch (final InvalidRelationshipTypeException invalid) {
            throw InvalidRelationshipTypeException.unknown("relationshipType", invalid.rejectedValue());
        }
    }

}
