package com.org.argentinacompartepage.controllers.support;

import org.springframework.web.util.UriComponentsBuilder;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Builds the link prefix used by the pagination fragments, keeping the active filters.
 *
 * Example: {@code PageLinks.prefix("/noticias", Map.of("q", "taller"))} returns
 * {@code /noticias?q=taller&page=} and the template appends the page number.
 */
public final class PageLinks {

    private PageLinks() {
    }

    public static String prefix(String path, Map<String, ?> filters) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromPath(path);
        new LinkedHashMap<>(filters).forEach((name, value) -> {
            if (value != null && !value.toString().isBlank()) {
                builder.queryParam(name, value);
            }
        });
        String url = builder.encode().toUriString();
        return url + (url.contains("?") ? "&" : "?") + "page=";
    }
}
