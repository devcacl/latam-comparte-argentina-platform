package com.org.argentinacompartepage.security;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Checks the URL rules in SecurityConfig: the public site is open, the panel is admin-only.
 */
@SpringBootTest
@AutoConfigureMockMvc
class SecurityAccessTests {


    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest
    @ValueSource(strings = {"/", "/login", "/contacto/view", "/noticias", "/testimonios"})
    void publicPagesAreOpenToAnonymousVisitors(String url) throws Exception {
        mockMvc.perform(get(url)).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/admin", "/admin/news", "/admin/news/new", "/admin/testimonies", "/admin/testimonies/new",
            "/admin/contacts", "/admin/contacts/new", "/admin/users", "/admin/users/new"
    })
    void anonymousVisitorsAreSentToLoginFromAdminPages(String url) throws Exception {
        mockMvc.perform(get(url))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/admin", "/admin/news", "/admin/news/new", "/admin/testimonies", "/admin/testimonies/new",
            "/admin/contacts", "/admin/contacts/new", "/admin/users", "/admin/users/new"
    })
    @WithMockUser(username = "admin@test.org", roles = "ADMIN")
    void adminsCanOpenEveryAdminPage(String url) throws Exception {
        mockMvc.perform(get(url)).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/admin", "/admin/users"})
    @WithMockUser(username = "editor@test.org", roles = "EDITOR")
    void editorsAreForbiddenFromTheAdminPanel(String url) throws Exception {
        mockMvc.perform(get(url)).andExpect(status().isForbidden());
    }
}
