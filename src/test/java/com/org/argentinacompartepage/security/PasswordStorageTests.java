package com.org.argentinacompartepage.security;

import com.org.argentinacompartepage.entities.UserEntity;
import com.org.argentinacompartepage.entities.enums.RoleName;
import com.org.argentinacompartepage.models.daos.UserDao;
import com.org.argentinacompartepage.models.services.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;

@SpringBootTest
@AutoConfigureMockMvc
class PasswordStorageTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserService userService;

    @Autowired
    private UserDao userDao;

    @AfterEach
    void cleanUp() {
        userDao.deleteAll();
    }

    @Test
    void newPasswordsAreStoredAsBcryptHashes() {
        UserEntity user = newAdmin("hash@test.org");
        userService.save(user, "una-clave-segura");

        String stored = userDao.findByEmail("hash@test.org").orElseThrow().getPasswordHash();
        assertThat(stored).startsWith("{bcrypt}").doesNotContain("una-clave-segura");
    }

    @Test
    void hashedUserCanLogInAndWrongPasswordIsRejected() throws Exception {
        userService.save(newAdmin("login@test.org"), "una-clave-segura");

        mockMvc.perform(formLogin("/login").user("login@test.org").password("una-clave-segura"))
                .andExpect(authenticated().withRoles("ADMIN"));
        mockMvc.perform(formLogin("/login").user("login@test.org").password("otra-clave"))
                .andExpect(unauthenticated());
    }

    @Test
    void legacyPlainTextPasswordStillWorksAndIsUpgradedAfterLogin() throws Exception {
        UserEntity legacy = newAdmin("legacy@test.org");
        legacy.setPasswordHash("clave-antigua");
        userDao.save(legacy);

        mockMvc.perform(formLogin("/login").user("legacy@test.org").password("clave-antigua"))
                .andExpect(authenticated());

        String stored = userDao.findByEmail("legacy@test.org").orElseThrow().getPasswordHash();
        assertThat(stored).startsWith("{bcrypt}");
    }

    private static UserEntity newAdmin(String email) {
        UserEntity user = new UserEntity();
        user.setNombre("Admin de prueba");
        user.setEmail(email);
        user.setRol(RoleName.ADMIN);
        user.setActivo(true);
        return user;
    }
}
