package com.sajitar.backend.application;

import java.time.Instant;

import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;

import com.sajitar.backend.domain.model.mail.MailMessage;

import lombok.experimental.UtilityClass;

@UtilityClass
public class SessionsMail {

    private static final String SUBJECT_KEY = "mail.sessions.subject";

    private static final String PREHEADER_KEY = "mail.sessions.preheader";

    private static final String HEADING_KEY = "mail.sessions.heading";

    private static final String BODY_KEY = "mail.sessions.body";

    private static final String HINT_KEY = "mail.sessions.hint";

    private static final String FOOTER_KEY = "mail.sessions.footer";

    public static MailMessage compose(
            final MessageSource messageSource,
            final Instant sentAt,
            final String to,
            final String code,
            final int sessionsMaxAgeMinutes) {
        final var locale = LocaleContextHolder.getLocale();
        final var args = new Object[] { code };
        final var subject = messageSource.getMessage(
                SUBJECT_KEY,
                new Object[] { MailLayout.subjectWhen(sentAt) },
                locale);
        final var html = ConfirmationCodeLayout.render(
                locale.getLanguage(),
                subject,
                messageSource.getMessage(PREHEADER_KEY, args, locale),
                messageSource.getMessage(HEADING_KEY, null, locale),
                messageSource.getMessage(BODY_KEY, args, locale),
                code,
                messageSource.getMessage(HINT_KEY, new Object[] { sessionsMaxAgeMinutes }, locale),
                messageSource.getMessage(FOOTER_KEY, null, locale));
        return new MailMessage(to, subject, html);
    }

}
