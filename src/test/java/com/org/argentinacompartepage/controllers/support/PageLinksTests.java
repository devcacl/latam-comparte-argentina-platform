package com.org.argentinacompartepage.controllers.support;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PageLinksTests {

    @Test
    void keepsTheFiltersAndEndsWithThePageParameter() {
        Map<String, Object> filters = new LinkedHashMap<>();
        filters.put("q", "taller");
        filters.put("categoria", null);

        assertThat(PageLinks.prefix("/noticias", filters)).isEqualTo("/noticias?q=taller&page=");
    }

    @Test
    void encodesLiteralPlusSignsAndSpaces() {
        Map<String, Object> filters = new LinkedHashMap<>();
        filters.put("q", "C++ basico");
        filters.put("email", "ana+news@mail.com");

        assertThat(PageLinks.prefix("/admin/contactos", filters))
                .isEqualTo("/admin/contactos?q=C%2B%2B%20basico&email=ana%2Bnews%40mail.com&page=");
    }

    @Test
    void withoutFiltersStartsTheQueryWithThePage() {
        assertThat(PageLinks.prefix("/testimonios", Map.of())).isEqualTo("/testimonios?page=");
    }
}
