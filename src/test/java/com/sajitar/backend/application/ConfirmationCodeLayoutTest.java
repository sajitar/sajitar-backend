package com.sajitar.backend.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Locale;
import java.util.regex.Pattern;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ConfirmationCodeLayout")
class ConfirmationCodeLayoutTest {

    @Test
    @DisplayName("Preenche o layout de código de confirmação e coloca cada caractere numa casa")
    void rendersConfirmationCodeFromClasspath() {
        final var html = ConfirmationCodeLayout.render(
                "pt",
                "Title",
                "preheader 123456",
                "Heading",
                "Lead 123456",
                "123456",
                "Hint",
                "Footer");

        assertThat(html).contains("<!DOCTYPE html");
        assertThat(html).contains("lang=\"pt\"");
        assertThat(html).contains("<title>Title</title>");
        assertThat(html).contains("preheader 123456");
        assertThat(html).contains("Heading");
        assertThat(html).contains("Lead 123456");
        assertThat(html).contains(
                "<strong>1</strong>",
                "<strong>2</strong>",
                "<strong>3</strong>",
                "<strong>4</strong>",
                "<strong>5</strong>",
                "<strong>6</strong>");
        assertThat(html).contains("Hint");
        assertThat(html).contains("Footer");
        assertThat(html).contains("</body>");
        assertThat(html).contains("name=\"color-scheme\" content=\"light\"");
        assertThat(html).contains("name=\"supported-color-schemes\" content=\"light\"");
        assertThat(html.split("width=\"14.556962%\"", -1)).hasSize(7);
        assertThat(html.split("border-radius:", -1)).hasSize(8);
        assertThat(html).doesNotContain("box-sizing");
        assertThat(html).doesNotContain("&nbsp;");
        assertThat(html).doesNotContain("#222226", "#343437", "#525255", "#2e2e32", "#a4a4a5", "Tema claro");
        assertThat(html).doesNotContain("{{");
        assertThat(html).doesNotContain("<strong></strong>");
        assertThat(mailpitNodes(html)).isEqualTo(55);
    }

    @Test
    @DisplayName("O cartão acompanha a tela até 440 px e as casas até 316 px")
    void keepsTheCardAndHousesWithinTheScreen() {
        final var html = ConfirmationCodeLayout.render(
                "pt",
                "Title",
                "preheader",
                "Heading",
                "Lead",
                "123456",
                "Hint",
                "Footer");

        assertThat(html).contains("name=\"viewport\" content=\"width=device-width, initial-scale=1\"");
        assertThat(html).contains("max-width:440px");
        assertThat(html).contains("max-width:316px");
        assertThat(html).contains("@media only screen and (max-width:480px)");
        assertThat(html).doesNotContain("box-sizing");
        assertThat(html.split("width=\"14.556962%\"", -1)).hasSize(7);
        assertThat(html.split("width=\"2.531646%\"", -1)).hasSize(6);
        assertThat(html.split("width=\"100%\"", -1)).hasSize(5);
    }

    @Test
    @DisplayName("Locale vazio cai no inglês; valores nulos deixam as casas vazias")
    void defaultsBlankLangAndNullCopy() {
        final var html = ConfirmationCodeLayout.render(null, null, null, null, null, null, null, null);

        assertThat(html).contains("lang=\"en\"");
        assertThat(html).contains("<title></title>");
        assertThat(html.split("<strong></strong>", -1)).hasSize(8);
        assertThat(html).doesNotContain("{{");
        assertThat(ConfirmationCodeLayout.render("  ", "t", "p", "h", "l", "123456", "i", "f")).contains("lang=\"en\"");
    }

    @Test
    @DisplayName("Escapa a copy e preenche só as casas dos caracteres presentes")
    void escapesCopyAndFillsExistingCharacters() {
        final var html = ConfirmationCodeLayout.render(
                "en",
                "Title",
                "a < b & c > \"d\"",
                "Heading",
                "Lead",
                "1<",
                "Hint",
                "Footer");

        assertThat(html).contains("a &lt; b &amp; c &gt; &quot;d&quot;");
        assertThat(html).contains("<strong>1</strong>");
        assertThat(html).contains("<strong>&lt;</strong>");
        assertThat(html.split("<strong></strong>", -1)).hasSize(5);
        assertThat(html.split("width=\"14.556962%\"", -1)).hasSize(7);
        assertThat(html).doesNotContain("&nbsp;");
        assertThat(html).doesNotContain("{{");
    }

    private static int mailpitNodes(final String html) {
        final var tags = Pattern.compile("<(/?)([a-zA-Z][a-zA-Z0-9]*)").matcher(html);
        var nodes = 0;
        var tables = 0;
        while (tags.find()) {
            if (!tags.group(1).isEmpty()) {
                continue;
            }
            final var name = tags.group(2).toLowerCase(Locale.ROOT);
            if ("html".equals(name) || "head".equals(name) || "meta".equals(name)) {
                continue;
            }
            nodes++;
            if ("table".equals(name)) {
                tables++;
            }
        }
        return nodes + tables;
    }

}
