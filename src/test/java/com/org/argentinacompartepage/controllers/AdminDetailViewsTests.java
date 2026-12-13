package com.org.argentinacompartepage.controllers;

import com.org.argentinacompartepage.entities.ContactRequestEntity;
import com.org.argentinacompartepage.entities.NewsEntity;
import com.org.argentinacompartepage.entities.TestimonyEntity;
import com.org.argentinacompartepage.entities.UserEntity;
import com.org.argentinacompartepage.entities.enums.ContactPurpose;
import com.org.argentinacompartepage.entities.enums.NewsStatus;
import com.org.argentinacompartepage.entities.enums.RoleName;
import com.org.argentinacompartepage.models.daos.ContactRequestDao;
import com.org.argentinacompartepage.models.daos.NewsDao;
import com.org.argentinacompartepage.models.daos.TestimonyDao;
import com.org.argentinacompartepage.models.daos.UserDao;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Detail pages, status actions and deletes of the admin panel.
 */
@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(username = "admin@test.org", roles = "ADMIN")
class AdminDetailViewsTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private NewsDao newsDao;
    @Autowired private TestimonyDao testimonyDao;
    @Autowired private ContactRequestDao contactRequestDao;
    @Autowired private UserDao userDao;

    @AfterEach
    void cleanUp() {
        newsDao.deleteAll();
        testimonyDao.deleteAll();
        contactRequestDao.deleteAll();
        userDao.deleteAll();
    }

    @Test
    void newsDetailShowsTheFullItemAndCanPublishIt() throws Exception {
        NewsEntity news = newsDao.save(draftNews("Nueva sede en Rosario"));

        mockMvc.perform(get("/admin/news/{id}", news.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nueva sede en Rosario")))
                .andExpect(content().string(containsString("Contenido completo")))
                .andExpect(content().string(containsString("Publicar ahora")));

        mockMvc.perform(post("/admin/news/{id}/estado", news.getId()).with(csrf()))
                .andExpect(redirectedUrl("/admin/news/" + news.getId()));

        NewsEntity published = newsDao.findById(news.getId()).orElseThrow();
        assertThat(published.getEstado()).isEqualTo(NewsStatus.PUBLICADO);
        assertThat(published.getFechaPublicacion()).isNotNull();
    }

    @Test
    void newsListLinksToDetailAndDeletesThroughAPostForm() throws Exception {
        NewsEntity news = newsDao.save(draftNews("Titulo con \"comillas\" y <b>html</b>"));

        mockMvc.perform(get("/admin/news"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/admin/news/" + news.getId() + "\"")))
                .andExpect(content().string(containsString("data-delete-url=\"/admin/news/delete/" + news.getId() + "\"")))
                // The title is only ever an escaped attribute value, never script or markup
                .andExpect(content().string(not(containsString("<b>html</b>"))))
                .andExpect(content().string(not(containsString("onclick=\"confirmarEliminar"))));
    }

    @Test
    void deletingRequiresPostWithCsrfToken() throws Exception {
        NewsEntity news = newsDao.save(draftNews("Para borrar"));

        mockMvc.perform(get("/admin/news/delete/{id}", news.getId()))
                .andExpect(status().isMethodNotAllowed());
        mockMvc.perform(post("/admin/news/delete/{id}", news.getId()))
                .andExpect(status().isForbidden());
        assertThat(newsDao.existsById(news.getId())).isTrue();

        mockMvc.perform(post("/admin/news/delete/{id}", news.getId()).with(csrf()))
                .andExpect(redirectedUrl("/admin/news"));
        assertThat(newsDao.existsById(news.getId())).isFalse();
    }

    @Test
    void testimonyDetailTogglesVisibility() throws Exception {
        TestimonyEntity testimony = new TestimonyEntity();
        testimony.setNombre("Lucia Gomez");
        testimony.setEmail("lucia@test.org");
        testimony.setFotoUrl("https://example.org/lucia.jpg");
        testimony.setContenido("El programa me cambio la vida");
        testimony = testimonyDao.save(testimony);

        mockMvc.perform(get("/admin/testimonies/{id}", testimony.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("El programa me cambio la vida")))
                .andExpect(content().string(containsString("Ocultar del sitio")));

        mockMvc.perform(post("/admin/testimonies/{id}/activo", testimony.getId()).with(csrf()))
                .andExpect(redirectedUrl("/admin/testimonies/" + testimony.getId()));
        assertThat(testimonyDao.findById(testimony.getId()).orElseThrow().getActivo()).isFalse();
    }

    @Test
    void openingAContactRequestMarksItAsReadAndItCanBeAttended() throws Exception {
        ContactRequestEntity contact = new ContactRequestEntity();
        contact.setNombre("Mario Ruiz");
        contact.setCorreo("mario@test.org");
        contact.setTelefono("+54 11 4444 4444");
        contact.setFinalidad(ContactPurpose.SHOWS_CONFERENCIAS);
        contact.setMensaje("Quiero una conferencia");
        contact = contactRequestDao.save(contact);

        mockMvc.perform(get("/admin/contacts/{id}", contact.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Quiero una conferencia")));
        assertThat(contactRequestDao.findById(contact.getId()).orElseThrow().getLeido()).isTrue();

        mockMvc.perform(post("/admin/contacts/{id}/atendido", contact.getId()).with(csrf()))
                .andExpect(redirectedUrl("/admin/contacts/" + contact.getId()));
        assertThat(contactRequestDao.findById(contact.getId()).orElseThrow().getAtendido()).isTrue();
    }

    @Test
    void adminCanDeactivateOthersButNotThemselves() throws Exception {
        UserEntity me = userDao.save(user("Yo", "admin@test.org"));
        UserEntity other = userDao.save(user("Otra", "otra@test.org"));

        mockMvc.perform(get("/admin/users/{id}", me.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tu cuenta")))
                .andExpect(content().string(not(containsString("Desactivar cuenta"))));

        mockMvc.perform(post("/admin/users/{id}/activo", me.getId()).with(csrf()))
                .andExpect(redirectedUrl("/admin/users/" + me.getId()));
        assertThat(userDao.findById(me.getId()).orElseThrow().getActivo()).isTrue();

        mockMvc.perform(post("/admin/users/{id}/activo", other.getId()).with(csrf()))
                .andExpect(redirectedUrl("/admin/users/" + other.getId()));
        assertThat(userDao.findById(other.getId()).orElseThrow().getActivo()).isFalse();
    }

    @Test
    void unknownIdsGoBackToTheListWithAMessage() throws Exception {
        mockMvc.perform(get("/admin/news/{id}", 999_999))
                .andExpect(redirectedUrl("/admin/news"));
    }

    private static NewsEntity draftNews(String titulo) {
        NewsEntity news = new NewsEntity();
        news.setTitulo(titulo);
        news.setResumen("Resumen breve");
        news.setContenido("Contenido completo de la noticia");
        news.setAutor("Equipo");
        news.setEstado(NewsStatus.BORRADOR);
        return news;
    }

    private static UserEntity user(String nombre, String email) {
        UserEntity user = new UserEntity();
        user.setNombre(nombre);
        user.setEmail(email);
        user.setPasswordHash("{noop}not-used");
        user.setRol(RoleName.ADMIN);
        return user;
    }
}
