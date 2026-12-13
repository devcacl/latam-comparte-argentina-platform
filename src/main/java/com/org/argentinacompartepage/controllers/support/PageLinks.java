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
        Map<String, Object> values = new LinkedHashMap<>();
        new LinkedHashMap<>(filters).forEach((name, value) -> {
            if (value != null && !value.toString().isBlank()) {
                // Values go in as URI variables: unlike plain query values they are fully
                // encoded, so a literal "+" (C++, ana+news@mail.com) becomes %2B and is not
                // read back as a space.
                builder.queryParam(name, "{" + name + "}");
                values.put(name, value);
            }
        });
        String url = builder.encode().buildAndExpand(values).toUriString();
        return url + (url.contains("?") ? "&" : "?") + "page=";
    }
}
