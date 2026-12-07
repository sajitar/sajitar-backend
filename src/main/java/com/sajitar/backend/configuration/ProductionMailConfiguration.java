package com.sajitar.backend.configuration;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

@Configuration
@Profile("PRODUCTION")
@EnableConfigurationProperties({ MailProperties.class, ProductionMailProperties.class })
class ProductionMailConfiguration {

    @Bean
    JavaMailSender productionJavaMailSender(
            final MailProperties mail, final ProductionMailProperties production) {
        final var sender = new JavaMailSenderImpl();
        sender.setHost(mail.host());
        sender.setPort(mail.port());
        sender.setUsername(production.username());
        sender.setPassword(production.password());
        final var properties = sender.getJavaMailProperties();
        properties.put("mail.smtp.auth", "true");
        properties.put("mail.smtp.starttls.enable", "true");
        properties.put("mail.smtp.starttls.required", "true");
        properties.put("mail.smtp.ssl.enable", "false");
        properties.put("mail.smtp.ssl.checkserveridentity", "true");
        properties.put("mail.smtp.connectiontimeout", Integer.toString(production.connectionTimeout()));
        properties.put("mail.smtp.timeout", Integer.toString(production.timeout()));
        properties.put("mail.smtp.writetimeout", Integer.toString(production.writeTimeout()));
        return sender;
    }

}
