package com.org.argentinacompartepage.models.services;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.NoOpPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        // Let error pages and internal forwards render for everyone; otherwise an
                        // anonymous visitor hitting a 404/500 would be redirected to the login form.
                        .dispatcherTypeMatchers(DispatcherType.ERROR, DispatcherType.FORWARD).permitAll()
                        // Static assets
                        .requestMatchers("/css/**", "/js/**", "/images/**", "/elements/**", "/webjars/**",
                                "/favicon.ico").permitAll()
                        // Public site
                        .requestMatchers("/", "/error", "/login", "/logout",
                                "/noticias", "/noticias/**",
                                "/testimonios",
                                "/contacto/**").permitAll()
                        // Admin panel
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        // Anything not listed above needs a session (secure by default)
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .defaultSuccessUrl("/admin", true)
                        .failureUrl("/login?error=true")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout=true")
                        .permitAll()
                );
        // The UserDetailsService, PasswordEncoder and UserDetailsPasswordService beans are
        // picked up automatically by Spring Security's global AuthenticationManager.

        return http.build();
    }

    /**
     * New passwords are stored as "{bcrypt}..." hashes.
     *
     * Accounts created before hashing was introduced still hold the plain password
     * with no "{id}" prefix. Those are compared as plain text one last time, and
     * UserDetailsServiceImpl#updatePassword rewrites them as BCrypt right after a
     * successful login, so legacy users are migrated without a password reset.
     */
    @Bean
    @SuppressWarnings("deprecation")
    public PasswordEncoder passwordEncoder() {
        DelegatingPasswordEncoder encoder =
                (DelegatingPasswordEncoder) PasswordEncoderFactories.createDelegatingPasswordEncoder();
        encoder.setDefaultPasswordEncoderForMatches(NoOpPasswordEncoder.getInstance());
        return encoder;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}