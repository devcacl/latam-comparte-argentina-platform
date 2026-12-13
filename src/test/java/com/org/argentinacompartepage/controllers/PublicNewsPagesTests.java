package com.org.argentinacompartepage.controllers;

import com.org.argentinacompartepage.entities.NewsEntity;
import com.org.argentinacompartepage.entities.enums.NewsStatus;
import com.org.argentinacompartepage.models.daos.NewsDao;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class PublicNewsPagesTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private NewsDao newsDao;

    private NewsEntity published;
    private NewsEntity draft;
    private NewsEntity scheduled;

    @BeforeEach
    void setUp() {
        published = newsDao.save(news("Taller de emprendimiento", NewsStatus.PUBLICADO, null, "Formacion"));
        draft = newsDao.save(news("Borrador interno", NewsStatus.BORRADOR, null, "Eventos"));
        scheduled = newsDao.save(news("Lanzamiento futuro", NewsStatus.PUBLICADO,
                LocalDateTime.now().plusDays(3), "Eventos"));
    }

    @AfterEach
    void cleanUp() {
        newsDao.deleteAll();
    }

    @Test
    void listShowsOnlyVisibleNews() throws Exception {
        mockMvc.perform(get("/noticias"))
                .andExpect(status().isOk())
                .andExpect(view().name("noticias/listado"))
                .andExpect(content().string(containsString("Taller de emprendimiento")))
                .andExpect(content().string(not(containsString("Borrador interno"))))
                .andExpect(content().string(not(containsString("Lanzamiento futuro"))));
    }

    @Test
    void listCanBeSearchedByText() throws Exception {
        newsDao.save(news("Jornada solidaria", NewsStatus.PUBLICADO, null, "Comunidad"));

        mockMvc.perform(get("/noticias").param("q", "jornada"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Jornada solidaria")))
                .andExpect(content().string(not(containsString("Taller de emprendimiento"))));
    }

    @Test
    void aPageNumberPastTheEndShowsTheLastPage() throws Exception {
        for (int i = 1; i <= 12; i++) {
            newsDao.save(news("Noticia extra " + i, NewsStatus.PUBLICADO, null, "Comunidad"));
        }

        mockMvc.perform(get("/noticias").param("page", "1000000"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("aria-current=\"page\"")))
                .andExpect(content().string(not(containsString("page=999999"))));
    }

    @Test
    void publishedNewsHasADetailPage() throws Exception {
        mockMvc.perform(get("/noticias/{id}", published.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("newDetail/noticia-detalle"))
                .andExpect(content().string(containsString("Taller de emprendimiento")));
    }

    @Test
    void draftsScheduledAndMissingNewsAnswerNotFound() throws Exception {
        mockMvc.perform(get("/noticias/{id}", draft.getId())).andExpect(status().isNotFound());
        mockMvc.perform(get("/noticias/{id}", scheduled.getId())).andExpect(status().isNotFound());
        mockMvc.perform(get("/noticias/{id}", 999_999)).andExpect(status().isNotFound());
    }

    static NewsEntity news(String titulo, NewsStatus estado, LocalDateTime programadaPara, String categoria) {
        NewsEntity news = new NewsEntity();
        news.setTitulo(titulo);
        news.setResumen("Resumen de " + titulo);
        news.setContenido("Contenido de " + titulo);
        news.setAutor("Equipo editorial");
        news.setCategoria(categoria);
        news.setEstado(estado);
        news.setProgramadaPara(programadaPara);
        if (estado == NewsStatus.PUBLICADO) {
            news.setFechaPublicacion(LocalDateTime.now().minusDays(1));
        }
        return news;
    }
}
