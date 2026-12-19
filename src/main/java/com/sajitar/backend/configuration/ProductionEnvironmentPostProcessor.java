package com.sajitar.backend.configuration;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.EnumerablePropertySource;
import org.springframework.util.PlaceholderResolutionException;

public class ProductionEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    static final int ORDER = ConfigDataEnvironmentPostProcessor.ORDER + 1;

    static final String PROFILE_PROPERTY = "SPRING_PROFILES_ACTIVE";

    private static final String PRODUCTION = "PRODUCTION";

    private static final Set<String> PROFILES = Set.of(
            PRODUCTION, "LOCAL", "DOCKER", "DEMO", "LOCAL-TEST", "CI", "DOCKER-TEST");

    private static final Set<String> EXAMPLE_SECRETS = Set.of("01234567890123456789012345678901");

    private static final Set<String> EXAMPLE_ISSUERS = Set.of("sajitar-backend");

    private static final Set<String> EXAMPLE_AUDIENCES = Set.of("sajitar-frontend");

    private static final Set<String> EXAMPLE_DB_USERS = Set.of("postgres", "sajitar_ci");

    private static final Set<String> EXAMPLE_DB_PASSWORDS = Set.of("123456", "sajitar_ci");

    private static final Set<String> EXAMPLE_REDIS_USERS = Set.of("sajitar");

    private static final Set<String> EXAMPLE_REDIS_PASSWORDS = Set.of("sajitar_dev");

    private static final Set<String> EXAMPLE_MAIL_HOSTS = Set.of("localhost", "10.0.0.35", "127.0.0.1");

    private static final List<String> SENSITIVE_LOGGERS = List.of(
            "org.hibernate.orm.jdbc.bind",
            "org.hibernate.type.descriptor.sql",
            "org.hibernate.type.descriptor.jdbc",
            "org.springframework.jdbc.core.StatementCreatorUtils",
            "jakarta.mail",
            "com.sun.mail",
            "org.eclipse.angus.mail",
            "org.springframework.mail",
            "org.springframework.security.web.authentication",
            "org.springframework.security.authentication",
            "org.springframework.web.filter.CommonsRequestLoggingFilter",
            "org.springframework.web.servlet.mvc.method.annotation.RequestResponseBodyMethodProcessor",
            "org.springframework.web.servlet.mvc.method.annotation.AbstractMessageConverterMethodArgumentResolver");

    private static final List<String> PEER_DISABLE_KEYS = List.of(
            "disable-peer-verification", "disablepeerverification", "disable_peer_verification");

    private static final List<String> VERIFY_PEER_KEYS = List.of(
            "verify-peer", "verifypeer", "verify_peer");

    @Override
    public int getOrder() {
        return ORDER;
    }

    @Override
    public void postProcessEnvironment(
            final ConfigurableEnvironment environment, final SpringApplication application) {
        validate(environment);
    }

    static void validate(final ConfigurableEnvironment environment) {
        final var process = names(read(environment, PROFILE_PROPERTY));
        final var effective = List.of(environment.getActiveProfiles());
        if (effective.isEmpty()) {
            throw failure(PROFILE_PROPERTY);
        }
        rejectUnknown(process);
        rejectUnknown(effective);
        if (containsProduction(process) || containsProduction(effective)) {
            if (!onlyProduction(process) || !onlyProduction(effective)) {
                throw failure(PROFILE_PROPERTY);
            }
            validateProduction(environment);
        }
    }

    private static void validateProduction(final ConfigurableEnvironment environment) {
        requireEquals(environment, "sajitar.schema.ddl-auto", "validate");
        requireEquals(environment, "spring.jpa.hibernate.ddl-auto", "validate");
        requireAbsentOrEquals(environment, "spring.jpa.properties.hibernate.hbm2ddl.auto", "validate");
        requireAbsentOrEquals(environment,
                "spring.jpa.properties.jakarta.persistence.schema-generation.database.action", "none");
        requireAbsentOrEquals(environment,
                "spring.jpa.properties.jakarta.persistence.schema-generation.scripts.action", "none");
        requireAbsentOrBlank(environment, "spring.jpa.properties.hibernate.hbm2ddl.import_files");
        requireAbsentOrBlank(environment, "sajitar.schema.before");
        requireAbsentOrBlank(environment, "sajitar.schema.after");
        requireEquals(environment, "spring.sql.init.mode", "never");
        requireAbsentOrBlank(environment, "spring.sql.init.schema-locations");
        requireAbsentOrBlank(environment, "spring.sql.init.data-locations");
        requireEquals(environment, "springdoc.api-docs.enabled", "false");
        requireEquals(environment, "springdoc.swagger-ui.enabled", "false");
        requireEquals(environment, "management.endpoints.web.exposure.include", "health");
        requireEquals(environment, "management.endpoint.health.show-details", "never");
        requireEquals(environment, "management.endpoint.health.show-components", "never");
        requireEquals(environment, "spring.jmx.enabled", "false");
        requireEquals(environment, "management.endpoints.jmx.exposure.exclude", "*");
        requireEquals(environment, "spring.jpa.show-sql", "false");
        requireEquals(environment, "spring.data.redis.ssl.enabled", "true");
        requireVerifyFull(environment);
        requireAbsentOrTrue(environment, "spring.data.redis.ssl.verify-hostname");
        rejectRedisPeerDisable(environment);
        rejectOtherSchemaProperties(environment);
        rejectGenerateDdl(environment);
        rejectSensitiveLogs(environment);
        rejectMailDebug(environment);
        rejectInsecureMail(environment);
        validateJwt(environment);
        validateAttempt(environment);
        validateDataSource(environment);
        validateRedis(environment);
        validateMail(environment);
    }

    private static List<String> names(final String raw) {
        if (raw == null || raw.isBlank()) {
            throw failure(PROFILE_PROPERTY);
        }
        final var parsed = new ArrayList<String>();
        for (final var part : raw.split(",", -1)) {
            final var name = part.strip();
            if (name.isEmpty()) {
                throw failure(PROFILE_PROPERTY);
            }
            parsed.add(name);
        }
        return List.copyOf(parsed);
    }

    private static void rejectUnknown(final List<String> profiles) {
        for (final var profile : profiles) {
            if (!PROFILES.contains(profile)) {
                throw failure(PROFILE_PROPERTY);
            }
        }
    }

    private static boolean containsProduction(final List<String> profiles) {
        for (final var profile : profiles) {
            if (PRODUCTION.equals(profile)) {
                return true;
            }
        }
        return false;
    }

    private static boolean onlyProduction(final List<String> profiles) {
        for (final var profile : profiles) {
            if (!PRODUCTION.equals(profile)) {
                return false;
            }
        }
        return true;
    }

    private static void requireEquals(
            final ConfigurableEnvironment environment, final String name, final String expected) {
        if (!expected.equals(required(environment, name).strip())) {
            throw failure(name);
        }
    }

    private static void requireAbsentOrEquals(
            final ConfigurableEnvironment environment, final String name, final String expected) {
        final var actual = read(environment, name);
        if (actual == null || actual.isBlank()) {
            return;
        }
        if (actual.contains("${") || !expected.equals(actual.strip())) {
            throw failure(name);
        }
    }

    private static void requireAbsentOrBlank(final ConfigurableEnvironment environment, final String name) {
        final var actual = read(environment, name);
        if (actual == null || actual.isBlank()) {
            return;
        }
        throw failure(name);
    }

    private static void requireAbsentOrTrue(final ConfigurableEnvironment environment, final String name) {
        final var actual = read(environment, name);
        if (actual == null || actual.isBlank()) {
            return;
        }
        if (actual.contains("${") || !"true".equalsIgnoreCase(actual.strip())) {
            throw failure(name);
        }
    }

    private static String required(final ConfigurableEnvironment environment, final String name) {
        final var actual = read(environment, name);
        if (actual == null || actual.isBlank() || actual.contains("${")) {
            throw failure(name);
        }
        return actual;
    }

    private static void requireVerifyFull(final ConfigurableEnvironment environment) {
        final var url = required(environment, "spring.datasource.url");
        final var query = query(url);
        if (query == null) {
            throw failure("spring.datasource.url");
        }
        var found = false;
        for (final var pair : query.split("&", -1)) {
            final var separator = pair.indexOf('=');
            if (separator < 0) {
                continue;
            }
            if (!"sslmode".equals(pair.substring(0, separator))) {
                continue;
            }
            if (!"verify-full".equals(pair.substring(separator + 1))) {
                throw failure("spring.datasource.url");
            }
            found = true;
        }
        if (!found) {
            throw failure("spring.datasource.url");
        }
    }

    private static String query(final String url) {
        final var index = url.indexOf('?');
        if (index < 0 || index == url.length() - 1) {
            return null;
        }
        return url.substring(index + 1);
    }

    private static void rejectRedisPeerDisable(final ConfigurableEnvironment environment) {
        for (final var name : propertyNames(environment)) {
            final var lower = name.toLowerCase(Locale.ROOT);
            if (!lower.contains("redis")) {
                continue;
            }
            final var value = read(environment, name);
            if (value == null || value.isBlank()) {
                continue;
            }
            if (containsAny(lower, PEER_DISABLE_KEYS) && truth(value)) {
                throw failure(name);
            }
            if (containsAny(lower, VERIFY_PEER_KEYS) && !truth(value)) {
                throw failure(name);
            }
        }
    }

    private static boolean containsAny(final String value, final List<String> keys) {
        for (final var key : keys) {
            if (value.contains(key)) {
                return true;
            }
        }
        return false;
    }

    private static boolean truth(final String value) {
        return "true".equalsIgnoreCase(value.strip());
    }

    private static void rejectOtherSchemaProperties(final ConfigurableEnvironment environment) {
        for (final var name : propertyNames(environment)) {
            final var lower = name.toLowerCase(Locale.ROOT);
            if (!schemaFamily(lower)) {
                continue;
            }
            final var value = read(environment, name);
            if (value == null || value.isBlank()) {
                continue;
            }
            if (allowedSchema(lower, value.strip())) {
                continue;
            }
            throw failure(name);
        }
    }

    private static boolean schemaFamily(final String lower) {
        final var marker = lower.contains("hbm2ddl")
                || lower.contains("schema-generation")
                || lower.contains("schema_generation");
        if (!marker) {
            return false;
        }
        return lower.contains("hibernate")
                || lower.contains("jpa")
                || lower.contains("jakarta.persistence")
                || lower.contains("javax.persistence");
    }

    private static boolean allowedSchema(final String lower, final String value) {
        if (lower.contains("hbm2ddl.auto") || lower.contains("hbm2ddl_auto")) {
            return "validate".equals(value);
        }
        if (lower.contains("database.action") || lower.contains("database_action")) {
            return "none".equals(value);
        }
        if (lower.contains("scripts.action") || lower.contains("scripts_action")) {
            return "none".equals(value);
        }
        return false;
    }

    private static void rejectGenerateDdl(final ConfigurableEnvironment environment) {
        final var value = read(environment, "spring.jpa.generate-ddl");
        if (value != null && "true".equalsIgnoreCase(value.strip())) {
            throw failure("spring.jpa.generate-ddl");
        }
    }

    private static void rejectSensitiveLogs(final ConfigurableEnvironment environment) {
        for (final var name : propertyNames(environment)) {
            final var logger = loggerName(name);
            if (logger == null) {
                continue;
            }
            final var level = read(environment, name);
            if (level == null || !verbose(level)) {
                continue;
            }
            if (coversSensitive(logger)) {
                throw failure(name);
            }
        }
    }

    private static String loggerName(final String name) {
        if (name.startsWith("logging.level.")) {
            final var logger = name.substring("logging.level.".length());
            if (logger.isEmpty()) {
                return null;
            }
            return logger;
        }
        if (name.startsWith("LOGGING_LEVEL_")) {
            final var raw = name.substring("LOGGING_LEVEL_".length());
            if (raw.isEmpty()) {
                return null;
            }
            return raw.toLowerCase(Locale.ROOT).replace('_', '.');
        }
        return null;
    }

    private static boolean verbose(final String level) {
        final var normalized = level.strip().toUpperCase(Locale.ROOT);
        return "DEBUG".equals(normalized) || "TRACE".equals(normalized) || "ALL".equals(normalized);
    }

    private static boolean coversSensitive(final String logger) {
        for (final var sensitive : SENSITIVE_LOGGERS) {
            if (sensitive.equals(logger) || sensitive.startsWith(logger + ".")) {
                return true;
            }
        }
        return false;
    }

    private static void rejectMailDebug(final ConfigurableEnvironment environment) {
        for (final var name : propertyNames(environment)) {
            final var lower = name.toLowerCase(Locale.ROOT);
            if (!"mail.debug".equals(lower) && !lower.endsWith(".mail.debug")) {
                continue;
            }
            final var value = read(environment, name);
            if (value != null && "true".equalsIgnoreCase(value.strip())) {
                throw failure(name);
            }
        }
    }

    private static void rejectInsecureMail(final ConfigurableEnvironment environment) {
        for (final var name : propertyNames(environment)) {
            final var lower = name.toLowerCase(Locale.ROOT);
            final var value = read(environment, name);
            if (value == null || value.isBlank()) {
                continue;
            }
            final var normalized = value.strip();
            if (matches(lower, "mail.smtp.ssl.checkserveridentity") && "false".equalsIgnoreCase(normalized)) {
                throw failure(name);
            }
            if (matches(lower, "mail.smtp.ssl.trust") && "*".equals(normalized)) {
                throw failure(name);
            }
            if (matches(lower, "mail.smtp.ssl.enable") && "true".equalsIgnoreCase(normalized)) {
                throw failure(name);
            }
            if (matches(lower, "mail.smtp.auth") && "false".equalsIgnoreCase(normalized)) {
                throw failure(name);
            }
            if (matches(lower, "mail.smtp.starttls.required") && "false".equalsIgnoreCase(normalized)) {
                throw failure(name);
            }
        }
    }

    private static boolean matches(final String lower, final String suffix) {
        return lower.equals(suffix) || lower.endsWith("." + suffix);
    }

    private static void validateJwt(final ConfigurableEnvironment environment) {
        final var secret = required(environment, "sajitar.security.jwt.secret");
        if (EXAMPLE_SECRETS.contains(secret.strip())
                || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw failure("sajitar.security.jwt.secret");
        }
        final var expiration = positive(environment, "sajitar.security.jwt.expiration-seconds");
        final var refresh = requiredInt(environment, "sajitar.security.jwt.refresh-expiration-seconds");
        if (refresh <= expiration) {
            throw failure("sajitar.security.jwt.refresh-expiration-seconds");
        }
        final var session = requiredInt(environment, "sajitar.security.jwt.session-max-seconds");
        if (session <= refresh) {
            throw failure("sajitar.security.jwt.session-max-seconds");
        }
        positive(environment, "sajitar.security.jwt.max-sessions-per-profile");
        final var grace = requiredInt(environment, "sajitar.security.jwt.refresh-grace-seconds");
        if (grace < 0) {
            throw failure("sajitar.security.jwt.refresh-grace-seconds");
        }
        rejectLiteral(environment, "sajitar.security.jwt.issuer", EXAMPLE_ISSUERS);
        rejectLiteral(environment, "sajitar.security.jwt.audience", EXAMPLE_AUDIENCES);
    }

    private static void validateAttempt(final ConfigurableEnvironment environment) {
        positive(environment, "sajitar.security.attempt.credentials-max");
        positive(environment, "sajitar.security.attempt.credentials-window-seconds");
        positive(environment, "sajitar.security.attempt.refresh-max");
        positive(environment, "sajitar.security.attempt.refresh-window-seconds");
        final var trust = required(environment, "sajitar.security.attempt.trust-forwarded-for");
        if (!"true".equalsIgnoreCase(trust) && !"false".equalsIgnoreCase(trust)) {
            throw failure("sajitar.security.attempt.trust-forwarded-for");
        }
    }

    private static void validateDataSource(final ConfigurableEnvironment environment) {
        rejectLiteral(environment, "spring.datasource.username", EXAMPLE_DB_USERS);
        rejectLiteral(environment, "spring.datasource.password", EXAMPLE_DB_PASSWORDS);
    }

    private static void validateRedis(final ConfigurableEnvironment environment) {
        required(environment, "spring.data.redis.host");
        final var port = positive(environment, "spring.data.redis.port");
        if (port > 65535) {
            throw failure("spring.data.redis.port");
        }
        rejectLiteral(environment, "spring.data.redis.username", EXAMPLE_REDIS_USERS);
        rejectLiteral(environment, "spring.data.redis.password", EXAMPLE_REDIS_PASSWORDS);
    }

    private static void validateMail(final ConfigurableEnvironment environment) {
        final var host = required(environment, "sajitar.mail.host");
        if (EXAMPLE_MAIL_HOSTS.contains(host.strip())) {
            throw failure("sajitar.mail.host");
        }
        final var port = positive(environment, "sajitar.mail.port");
        if (port > 65535) {
            throw failure("sajitar.mail.port");
        }
        required(environment, "sajitar.mail.from");
        required(environment, "sajitar.mail.username");
        required(environment, "sajitar.mail.password");
        requireEquals(environment, "sajitar.mail.starttls", "true");
        positive(environment, "sajitar.mail.connection-timeout");
        positive(environment, "sajitar.mail.timeout");
        positive(environment, "sajitar.mail.write-timeout");
    }

    private static void rejectLiteral(
            final ConfigurableEnvironment environment, final String name, final Set<String> literals) {
        if (literals.contains(required(environment, name).strip())) {
            throw failure(name);
        }
    }

    private static int positive(final ConfigurableEnvironment environment, final String name) {
        final var parsed = requiredInt(environment, name);
        if (parsed <= 0) {
            throw failure(name);
        }
        return parsed;
    }

    private static int requiredInt(final ConfigurableEnvironment environment, final String name) {
        try {
            return Integer.parseInt(required(environment, name).strip());
        } catch (final NumberFormatException _) {
            throw failure(name);
        }
    }

    private static String read(final ConfigurableEnvironment environment, final String name) {
        try {
            return environment.getProperty(name);
        } catch (final PlaceholderResolutionException _) {
            throw failure(name);
        }
    }

    private static List<String> propertyNames(final ConfigurableEnvironment environment) {
        final var names = new LinkedHashSet<String>();
        for (final var source : environment.getPropertySources()) {
            if (source instanceof final EnumerablePropertySource<?> enumerable) {
                for (final var name : enumerable.getPropertyNames()) {
                    names.add(name);
                }
            }
        }
        return List.copyOf(names);
    }

    private static IllegalStateException failure(final String name) {
        return new IllegalStateException("Invalid production property: " + name);
    }

}
