package com.org.argentinacompartepage.config;

import com.org.argentinacompartepage.entities.UserEntity;
import com.org.argentinacompartepage.entities.enums.RoleName;
import com.org.argentinacompartepage.models.services.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Creates the first administrator so a fresh database is not locked out of the panel.
 *
 * Credentials come only from the ADMIN_EMAIL and ADMIN_PASSWORD environment variables.
 * When either is missing nothing is created, and an existing account with that email is
 * never modified, so restarting the app cannot reset a password that was changed later.
 */
@Component
public class AdminUserInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminUserInitializer.class);

    private final UserService userService;
    private final String adminEmail;
    private final String adminPassword;

    public AdminUserInitializer(UserService userService,
                                @Value("${app.admin.email:}") String adminEmail,
                                @Value("${app.admin.password:}") String adminPassword) {
        this.userService = userService;
        this.adminEmail = adminEmail == null ? "" : adminEmail.trim();
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (adminEmail.isEmpty() || adminPassword == null || adminPassword.isBlank()) {
            log.debug("ADMIN_EMAIL/ADMIN_PASSWORD not set; skipping initial admin creation");
            return;
        }
        if (userService.findByEmail(adminEmail).isPresent()) {
            log.info("Initial admin {} already exists; leaving it unchanged", adminEmail);
            return;
        }

        UserEntity admin = new UserEntity();
        admin.setNombre("Administrador");
        admin.setEmail(adminEmail);
        admin.setRol(RoleName.ADMIN);
        admin.setActivo(true);
        userService.save(admin, adminPassword);
        log.info("Created initial admin account {}", adminEmail);
    }
}
