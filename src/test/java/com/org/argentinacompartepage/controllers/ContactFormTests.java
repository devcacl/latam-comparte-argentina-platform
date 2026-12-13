package com.org.argentinacompartepage.controllers;

import com.org.argentinacompartepage.entities.ContactRequestEntity;
import com.org.argentinacompartepage.entities.enums.ContactPurpose;
import com.org.argentinacompartepage.models.daos.ContactRequestDao;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class ContactFormTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ContactRequestDao contactRequestDao;

    @AfterEach
    void cleanUp() {
        contactRequestDao.deleteAll();
    }

    @Test
    void validRequestIsStoredAsUnreadAndRedirectsToConfirmation() throws Exception {
        mockMvc.perform(post("/contacto/enviar").with(csrf())
                        .param("nombre", "Ana Perez")
                        .param("correo", "ana@test.org")
                        .param("telefono", "+54 11 5555 5555")
                        .param("finalidad", "PROGRAMA_EDIFICA")
                        .param("mensaje", "Quiero sumarme")
                        // Fields a visitor must not control
                        .param("leido", "true")
                        .param("atendido", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/contacto/gracias"))
                .andExpect(flash().attribute("contactoEnviado", true));

        List<ContactRequestEntity> saved = contactRequestDao.findAll();
        assertThat(saved).hasSize(1);
        assertThat(saved.get(0).getLeido()).isFalse();
        assertThat(saved.get(0).getAtendido()).isFalse();
        assertThat(saved.get(0).getFinalidad()).isEqualTo(ContactPurpose.PROGRAMA_EDIFICA);
    }

    @Test
    void visitorCannotOverwriteAnExistingRequestById() throws Exception {
        ContactRequestEntity existing = new ContactRequestEntity();
        existing.setNombre("Original");
        existing.setCorreo("original@test.org");
        existing.setTelefono("123");
        existing.setFinalidad(ContactPurpose.SERVICIO);
        existing = contactRequestDao.save(existing);

        mockMvc.perform(post("/contacto/enviar").with(csrf())
                        .param("id", existing.getId().toString())
                        .param("nombre", "Atacante")
                        .param("correo", "x@test.org")
                        .param("telefono", "1")
                        .param("finalidad", "SERVICIO"))
                .andExpect(status().is3xxRedirection());

        assertThat(contactRequestDao.findById(existing.getId()).orElseThrow().getNombre()).isEqualTo("Original");
        assertThat(contactRequestDao.count()).isEqualTo(2);
    }

    @Test
    void invalidRequestShowsTheFormAgainWithSpanishLabels() throws Exception {
        mockMvc.perform(post("/contacto/enviar").with(csrf()).param("nombre", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("contacto/pageContacto"))
                .andExpect(model().attributeHasFieldErrors("contactRequest", "nombre", "correo", "telefono", "finalidad"))
                .andExpect(content().string(containsString("Programa EDIFICA")));
        assertThat(contactRequestDao.count()).isZero();
    }

    @Test
    void validationMessagesAreInSpanishEvenForEnglishBrowsers() throws Exception {
        mockMvc.perform(post("/contacto/enviar").with(csrf())
                        .header("Accept-Language", "en-US")
                        .param("nombre", "Ana")
                        .param("correo", "no-es-un-correo")
                        .param("telefono", "123")
                        .param("finalidad", "SERVICIO"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ingresa un correo electrónico válido.")))
                .andExpect(content().string(not(containsString("must be a well-formed email address"))));
    }

    @Test
    void confirmationPageNeedsASubmittedForm() throws Exception {
        mockMvc.perform(get("/contacto/gracias"))
                .andExpect(redirectedUrl("/contacto/view"));
        mockMvc.perform(get("/contacto/gracias").flashAttr("contactoEnviado", true).flashAttr("nombreContacto", "Ana"))
                .andExpect(status().isOk())
                .andExpect(view().name("contacto/gracias"))
                .andExpect(content().string(containsString("Recibimos tu solicitud")));
    }

    @Test
    void formWithoutCsrfTokenIsRejected() throws Exception {
        mockMvc.perform(post("/contacto/enviar").param("nombre", "Sin token"))
                .andExpect(status().isForbidden());
    }
}
