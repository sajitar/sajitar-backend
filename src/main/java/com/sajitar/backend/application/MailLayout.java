package com.sajitar.backend.application;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import lombok.experimental.UtilityClass;

@UtilityClass
public class MailLayout {

    private static final DateTimeFormatter SUBJECT_WHEN = DateTimeFormatter
            .ofPattern("yyyy-MM-dd HH:mm:ss 'UTC'")
            .withZone(ZoneOffset.UTC);

    private static final Map<String, String> TEMPLATES = new ConcurrentHashMap<>();

    public static String subjectWhen(final Instant instant) {
        return SUBJECT_WHEN.format(instant);
    }

    public static String render(final String resource, final Map<String, String> markers) {
        return apply(TEMPLATES.computeIfAbsent(resource, MailLayout::load), markers);
    }

    static String apply(final String template, final Map<String, String> markers) {
        final var rendered = new StringBuilder(template.length());
        var cursor = 0;
        while (cursor < template.length()) {
            final var open = template.indexOf("{{", cursor);
            if (open < 0) {
                rendered.append(template, cursor, template.length());
                break;
            }
            final var close = template.indexOf("}}", open + 2);
            if (close < 0) {
                rendered.append(template, cursor, template.length());
                break;
            }
            rendered.append(template, cursor, open);
            final var key = template.substring(open + 2, close);
            if (markers.containsKey(key)) {
                rendered.append(escape(markers.get(key)));
            } else {
                rendered.append(template, open, close + 2);
            }
            cursor = close + 2;
        }
        return rendered.toString();
    }

    static String load(final String resource) {
        return read(resource, MailLayout.class.getResourceAsStream(resource));
    }

    static String read(final String resource, final InputStream stream) {
        if (stream == null) {
            throw new IllegalStateException(resource + " is missing");
        }
        try (stream) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (final IOException exception) {
            throw new IllegalStateException(resource + " is unreadable", exception);
        }
    }

    static String escape(final String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

}
