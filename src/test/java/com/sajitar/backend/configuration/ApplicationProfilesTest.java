package com.sajitar.backend.configuration;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Properties;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mock.env.MockEnvironment;

@DisplayName("Perfis da aplicação")
class ApplicationProfilesTest {

    @Test
    @DisplayName("O application.yml declara o nome, o perfil ativo e os defaults seguros")
    void mainFileDeclaresSafeDefaults() {
        final var properties = properties("application.yml");

        assertThat(properties.keySet()).containsExactlyInAnyOrder(
                "spring.application.name",
                "spring.profiles.active",
                "spring.jmx.enabled",
                "spring.jpa.show-sql",
                "spring.sql.init.mode",
                "springdoc.api-docs.enabled",
                "springdoc.swagger-ui.enabled",
                "management.endpoints.web.exposure.include",
                "management.endpoints.jmx.exposure.exclude",
                "management.endpoint.health.show-details",
                "management.endpoint.health.show-components");
        assertThat(properties.getProperty("spring.application.name")).isEqualTo("backend");
        assertThat(properties.getProperty("spring.profiles.active")).isEqualTo("${SPRING_PROFILES_ACTIVE}");
        assertThat(properties.getProperty("spring.jmx.enabled")).isEqualTo("false");
        assertThat(properties.getProperty("spring.jpa.show-sql")).isEqualTo("false");
        assertThat(properties.getProperty("spring.sql.init.mode")).isEqualTo("never");
        assertThat(properties.getProperty("springdoc.api-docs.enabled")).isEqualTo("false");
        assertThat(properties.getProperty("springdoc.swagger-ui.enabled")).isEqualTo("false");
        assertThat(properties.getProperty("management.endpoints.web.exposure.include")).isEqualTo("health");
        assertThat(properties.getProperty("management.endpoints.jmx.exposure.exclude")).isEqualTo("*");
        assertThat(properties.getProperty("management.endpoint.health.show-details")).isEqualTo("never");
        assertThat(properties.getProperty("management.endpoint.health.show-components")).isEqualTo("never");
    }

    @ParameterizedTest
    @ValueSource(strings = { "LOCAL", "DOCKER", "DEMO" })
    @DisplayName("LOCAL, DOCKER e DEMO ligam o springdoc")
    void apiProfilesEnableSpringdoc(final String profile) {
        final var properties = properties("application-" + profile + ".yml");

        assertThat(properties.getProperty("springdoc.api-docs.enabled")).isEqualTo("true");
        assertThat(properties.getProperty("springdoc.swagger-ui.enabled")).isEqualTo("true");
    }

    @ParameterizedTest
    @ValueSource(strings = { "LOCAL-TEST", "CI", "DOCKER-TEST" })
    @DisplayName("Os perfis de teste não ligam o springdoc")
    void testProfilesLeaveSpringdocDisabled(final String profile) {
        final var properties = properties("application-" + profile + ".yml");

        assertThat(properties.getProperty("springdoc.api-docs.enabled")).isNotEqualTo("true");
        assertThat(properties.getProperty("springdoc.swagger-ui.enabled")).isNotEqualTo("true");
    }

    @ParameterizedTest
    @ValueSource(strings = { "LOCAL", "DOCKER" })
    @DisplayName("LOCAL e DOCKER mostram o SQL")
    void localAndDockerShowSql(final String profile) {
        assertThat(environment(profile).getProperty("spring.jpa.show-sql")).isEqualTo("true");
    }

    @ParameterizedTest
    @ValueSource(strings = { "DEMO", "LOCAL-TEST", "CI", "DOCKER-TEST" })
    @DisplayName("DEMO e os perfis de teste ocultam o SQL")
    void otherProfilesHideSql(final String profile) {
        assertThat(environment(profile).getProperty("spring.jpa.show-sql")).isEqualTo("false");
    }

    @ParameterizedTest
    @ValueSource(strings = { "LOCAL", "LOCAL-TEST", "CI", "DEMO", "DOCKER", "DOCKER-TEST" })
    @DisplayName("Nenhum dos seis perfis liga o JMX")
    void profilesKeepJmxDisabled(final String profile) {
        final var environment = environment(profile);

        assertThat(environment.getProperty("spring.jmx.enabled")).isEqualTo("false");
        assertThat(environment.getProperty("management.endpoints.jmx.exposure.exclude")).isEqualTo("*");
    }

