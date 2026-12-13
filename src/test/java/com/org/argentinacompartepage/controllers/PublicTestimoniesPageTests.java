package com.org.argentinacompartepage.controllers;

import com.org.argentinacompartepage.entities.TestimonyEntity;
import com.org.argentinacompartepage.models.daos.TestimonyDao;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class PublicTestimoniesPageTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestimonyDao testimonyDao;

    @AfterEach
    void cleanUp() {
        testimonyDao.deleteAll();
    }

    @Test
    void showsActiveTestimoniesOnly() throws Exception {
        testimonyDao.save(testimony("Lucia Gomez", true));
        testimonyDao.save(testimony("Persona Oculta", false));

        mockMvc.perform(get("/testimonios"))
                .andExpect(status().isOk())
                .andExpect(view().name("testimonios/listado"))
                .andExpect(content().string(containsString("LUCIA GOMEZ")))
                .andExpect(content().string(not(containsString("PERSONA OCULTA"))));
    }

    @Test
    void showsAnEmptyStateWhenThereAreNoTestimonies() throws Exception {
        mockMvc.perform(get("/testimonios"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Muy pronto compartiremos nuevas historias")));
    }

    static TestimonyEntity testimony(String nombre, boolean activo) {
        TestimonyEntity testimony = new TestimonyEntity();
        testimony.setNombre(nombre);
        testimony.setEmail("persona@test.org");
        testimony.setFotoUrl("https://example.org/foto.jpg");
        testimony.setContenido("Mi historia con la fundacion");
        testimony.setActivo(activo);
        testimony.setDestacado(false);
        return testimony;
    }
}
