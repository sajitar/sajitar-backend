package com.sajitar.backend.configuration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.context.properties.ConfigurationProperties;

@DisplayName("ProductionMailProperties")
class ProductionMailPropertiesTest {

    @Test
    @DisplayName("Aceita autenticação, STARTTLS e timeouts positivos")
    void acceptsValidConfiguration() {
        final var properties = valid();

        assertThat(ProductionMailProperties.class.getAnnotation(ConfigurationProperties.class).prefix())
                .isEqualTo("sajitar.mail");
        assertThat(properties.username()).isEqualTo("smtp-user");
        assertThat(properties.password()).isEqualTo("smtp-secret");
        assertThat(properties.starttls()).isTrue();
        assertThat(properties.connectionTimeout()).isEqualTo(5000);
        assertThat(properties.timeout()).isEqualTo(3000);
        assertThat(properties.writeTimeout()).isEqualTo(5000);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "   " })
    @DisplayName("Rejeita usuário em branco")
    void rejectsBlankUsername(final String username) {
        final var thrown = catchThrowable(() -> new ProductionMailProperties(
                username, "smtp-secret", true, 5000, 3000, 5000));

        assertThat(thrown).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("username");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "   " })
    @DisplayName("Rejeita senha em branco")
    void rejectsBlankPassword(final String password) {
        final var thrown = catchThrowable(() -> new ProductionMailProperties(
                "smtp-user", password, true, 5000, 3000, 5000));

        assertThat(thrown).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("password");
    }

    @Test
    @DisplayName("Rejeita STARTTLS desligado")
    void rejectsStarttlsDisabled() {
        final var thrown = catchThrowable(() -> new ProductionMailProperties(
                "smtp-user", "smtp-secret", false, 5000, 3000, 5000));

        assertThat(thrown).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("starttls");
    }

    @ParameterizedTest
    @ValueSource(ints = { 0, -1 })
    @DisplayName("Rejeita connection-timeout não positivo")
    void rejectsConnectionTimeout(final int connectionTimeout) {
        final var thrown = catchThrowable(() -> new ProductionMailProperties(
                "smtp-user", "smtp-secret", true, connectionTimeout, 3000, 5000));

        assertThat(thrown).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("connection-timeout");
    }

    @ParameterizedTest
    @ValueSource(ints = { 0, -1 })
    @DisplayName("Rejeita timeout não positivo")
    void rejectsTimeout(final int timeout) {
        final var thrown = catchThrowable(() -> new ProductionMailProperties(
                "smtp-user", "smtp-secret", true, 5000, timeout, 5000));

        assertThat(thrown).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sajitar.mail.timeout");
    }

    @ParameterizedTest
    @ValueSource(ints = { 0, -1 })
    @DisplayName("Rejeita write-timeout não positivo")
    void rejectsWriteTimeout(final int writeTimeout) {
        final var thrown = catchThrowable(() -> new ProductionMailProperties(
                "smtp-user", "smtp-secret", true, 5000, 3000, writeTimeout));

        assertThat(thrown).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("write-timeout");
    }

    private static ProductionMailProperties valid() {
        return new ProductionMailProperties("smtp-user", "smtp-secret", true, 5000, 3000, 5000);
    }

}