    @ParameterizedTest
    @ValueSource(strings = { "LOCAL", "LOCAL-TEST", "CI", "DEMO", "DOCKER", "DOCKER-TEST" })
    @DisplayName("O YAML do perfil não lê variável de ambiente")
    void profileFileUsesLiteralValues(final String profile) {
        assertThat(properties("application-" + profile + ".yml").values())
                .isNotEmpty()
                .map(String::valueOf)
                .noneMatch(value -> value.contains("${"));
    }

    @ParameterizedTest
    @ValueSource(strings = { "LOCAL", "LOCAL-TEST", "CI", "DEMO", "DOCKER", "DOCKER-TEST" })
    @DisplayName("Cada perfil liga as propriedades do Sajitar, o banco e o Redis")
    void bindsSajitarProperties(final String profile) {
        final var environment = environment(profile);
        final var binder = Binder.get(environment);

        assertThat(binder.bind("sajitar.schema", SchemaProperties.class).get().beforeScripts())
                .containsExactly("util/functions.sql", "util/enums.sql");
        assertThat(binder.bind("sajitar.security.jwt", JwtProperties.class).get().issuer())
                .isEqualTo("sajitar-backend");
        assertThat(binder.bind("sajitar.security.attempt", AttemptProperties.class).get().trustForwardedFor())
                .isFalse();
        assertThat(binder.bind("sajitar.profile", ProfilePurgeProperties.class).get().sessionsMaxAgeMinutes())
                .isEqualTo(30);
        assertThat(binder.bind("sajitar.domain.validation", ValidationProperties.class).get().limit().max())
                .isEqualTo(100);
        assertThat(environment.getProperty("spring.datasource.url")).startsWith("jdbc:postgresql://");
        assertThat(environment.getProperty("spring.data.redis.host")).isNotBlank();
    }

