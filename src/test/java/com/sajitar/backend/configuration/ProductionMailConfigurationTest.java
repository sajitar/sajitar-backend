package com.sajitar.backend.configuration;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import com.sajitar.backend.domain.port.Mailer;

@DisplayName("ProductionMailConfiguration")
class ProductionMailConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withInitializer(context -> context.getEnvironment().setActiveProfiles("PRODUCTION"))
            .withPropertyValues(
                    "sajitar.mail.host=smtp.internal",
                    "sajitar.mail.port=587",
                    "sajitar.mail.from=noreply@smtp.internal",
                    "sajitar.mail.username=smtp-user",
                    "sajitar.mail.password=smtp-secret",
                    "sajitar.mail.starttls=true",
                    "sajitar.mail.connection-timeout=5000",
                    "sajitar.mail.timeout=3000",
                    "sajitar.mail.write-timeout=5000");

    @Test
    @DisplayName("Cria JavaMailSender com STARTTLS obrigatório e timeouts finitos")
    void buildsProductionSender() {
        final var mail = new MailProperties("smtp.internal", 587, "noreply@smtp.internal");
        final var production = new ProductionMailProperties("smtp-user", "smtp-secret", true, 5000, 3000, 5000);

        final var sender = new ProductionMailConfiguration().productionJavaMailSender(mail, production);

        assertThat(sender).isInstanceOf(JavaMailSenderImpl.class);
        final var impl = (JavaMailSenderImpl) sender;
        assertThat(impl.getHost()).isEqualTo("smtp.internal");
        assertThat(impl.getPort()).isEqualTo(587);
        assertThat(impl.getUsername()).isEqualTo("smtp-user");
        assertThat(impl.getPassword()).isEqualTo("smtp-secret");
        assertThat(impl.getJavaMailProperties())
                .containsEntry("mail.smtp.auth", "true")
                .containsEntry("mail.smtp.starttls.enable", "true")
                .containsEntry("mail.smtp.starttls.required", "true")
                .containsEntry("mail.smtp.ssl.enable", "false")
                .containsEntry("mail.smtp.ssl.checkserveridentity", "true")
                .containsEntry("mail.smtp.connectiontimeout", "5000")
                .containsEntry("mail.smtp.timeout", "3000")
                .containsEntry("mail.smtp.writetimeout", "5000")
                .doesNotContainKey("mail.smtp.ssl.trust");
    }

    @Test
    @DisplayName("PRODUCTION registra só o SmtpMailer")
    void registersOnlySmtpMailer() {
        runner.withUserConfiguration(MailScan.class).run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).hasSingleBean(Mailer.class);
            assertThat(context.getBean(Mailer.class).getClass().getSimpleName()).isEqualTo("SmtpMailer");
        });
    }

    @Test
    @DisplayName("STARTTLS falso impede o boot")
    void rejectsDisabledStarttls() {
        runner.withPropertyValues("sajitar.mail.starttls=false")
                .withUserConfiguration(ProductionMailConfiguration.class)
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasStackTraceContaining("sajitar.mail.starttls must be true");
                    assertThat(context.getStartupFailure().toString()).doesNotContain("smtp-secret");
                });
    }

    @Configuration
    @ComponentScan("com.sajitar.backend.adapter.out.mail")
    @Import({ ProductionMailConfiguration.class, MailpitMailConfiguration.class })
    static class MailScan {
    }

}
