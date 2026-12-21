package com.sajitar.backend.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("MailLayout")
class MailLayoutTest {

    @Test
    @DisplayName("Troca marcadores e escapa o texto")
    void replacesMarkersAndEscapesText() {
        final var rendered = MailLayout.apply("{{a}} {{b}} {{a}}", Map.of("a", "x < y & \"z\"", "b", "ok$"));

        assertThat(rendered).isEqualTo("x &lt; y &amp; &quot;z&quot; ok$ x &lt; y &amp; &quot;z&quot;");
    }

    @Test
    @DisplayName("Valor nulo vira vazio e marcador desconhecido permanece")
    void nullValueBecomesEmptyAndUnknownMarkerStays() {
        final var markers = new HashMap<String, String>();
        markers.put("a", null);

        assertThat(MailLayout.apply("{{a}}-{{z}}", markers)).isEqualTo("-{{z}}");
        assertThat(MailLayout.apply("sem marcador", Map.of())).isEqualTo("sem marcador");
        assertThat(MailLayout.apply("sem marcador {{", Map.of())).isEqualTo("sem marcador {{");
        assertThat(MailLayout.apply("", Map.of())).isEmpty();
    }

    @Test
    @DisplayName("Instante do assunto é dia, hora, minuto e segundo em UTC")
    void formatsSubjectInstantInUtc() {
        assertThat(MailLayout.subjectWhen(Instant.parse("2026-09-20T21:28:03Z")))
                .isEqualTo("2026-09-20 21:28:03 UTC");
    }

    @Test
    @DisplayName("Recurso ausente lança IllegalStateException")
    void missingTemplateThrows() {
        final var thrown = catchThrowable(() -> MailLayout.render("/mail/absent.html", Map.of()));

        assertThat(thrown).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("missing");
    }

    @Test
    @DisplayName("Falha de leitura lança IllegalStateException")
    void unreadableTemplateThrows() {
        final var stream = new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("boom");
            }
        };

        final var thrown = catchThrowable(() -> MailLayout.read("/mail/confirmation-code.html", stream));

        assertThat(thrown).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("unreadable")
                .hasCauseInstanceOf(IOException.class);
    }

}