    @Test
    @DisplayName("O YAML de PRODUCTION usa placeholder sem fallback")
    void productionFileUsesPlaceholdersWithoutFallback() {
        final var properties = properties("application-PRODUCTION.yml");

        assertThat(properties.stringPropertyNames())
                .doesNotContain("sajitar.schema.before", "sajitar.schema.after");
        assertThat(properties.getProperty("sajitar.schema.ddl-auto")).isEqualTo("validate");
        assertThat(properties.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");
        assertThat(properties.getProperty("spring.datasource.driver-class-name"))
                .isEqualTo("org.postgresql.Driver");
        assertThat(properties.getProperty("spring.data.redis.ssl.enabled")).isEqualTo("true");
        assertThat(properties.getProperty("sajitar.mail.starttls")).isEqualTo("true");
        assertThat(properties.getProperty("spring.jpa.show-sql")).isEqualTo("false");
        assertThat(properties.getProperty("spring.sql.init.mode")).isEqualTo("never");
        assertThat(properties.getProperty("springdoc.api-docs.enabled")).isEqualTo("false");
        assertThat(properties.getProperty("springdoc.swagger-ui.enabled")).isEqualTo("false");
        assertThat(properties.getProperty("management.endpoints.web.exposure.include")).isEqualTo("health");
        assertThat(properties.getProperty("management.endpoint.health.show-details")).isEqualTo("never");
        assertThat(properties.getProperty("management.endpoint.health.show-components")).isEqualTo("never");
        assertThat(properties.getProperty("spring.jmx.enabled")).isEqualTo("false");
        assertThat(properties.getProperty("management.endpoints.jmx.exposure.exclude")).isEqualTo("*");
        assertThat(properties.getProperty("sajitar.domain.validation.profile.birthday.min-age-years"))
                .isEqualTo("18");
        assertThat(properties.getProperty("sajitar.domain.validation.limit.max")).isEqualTo("100");
        assertThat(properties.getProperty("sajitar.profile.unverified-max-age-minutes")).isEqualTo("30");
        assertThat(properties.getProperty("sajitar.profile.change-password-max-age-minutes")).isEqualTo("30");
        assertThat(properties.getProperty("sajitar.profile.change-email-max-age-minutes")).isEqualTo("30");
        assertThat(properties.getProperty("sajitar.profile.delete-profile-max-age-minutes")).isEqualTo("30");
        assertThat(properties.getProperty("sajitar.profile.sessions-max-age-minutes")).isEqualTo("30");
        assertThat(properties.getProperty("sajitar.profile.unverified-purge-zone"))
                .isEqualTo("America/Sao_Paulo");
        assertThat(properties.keySet()).map(String::valueOf).containsExactlyInAnyOrder(PRODUCTION_KEYS);
        properties.values().forEach(value -> {
            final var text = String.valueOf(value);
            if (text.contains("${")) {
                assertThat(text).matches("\\$\\{[A-Z0-9_]+}");
            }
        });
    }

    @Test
    @DisplayName("PRODUCTION liga o Sajitar com propriedade sintética")
    void bindsProductionProperties() {
        final var environment = productionEnvironment();
        final var binder = Binder.get(environment);

        assertThat(environment.getProperty("sajitar.schema.ddl-auto")).isEqualTo("validate");
        assertThat(environment.getProperty("sajitar.schema.before")).isNull();
        assertThat(environment.getProperty("sajitar.schema.after")).isNull();
        assertThat(environment.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");
        assertThat(binder.bind("sajitar.security.jwt", JwtProperties.class).get().issuer())
                .isEqualTo("prod-issuer");
        assertThat(binder.bind("sajitar.security.jwt", JwtProperties.class).get().expirationSeconds())
                .isEqualTo(60);
        assertThat(binder.bind("sajitar.security.attempt", AttemptProperties.class).get().credentialsMax())
                .isEqualTo(5);
        assertThat(binder.bind("sajitar.security.attempt", AttemptProperties.class).get().trustForwardedFor())
                .isFalse();
        assertThat(binder.bind("sajitar.profile", ProfilePurgeProperties.class).get().sessionsMaxAgeMinutes())
                .isEqualTo(30);
        assertThat(binder.bind("sajitar.domain.validation", ValidationProperties.class).get().limit().max())
                .isEqualTo(100);
        assertThat(binder.bind("sajitar.mail", MailProperties.class).get().host()).isEqualTo("smtp.internal");
        assertThat(binder.bind("sajitar.mail", ProductionMailProperties.class).get().username())
                .isEqualTo("smtp-user");
        assertThat(binder.bind("sajitar.mail", ProductionMailProperties.class).get().starttls()).isTrue();
        assertThat(binder.bind("sajitar.mail", ProductionMailProperties.class).get().connectionTimeout())
                .isEqualTo(5000);
        assertThat(environment.getProperty("spring.datasource.url")).contains("sslmode=verify-full");
        assertThat(environment.getProperty("spring.data.redis.ssl.enabled")).isEqualTo("true");
    }

    @ParameterizedTest
    @ValueSource(strings = { "LOCAL", "DEMO", "DOCKER" })
    @DisplayName("Os perfis da API ligam o SMTP do Mailpit")
    void bindsMailProperties(final String profile) {
        final var mail = Binder.get(environment(profile)).bind("sajitar.mail", MailProperties.class).get();

        assertThat(mail.port()).isEqualTo(1025);
        assertThat(mail.from()).isEqualTo("noreply@localhost");
    }

    private static Properties properties(final String location) {
        final var yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new ClassPathResource(location));
        return yaml.getObject();
    }

    private static ConfigurableEnvironment environment(final String profile) {
        final var environment = new MockEnvironment().withProperty("spring.profiles.active", profile);
        ConfigDataEnvironmentPostProcessor.applyTo(environment);
        return environment;
    }

    private static ConfigurableEnvironment productionEnvironment() {
        final var environment = new MockEnvironment()
                .withProperty("spring.profiles.active", "PRODUCTION")
                .withProperty("SPRING_PROFILES_ACTIVE", "PRODUCTION")
                .withProperty("SPRING_DATASOURCE_URL",
                        "jdbc:postgresql://db.internal:5432/sajitar?sslmode=verify-full")
                .withProperty("SPRING_DATASOURCE_USERNAME", "app")
                .withProperty("SPRING_DATASOURCE_PASSWORD", "db-secret")
                .withProperty("SPRING_DATA_REDIS_HOST", "redis.internal")
                .withProperty("SPRING_DATA_REDIS_PORT", "6379")
                .withProperty("SPRING_DATA_REDIS_USERNAME", "app")
                .withProperty("SPRING_DATA_REDIS_PASSWORD", "redis-secret")
                .withProperty("SAJITAR_SECURITY_JWT_SECRET", "prod-secret-must-be-32-bytes-min")
                .withProperty("SAJITAR_SECURITY_JWT_EXPIRATION_SECONDS", "60")
                .withProperty("SAJITAR_SECURITY_JWT_REFRESH_EXPIRATION_SECONDS", "120")
                .withProperty("SAJITAR_SECURITY_JWT_SESSION_MAX_SECONDS", "180")
                .withProperty("SAJITAR_SECURITY_JWT_MAX_SESSIONS_PER_PROFILE", "2")
                .withProperty("SAJITAR_SECURITY_JWT_REFRESH_GRACE_SECONDS", "0")
                .withProperty("SAJITAR_SECURITY_JWT_ISSUER", "prod-issuer")
                .withProperty("SAJITAR_SECURITY_JWT_AUDIENCE", "prod-clients")
                .withProperty("SAJITAR_SECURITY_ATTEMPT_CREDENTIALS_MAX", "5")
                .withProperty("SAJITAR_SECURITY_ATTEMPT_CREDENTIALS_WINDOW_SECONDS", "60")
                .withProperty("SAJITAR_SECURITY_ATTEMPT_REFRESH_MAX", "5")
                .withProperty("SAJITAR_SECURITY_ATTEMPT_REFRESH_WINDOW_SECONDS", "60")
                .withProperty("SAJITAR_SECURITY_ATTEMPT_TRUST_FORWARDED_FOR", "false")
                .withProperty("SAJITAR_MAIL_HOST", "smtp.internal")
                .withProperty("SAJITAR_MAIL_PORT", "587")
                .withProperty("SAJITAR_MAIL_FROM", "noreply@smtp.internal")
                .withProperty("SAJITAR_MAIL_USERNAME", "smtp-user")
                .withProperty("SAJITAR_MAIL_PASSWORD", "smtp-secret")
                .withProperty("SAJITAR_MAIL_CONNECTION_TIMEOUT", "5000")
                .withProperty("SAJITAR_MAIL_TIMEOUT", "3000")
                .withProperty("SAJITAR_MAIL_WRITE_TIMEOUT", "5000");
        ConfigDataEnvironmentPostProcessor.applyTo(environment);
        return environment;
    }

    private static final String[] PRODUCTION_KEYS = {
            "spring.datasource.url",
            "spring.datasource.username",
            "spring.datasource.password",
            "spring.datasource.driver-class-name",
            "spring.jpa.show-sql",
            "spring.jpa.hibernate.ddl-auto",
            "spring.sql.init.mode",
            "spring.jmx.enabled",
            "spring.data.redis.host",
            "spring.data.redis.port",
            "spring.data.redis.username",
            "spring.data.redis.password",
            "spring.data.redis.ssl.enabled",
            "springdoc.api-docs.enabled",
            "springdoc.swagger-ui.enabled",
            "management.endpoints.web.exposure.include",
            "management.endpoints.jmx.exposure.exclude",
            "management.endpoint.health.show-details",
            "management.endpoint.health.show-components",
            "sajitar.schema.ddl-auto",
            "sajitar.domain.validation.profile.birthday.min-age-years",
            "sajitar.domain.validation.limit.max",
            "sajitar.profile.unverified-max-age-minutes",
            "sajitar.profile.change-password-max-age-minutes",
            "sajitar.profile.change-email-max-age-minutes",
            "sajitar.profile.delete-profile-max-age-minutes",
            "sajitar.profile.sessions-max-age-minutes",
            "sajitar.profile.unverified-purge-zone",
            "sajitar.security.jwt.secret",
            "sajitar.security.jwt.expiration-seconds",
            "sajitar.security.jwt.refresh-expiration-seconds",
            "sajitar.security.jwt.session-max-seconds",
            "sajitar.security.jwt.max-sessions-per-profile",
            "sajitar.security.jwt.refresh-grace-seconds",
            "sajitar.security.jwt.issuer",
            "sajitar.security.jwt.audience",
            "sajitar.security.attempt.credentials-max",
            "sajitar.security.attempt.credentials-window-seconds",
            "sajitar.security.attempt.refresh-max",
            "sajitar.security.attempt.refresh-window-seconds",
            "sajitar.security.attempt.trust-forwarded-for",
            "sajitar.mail.host",
            "sajitar.mail.port",
            "sajitar.mail.from",
            "sajitar.mail.username",
            "sajitar.mail.password",
            "sajitar.mail.starttls",
            "sajitar.mail.connection-timeout",
            "sajitar.mail.timeout",
            "sajitar.mail.write-timeout" };

}
