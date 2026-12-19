package com.sajitar.backend.configuration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

import javax.sql.DataSource;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.env.EnumerablePropertySource;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.data.redis.connection.RedisConnectionFactory;

@DisplayName("ProductionEnvironmentPostProcessor")
class ProductionBootValidationTest {

    private static final String EXAMPLE_SECRET = "01234567890123456789012345678901";

    private static final Map<String, String> VALID = validMap();

    @Test
    @DisplayName("A classe é pública, o construtor é público e a ordem vem depois do config data")
    void exposesPublicProcessorAfterConfigData() throws NoSuchMethodException {
        assertThat(Modifier.isPublic(ProductionEnvironmentPostProcessor.class.getModifiers())).isTrue();
        assertThat(Modifier.isPublic(
                ProductionEnvironmentPostProcessor.class.getConstructor().getModifiers())).isTrue();
        assertThat(new ProductionEnvironmentPostProcessor().getOrder())
                .isEqualTo(ConfigDataEnvironmentPostProcessor.ORDER + 1);
    }

    @Test
    @DisplayName("O arquivo de imports registra o processor")
    void importsFileRegistersProcessor() throws Exception {
        final var resource = new ClassPathResource(
                "META-INF/spring/org.springframework.boot.EnvironmentPostProcessor.imports");

        assertThat(resource.getContentAsString(StandardCharsets.UTF_8))
                .contains(ProductionEnvironmentPostProcessor.class.getName());
    }

