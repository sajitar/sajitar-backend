package com.sajitar.backend.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sajitar.mail")
public record ProductionMailProperties(
        String username,
        String password,
        boolean starttls,
        int connectionTimeout,
        int timeout,
        int writeTimeout) {

    public ProductionMailProperties {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("sajitar.mail.username must not be blank");
        }
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("sajitar.mail.password must not be blank");
        }
        if (!starttls) {
            throw new IllegalArgumentException("sajitar.mail.starttls must be true");
        }
        if (connectionTimeout <= 0) {
            throw new IllegalArgumentException("sajitar.mail.connection-timeout must be greater than 0");
        }
        if (timeout <= 0) {
            throw new IllegalArgumentException("sajitar.mail.timeout must be greater than 0");
        }
        if (writeTimeout <= 0) {
            throw new IllegalArgumentException("sajitar.mail.write-timeout must be greater than 0");
        }
    }

}
