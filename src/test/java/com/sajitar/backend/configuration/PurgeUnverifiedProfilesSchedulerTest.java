package com.sajitar.backend.configuration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import com.sajitar.backend.application.usecase.profile.PurgeExpiredChangeEmailCheckersUseCase;
import com.sajitar.backend.application.usecase.profile.PurgeExpiredChangePasswordCheckersUseCase;
import com.sajitar.backend.application.usecase.profile.PurgeExpiredDeleteProfileCheckersUseCase;
import com.sajitar.backend.application.usecase.profile.PurgeExpiredSessionsCheckersUseCase;
import com.sajitar.backend.application.usecase.profile.PurgeUnverifiedProfilesUseCase;

@DisplayName("PurgeUnverifiedProfilesScheduler")
class PurgeUnverifiedProfilesSchedulerTest {

    @Test
    @DisplayName("Delega a varredura aos use cases")
    void delegatesToUseCases() {
        final var unverified = mock(PurgeUnverifiedProfilesUseCase.class);
        final var changePassword = mock(PurgeExpiredChangePasswordCheckersUseCase.class);
        final var changeEmail = mock(PurgeExpiredChangeEmailCheckersUseCase.class);
        final var deleteProfile = mock(PurgeExpiredDeleteProfileCheckersUseCase.class);
        final var signIn = mock(PurgeExpiredSessionsCheckersUseCase.class);
        final var scheduler = new PurgeUnverifiedProfilesScheduler(
                unverified, changePassword, changeEmail, deleteProfile, signIn);

        scheduler.execute();

        verify(unverified).execute();
        verify(changePassword).execute();
        verify(changeEmail).execute();
        verify(deleteProfile).execute();
        verify(signIn).execute();
    }

    @Test
    @DisplayName("PRODUCTION cria o scheduler")
    void productionCreatesScheduler() {
        runner("PRODUCTION").run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).hasSingleBean(PurgeUnverifiedProfilesScheduler.class);
        });
    }

    @Test
    @DisplayName("CI não cria o scheduler")
    void ciOmitsScheduler() {
        runner("CI").run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).doesNotHaveBean(PurgeUnverifiedProfilesScheduler.class);
        });
    }

    private static ApplicationContextRunner runner(final String profile) {
        return new ApplicationContextRunner()
                .withInitializer(context -> context.getEnvironment().setActiveProfiles(profile))
                .withPropertyValues("sajitar.profile.unverified-purge-zone=America/Sao_Paulo")
                .withBean(PurgeUnverifiedProfilesUseCase.class, () -> mock(PurgeUnverifiedProfilesUseCase.class))
                .withBean(PurgeExpiredChangePasswordCheckersUseCase.class,
                        () -> mock(PurgeExpiredChangePasswordCheckersUseCase.class))
                .withBean(PurgeExpiredChangeEmailCheckersUseCase.class,
                        () -> mock(PurgeExpiredChangeEmailCheckersUseCase.class))
                .withBean(PurgeExpiredDeleteProfileCheckersUseCase.class,
                        () -> mock(PurgeExpiredDeleteProfileCheckersUseCase.class))
                .withBean(PurgeExpiredSessionsCheckersUseCase.class,
                        () -> mock(PurgeExpiredSessionsCheckersUseCase.class))
                .withUserConfiguration(PurgeUnverifiedProfilesScheduler.class);
    }

}
