package com.sajitar.backend.application;

import java.util.LinkedHashMap;

import lombok.experimental.UtilityClass;

@UtilityClass
class ConfirmationCodeLayout {

    static final String RESOURCE = "/mail/confirmation-code.html";

    private static final int HOUSES = 6;

    static String render(
            final String lang,
            final String title,
            final String preheader,
            final String heading,
            final String lead,
            final String code,
            final String hint,
            final String footer) {
        final var markers = new LinkedHashMap<String, String>();
        markers.put("lang", lang == null || lang.isBlank() ? "en" : lang);
        markers.put("title", title);
        markers.put("preheader", preheader);
        markers.put("heading", heading);
        markers.put("lead", lead);
        markers.put("hint", hint);
        markers.put("footer", footer);
        final var text = code == null ? "" : code;
        for (var index = 0; index < HOUSES; index++) {
            markers.put("d" + (index + 1), index < text.length() ? String.valueOf(text.charAt(index)) : "");
        }
        return MailLayout.render(RESOURCE, markers);
    }

}