    @Test
    @DisplayName("PRODUCTION não cria schemaBefore nem schemaAfter")
    void productionDoesNotCreateSchemaBeans() {
        new ApplicationContextRunner()
                .withUserConfiguration(
                        SchemaBeforeConfiguration.class,
                        SchemaAfterConfiguration.class,
                        SchemaDdlConfiguration.class)
                .withInitializer(context -> context.getEnvironment().setActiveProfiles("PRODUCTION"))
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).doesNotHaveBean("schemaBefore");
                    assertThat(context).doesNotHaveBean("schemaAfter");
                    assertThat(context).doesNotHaveBean(SchemaProperties.class);
                });
    }

    @Test
    @DisplayName("Aceita PRODUCTION exclusivo")
    void acceptsExclusiveProduction() {
        final var environment = production();
        environment.setProperty("spring.data.redis.ssl.verify-hostname", " ");
        environment.setProperty("spring.jpa.properties.hibernate.hbm2ddl.auto", " ");
        environment.getPropertySources().addLast(new PropertySource<Object>("opaque") {
            @Override
            public Object getProperty(final String name) {
                return null;
            }
        });
        environment.getPropertySources().addLast(new EnumerablePropertySource<Object>("nulls") {
            @Override
            public String[] getPropertyNames() {
                return new String[] {
                        "logging.level.org.hibernate.orm.jdbc.bind",
                        "spring.data.redis.ssl.disable-peer-verification",
                        "hibernate.hbm2ddl.auto",
                        "mail.debug" };
            }

            @Override
            public Object getProperty(final String name) {
                return null;
            }
        });

        boot(environment);
    }

    @Test
    @DisplayName("Aceita PRODUCTION repetido e propriedades opcionais fechadas")
    void acceptsDuplicateProductionAndClosedOptionals() {
        final var values = new LinkedHashMap<>(VALID);
        values.put("SPRING_PROFILES_ACTIVE", "PRODUCTION,PRODUCTION");
        values.put("spring.jpa.properties.hibernate.hbm2ddl.auto", "validate");
        values.put("spring.jpa.properties.jakarta.persistence.schema-generation.database.action", "none");
        values.put("spring.jpa.properties.jakarta.persistence.schema-generation.scripts.action", "none");
        values.put("spring.jpa.properties.hibernate.hbm2ddl.import_files", " ");
        values.put("sajitar.schema.before", " ");
        values.put("sajitar.schema.after", " ");
        values.put("spring.sql.init.schema-locations", " ");
        values.put("spring.sql.init.data-locations", " ");
        values.put("spring.data.redis.ssl.verify-hostname", "TRUE");
        values.put("spring.jpa.generate-ddl", "false");
        values.put("hibernate.hbm2ddl.auto", "validate");
        values.put("hibernate.hbm2ddl_auto", "validate");
        values.put("spring.jpa.schema-generation.database.action", "none");
        values.put("hibernate.schema_generation.database_action", "none");
        values.put("jakarta.persistence.schema-generation.scripts.action", "none");
        values.put("javax.persistence.schema-generation.scripts_action", "none");
        values.put("custom.hbm2ddl.auto", "create");
        values.put("mail.smtp.ssl.checkserveridentity", "true");
        values.put("mail.smtp.ssl.trust", "smtp.internal");
        values.put("mail.smtp.ssl.enable", "false");
        values.put("mail.smtp.auth", "true");
        values.put("mail.smtp.starttls.required", "true");
        values.put("mail.debug", "false");
        values.put("spring.mail.properties.mail.debug", "false");
        values.put("logging.level.", "DEBUG");
        values.put("LOGGING_LEVEL_", "DEBUG");
        values.put("logging.level.org.example", "DEBUG");
        values.put("logging.level.org.hibernate.orm.jdbc.bind", "INFO");
        values.put("spring.data.redis.ssl.disable-peer-verification", " ");
        values.put("spring.data.redis.ssl.disablepeerverification", "false");
        values.put("spring.data.redis.ssl.verify-peer", "true");
        values.put("sajitar.security.attempt.trust-forwarded-for", "true");
        values.put("sajitar.mail.port", "65535");
        values.put("spring.data.redis.port", "65535");
        values.put("spring.datasource.url",
                "jdbc:postgresql://db.internal:5432/sajitar?ssl=true&orphan&sslmode=verify-full");

        boot(environment(values, "PRODUCTION", "PRODUCTION"));
    }

    @ParameterizedTest
    @ValueSource(strings = { "LOCAL", "DOCKER", "DEMO", "LOCAL-TEST", "CI", "DOCKER-TEST" })
    @DisplayName("Aceita um perfil do conjunto sem validar propriedade produtiva")
    void acceptsClosedProfileWithoutProductionRules(final String profile) {
        final var environment = new MockEnvironment().withProperty("SPRING_PROFILES_ACTIVE", profile);
        environment.setProperty("spring.jpa.hibernate.ddl-auto", "create");
        environment.setActiveProfiles(profile);

        boot(environment);
    }

    @Test
    @DisplayName("Aceita include de perfis não produtivos")
    void acceptsNonProductionInclude() {
        final var environment = new MockEnvironment()
                .withProperty("SPRING_PROFILES_ACTIVE", " LOCAL , DOCKER ");
        environment.setActiveProfiles("DOCKER", "LOCAL");

        boot(environment);
    }

    @Test
    @DisplayName("Aceita sobreposição que mantém validate")
    void acceptsOverridingValidSource() {
        final var low = new LinkedHashMap<String, Object>(VALID);
        low.put("spring.jpa.hibernate.ddl-auto", "create");
        final var environment = isolated();
        environment.getPropertySources().addFirst(new MapPropertySource("high", mapOf(
                "spring.jpa.hibernate.ddl-auto", "validate")));
        environment.getPropertySources().addLast(new MapPropertySource("low", low));
        environment.setActiveProfiles("PRODUCTION");

        boot(environment);
    }

    @Test
    @DisplayName("Rejeita sobreposição que troca validate")
    void rejectsOverridingInvalidSource() {
        final var environment = isolated();
        environment.getPropertySources().addFirst(new MapPropertySource("high", mapOf(
                "spring.jpa.hibernate.ddl-auto", "create")));
        environment.getPropertySources().addLast(new MapPropertySource("low", new LinkedHashMap<String, Object>(VALID)));
        environment.setActiveProfiles("PRODUCTION");

        assertFailure(environment, "spring.jpa.hibernate.ddl-auto");
    }

    @ParameterizedTest
    @MethodSource("profileFailures")
    @DisplayName("Rejeita conjunto de perfis inválido")
    void rejectsInvalidProfiles(final String process, final String[] active) {
        final var environment = production();
        environment.setProperty(ProductionEnvironmentPostProcessor.PROFILE_PROPERTY, process);
        environment.setActiveProfiles(active);

        assertFailure(environment, ProductionEnvironmentPostProcessor.PROFILE_PROPERTY);
    }

    @ParameterizedTest
    @MethodSource("missingProperties")
    @DisplayName("Rejeita propriedade obrigatória ausente")
    void rejectsMissingProperty(final String name) {
        assertFailure(productionWithout(name), name);
    }

    @ParameterizedTest
    @MethodSource("invalidProperties")
    @DisplayName("Rejeita propriedade produtiva inválida")
    void rejectsInvalidProperty(final String name, final String value) {
        final var thrown = catchThrowable(() -> boot(productionWith(name, value)));

        assertThat(thrown).isInstanceOf(IllegalStateException.class)
                .hasMessage("Invalid production property: " + name);
        assertThat(thrown.getMessage()).doesNotContain(EXAMPLE_SECRET).doesNotContain(value);
    }

    @Test
    @DisplayName("Rejeita placeholder que permanece no valor")
    void rejectsUnresolvedPlaceholderLeftInTheValue() {
        final var environment = productionWith("sajitar.security.jwt.secret", "${SAJITAR_SECURITY_JWT_SECRET}");
        environment.setIgnoreUnresolvableNestedPlaceholders(true);

        assertFailure(environment, "sajitar.security.jwt.secret");
    }

    @Test
    @DisplayName("Rejeita placeholder cru em ddl e no Redis")
    void rejectsUnresolvedOptionalPlaceholder() {
        final var ddl = productionWith("spring.jpa.properties.hibernate.hbm2ddl.auto", "${HBM}");
        ddl.setIgnoreUnresolvableNestedPlaceholders(true);
        assertFailure(ddl, "spring.jpa.properties.hibernate.hbm2ddl.auto");

        final var redis = productionWith("spring.data.redis.ssl.verify-hostname", "${VERIFY}");
        redis.setIgnoreUnresolvableNestedPlaceholders(true);
        assertFailure(redis, "spring.data.redis.ssl.verify-hostname");
    }

    @Test
    @DisplayName("Rejeita chave só de espaços sem repetir o valor")
    void rejectsWhitespaceSecret() {
        final var secret = " ".repeat(32);

        final var thrown = catchThrowable(() -> boot(productionWith("sajitar.security.jwt.secret", secret)));

        assertThat(thrown).isInstanceOf(IllegalStateException.class)
                .hasMessage("Invalid production property: sajitar.security.jwt.secret");
    }

    @Test
    @DisplayName("Falha de PRODUCTION não cria bean de conexão")
    void failureDoesNotCreateConnectionBeans() {
        final var created = new AtomicBoolean(false);
        new ApplicationContextRunner()
                .withPropertyValues(validPairs())
                .withInitializer(context -> {
                    final var environment = context.getEnvironment();
                    environment.getPropertySources().remove("systemProperties");
                    environment.getPropertySources().remove("systemEnvironment");
                    environment.getPropertySources().addFirst(new MapPropertySource("broken", mapOf(
                            "spring.datasource.url", "jdbc:postgresql://db.internal:5432/sajitar")));
                    environment.setActiveProfiles("PRODUCTION");
                    new ProductionEnvironmentPostProcessor()
                            .postProcessEnvironment(environment, new SpringApplication());
                })
                .withBean(DataSource.class, () -> mark(created, org.mockito.Mockito.mock(DataSource.class)))
                .withBean(RedisConnectionFactory.class,
                        () -> mark(created, org.mockito.Mockito.mock(RedisConnectionFactory.class)))
                .withBean(JavaMailSender.class, () -> mark(created, org.mockito.Mockito.mock(JavaMailSender.class)))
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .isInstanceOf(IllegalStateException.class)
                            .hasMessage("Invalid production property: spring.datasource.url");
                    assertThat(created).isFalse();
                });
    }

    private static Stream<Arguments> profileFailures() {
        return Stream.of(
                Arguments.of(" ", new String[] { "LOCAL" }),
                Arguments.of("PRODUCTION,", new String[] { "PRODUCTION" }),
                Arguments.of("production", new String[] { "production" }),
                Arguments.of("LOCAL,QA", new String[] { "LOCAL" }),
                Arguments.of("LOCAL", new String[0]),
                Arguments.of("LOCAL", new String[] { "QA" }),
                Arguments.of("PRODUCTION,LOCAL", new String[] { "PRODUCTION" }),
                Arguments.of("LOCAL,PRODUCTION", new String[] { "PRODUCTION" }),
                Arguments.of("PRODUCTION", new String[] { "PRODUCTION", "LOCAL" }),
                Arguments.of("PRODUCTION", new String[] { "LOCAL", "PRODUCTION" }),
                Arguments.of("LOCAL", new String[] { "PRODUCTION" }));
    }

    private static Stream<String> missingProperties() {
        return Stream.of(
                "SPRING_PROFILES_ACTIVE",
                "sajitar.schema.ddl-auto",
                "spring.jpa.hibernate.ddl-auto",
                "spring.sql.init.mode",
                "springdoc.api-docs.enabled",
                "springdoc.swagger-ui.enabled",
                "management.endpoints.web.exposure.include",
                "management.endpoint.health.show-details",
                "management.endpoint.health.show-components",
                "spring.jmx.enabled",
                "management.endpoints.jmx.exposure.exclude",
                "spring.jpa.show-sql",
                "spring.data.redis.ssl.enabled",
                "spring.datasource.url",
                "spring.datasource.username",
                "spring.datasource.password",
                "spring.data.redis.host",
                "spring.data.redis.port",
                "spring.data.redis.username",
                "spring.data.redis.password",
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
                "sajitar.mail.write-timeout");
    }

    private static Stream<Arguments> invalidProperties() {
        return Stream.of(
                Arguments.of("sajitar.schema.ddl-auto", "create"),
                Arguments.of("spring.jpa.hibernate.ddl-auto", "update"),
                Arguments.of("spring.jpa.properties.hibernate.hbm2ddl.auto", "create"),
                Arguments.of("spring.jpa.properties.hibernate.hbm2ddl.auto", "${HBM}"),
                Arguments.of("spring.jpa.properties.jakarta.persistence.schema-generation.database.action", "create"),
                Arguments.of("spring.jpa.properties.jakarta.persistence.schema-generation.scripts.action", "drop"),
                Arguments.of("spring.jpa.properties.hibernate.hbm2ddl.import_files", "util/columns.sql"),
                Arguments.of("sajitar.schema.before", "util/functions.sql"),
                Arguments.of("sajitar.schema.after", "util/indexes.sql"),
                Arguments.of("spring.sql.init.mode", "always"),
                Arguments.of("spring.sql.init.schema-locations", "classpath:schema.sql"),
                Arguments.of("spring.sql.init.data-locations", "classpath:data.sql"),
                Arguments.of("springdoc.api-docs.enabled", "true"),
                Arguments.of("springdoc.swagger-ui.enabled", "true"),
                Arguments.of("management.endpoints.web.exposure.include", "health,info"),
                Arguments.of("management.endpoint.health.show-details", "always"),
                Arguments.of("management.endpoint.health.show-components", "always"),
                Arguments.of("spring.jmx.enabled", "true"),
                Arguments.of("management.endpoints.jmx.exposure.exclude", "health"),
                Arguments.of("spring.jpa.show-sql", "true"),
                Arguments.of("spring.data.redis.ssl.enabled", "false"),
                Arguments.of("spring.data.redis.ssl.verify-hostname", "false"),
                Arguments.of("spring.data.redis.ssl.verify-hostname", "${VERIFY}"),
                Arguments.of("spring.jpa.generate-ddl", "true"),
                Arguments.of("hibernate.hbm2ddl.auto", "create"),
                Arguments.of("hibernate.hbm2ddl_auto", "update"),
                Arguments.of("javax.persistence.schema-generation.database.action", "create"),
                Arguments.of("hibernate.schema_generation.database_action", "create"),
                Arguments.of("jakarta.persistence.schema-generation.scripts.action", "drop"),
                Arguments.of("javax.persistence.schema-generation.scripts_action", "drop"),
                Arguments.of("hibernate.hbm2ddl.create_namespaces", "true"),
                Arguments.of("spring.data.redis.ssl.disable-peer-verification", "true"),
                Arguments.of("spring.data.redis.ssl.disablepeerverification", "TRUE"),
                Arguments.of("spring.data.redis.ssl.disable_peer_verification", "true"),
                Arguments.of("spring.data.redis.ssl.verify-peer", "false"),
                Arguments.of("spring.data.redis.ssl.verifypeer", "false"),
                Arguments.of("spring.data.redis.ssl.verify_peer", "FALSE"),
                Arguments.of("logging.level.org.hibernate.orm.jdbc.bind", "DEBUG"),
                Arguments.of("logging.level.org.hibernate.type.descriptor.sql", "TRACE"),
                Arguments.of("logging.level.org.hibernate.type.descriptor.jdbc", "ALL"),
                Arguments.of("logging.level.org.springframework.jdbc.core.StatementCreatorUtils", "DEBUG"),
                Arguments.of("logging.level.jakarta.mail", "DEBUG"),
                Arguments.of("logging.level.com.sun.mail", "TRACE"),
                Arguments.of("logging.level.org.eclipse.angus.mail", "ALL"),
                Arguments.of("logging.level.org.springframework.mail", "DEBUG"),
                Arguments.of("logging.level.org.springframework.security.web.authentication", "DEBUG"),
                Arguments.of("logging.level.org.springframework.security.authentication", "TRACE"),
                Arguments.of("logging.level.org.springframework.web.filter.CommonsRequestLoggingFilter", "ALL"),
                Arguments.of("logging.level.org.springframework.web.servlet.mvc.method.annotation.RequestResponseBodyMethodProcessor", "DEBUG"),
                Arguments.of("logging.level.org.springframework.web.servlet.mvc.method.annotation.AbstractMessageConverterMethodArgumentResolver", "DEBUG"),
                Arguments.of("logging.level.org.hibernate", "DEBUG"),
                Arguments.of("LOGGING_LEVEL_ORG_HIBERNATE_ORM_JDBC_BIND", "TRACE"),
                Arguments.of("mail.debug", "true"),
                Arguments.of("spring.mail.properties.mail.debug", "TRUE"),
                Arguments.of("mail.smtp.ssl.checkserveridentity", "false"),
                Arguments.of("spring.mail.properties.mail.smtp.ssl.trust", "*"),
                Arguments.of("mail.smtp.ssl.enable", "true"),
                Arguments.of("mail.smtp.auth", "false"),
                Arguments.of("mail.smtp.starttls.required", "false"),
                Arguments.of("spring.datasource.url", "jdbc:postgresql://db.internal:5432/sajitar"),
                Arguments.of("spring.datasource.url", "jdbc:postgresql://db.internal:5432/sajitar?"),
                Arguments.of("spring.datasource.url", "jdbc:postgresql://db.internal:5432/sajitar?ssl=true"),
                Arguments.of("spring.datasource.url", "jdbc:postgresql://db.internal:5432/sajitar?sslmode=require"),
                Arguments.of("spring.datasource.url",
                        "jdbc:postgresql://db.internal:5432/sajitar?sslmode=verify-full&sslmode=require"),
                Arguments.of("sajitar.security.jwt.secret", EXAMPLE_SECRET),
                Arguments.of("sajitar.security.jwt.secret", "short-secret"),
                Arguments.of("sajitar.security.jwt.secret", "${SAJITAR_SECURITY_JWT_SECRET}"),
                Arguments.of("sajitar.security.jwt.expiration-seconds", "0"),
                Arguments.of("sajitar.security.jwt.expiration-seconds", "nope"),
                Arguments.of("sajitar.security.jwt.refresh-expiration-seconds", "60"),
                Arguments.of("sajitar.security.jwt.session-max-seconds", "120"),
                Arguments.of("sajitar.security.jwt.max-sessions-per-profile", "0"),
                Arguments.of("sajitar.security.jwt.refresh-grace-seconds", "-1"),
                Arguments.of("sajitar.security.jwt.issuer", "sajitar-backend"),
                Arguments.of("sajitar.security.jwt.audience", "sajitar-frontend"),
                Arguments.of("sajitar.security.attempt.credentials-max", "0"),
                Arguments.of("sajitar.security.attempt.credentials-window-seconds", "-1"),
                Arguments.of("sajitar.security.attempt.refresh-max", "0"),
                Arguments.of("sajitar.security.attempt.refresh-window-seconds", "0"),
                Arguments.of("sajitar.security.attempt.trust-forwarded-for", "yes"),
                Arguments.of("spring.datasource.username", "postgres"),
                Arguments.of("spring.datasource.username", "sajitar_ci"),
                Arguments.of("spring.datasource.password", "123456"),
                Arguments.of("spring.datasource.password", "sajitar_ci"),
                Arguments.of("spring.data.redis.username", "sajitar"),
                Arguments.of("spring.data.redis.password", "sajitar_dev"),
                Arguments.of("spring.data.redis.port", "65536"),
                Arguments.of("sajitar.mail.host", "localhost"),
                Arguments.of("sajitar.mail.host", "10.0.0.35"),
                Arguments.of("sajitar.mail.host", "127.0.0.1"),
                Arguments.of("sajitar.mail.port", "65536"),
                Arguments.of("sajitar.mail.starttls", "false"),
                Arguments.of("sajitar.mail.connection-timeout", "0"),
                Arguments.of("sajitar.mail.timeout", "-5"),
                Arguments.of("sajitar.mail.write-timeout", "0"));
    }

    private static Map<String, String> validMap() {
        final var values = new LinkedHashMap<String, String>();
        values.put("SPRING_PROFILES_ACTIVE", "PRODUCTION");
        values.put("sajitar.schema.ddl-auto", "validate");
        values.put("spring.jpa.hibernate.ddl-auto", "validate");
        values.put("spring.sql.init.mode", "never");
        values.put("springdoc.api-docs.enabled", "false");
        values.put("springdoc.swagger-ui.enabled", "false");
        values.put("management.endpoints.web.exposure.include", "health");
        values.put("management.endpoint.health.show-details", "never");
        values.put("management.endpoint.health.show-components", "never");
        values.put("spring.jmx.enabled", "false");
        values.put("management.endpoints.jmx.exposure.exclude", "*");
        values.put("spring.jpa.show-sql", "false");
        values.put("spring.data.redis.ssl.enabled", "true");
        values.put("spring.datasource.url", "jdbc:postgresql://db.internal:5432/sajitar?sslmode=verify-full");
        values.put("spring.datasource.username", "app");
        values.put("spring.datasource.password", "db-secret");
        values.put("spring.data.redis.host", "redis.internal");
        values.put("spring.data.redis.port", "6379");
        values.put("spring.data.redis.username", "app");
        values.put("spring.data.redis.password", "redis-secret");
        values.put("sajitar.security.jwt.secret", "prod-secret-must-be-32-bytes-min");
        values.put("sajitar.security.jwt.expiration-seconds", "60");
        values.put("sajitar.security.jwt.refresh-expiration-seconds", "120");
        values.put("sajitar.security.jwt.session-max-seconds", "180");
        values.put("sajitar.security.jwt.max-sessions-per-profile", "2");
        values.put("sajitar.security.jwt.refresh-grace-seconds", "0");
        values.put("sajitar.security.jwt.issuer", "sajitar-prod");
        values.put("sajitar.security.jwt.audience", "sajitar-clients");
        values.put("sajitar.security.attempt.credentials-max", "5");
        values.put("sajitar.security.attempt.credentials-window-seconds", "60");
        values.put("sajitar.security.attempt.refresh-max", "5");
        values.put("sajitar.security.attempt.refresh-window-seconds", "60");
        values.put("sajitar.security.attempt.trust-forwarded-for", "false");
        values.put("sajitar.mail.host", "smtp.internal");
        values.put("sajitar.mail.port", "587");
        values.put("sajitar.mail.from", "noreply@smtp.internal");
        values.put("sajitar.mail.username", "smtp-user");
        values.put("sajitar.mail.password", "smtp-secret");
        values.put("sajitar.mail.starttls", "true");
        values.put("sajitar.mail.connection-timeout", "5000");
        values.put("sajitar.mail.timeout", "3000");
        values.put("sajitar.mail.write-timeout", "5000");
        return Map.copyOf(values);
    }

    private static String[] validPairs() {
        return VALID.entrySet().stream()
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .toArray(String[]::new);
    }

    private static MockEnvironment production() {
        return environment(VALID, "PRODUCTION");
    }

    private static MockEnvironment productionWith(final String name, final String value) {
        final var values = new LinkedHashMap<>(VALID);
        values.put(name, value);
        return environment(values, "PRODUCTION");
    }

    private static MockEnvironment productionWithout(final String name) {
        final var values = new LinkedHashMap<>(VALID);
        values.remove(name);
        return environment(values, "PRODUCTION");
    }

    private static MockEnvironment environment(final Map<String, String> values, final String... active) {
        final var environment = new MockEnvironment();
        values.forEach(environment::setProperty);
        environment.setActiveProfiles(active);
        return environment;
    }

    private static org.springframework.core.env.StandardEnvironment isolated() {
        final var environment = new org.springframework.core.env.StandardEnvironment();
        environment.getPropertySources().remove("systemProperties");
        environment.getPropertySources().remove("systemEnvironment");
        return environment;
    }

    private static void boot(final org.springframework.core.env.ConfigurableEnvironment environment) {
        new ProductionEnvironmentPostProcessor().postProcessEnvironment(environment, new SpringApplication());
    }

    private static void assertFailure(
            final org.springframework.core.env.ConfigurableEnvironment environment, final String name) {
        final var thrown = catchThrowable(() -> boot(environment));

        assertThat(thrown).isInstanceOf(IllegalStateException.class)
                .hasMessage("Invalid production property: " + name);
        assertThat(thrown.getMessage()).doesNotContain(EXAMPLE_SECRET);
    }

    private static Map<String, Object> mapOf(final String key, final String value) {
        final var values = new LinkedHashMap<String, Object>();
        values.put(key, value);
        return values;
    }

    private static <T> T mark(final AtomicBoolean created, final T bean) {
        created.set(true);
        return bean;
    }

}
