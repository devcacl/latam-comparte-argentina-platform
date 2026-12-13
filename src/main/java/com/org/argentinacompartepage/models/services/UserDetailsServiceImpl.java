package com.org.argentinacompartepage.models.services;

import com.org.argentinacompartepage.entities.UserEntity;
import com.org.argentinacompartepage.models.daos.UserDao;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsPasswordService;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class UserDetailsServiceImpl implements UserDetailsService, UserDetailsPasswordService {

    private final UserDao userDao;

    public UserDetailsServiceImpl(UserDao userDao) {
        this.userDao = userDao;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        UserEntity user = userDao.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado: " + email));

        if (!user.getActivo()) {
            throw new UsernameNotFoundException("Usuario inactivo: " + email);
        }

        // Convertir el rol a authorities de Spring Security
        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_" + user.getRol().name()));

        return User.builder()
                .username(user.getEmail())
                .password(user.getPasswordHash())
                .authorities(authorities)
                .build();
    }

    /**
     * Called by Spring Security after a successful login when the stored hash uses an
     * outdated format (for example a legacy plain-text password). Saves the new hash.
     */
    @Override
    @Transactional
    public UserDetails updatePassword(UserDetails user, String newPassword) {
        userDao.findByEmail(user.getUsername()).ifPresent(entity -> {
            entity.setPasswordHash(newPassword);
            userDao.save(entity);
        });
        return User.withUserDetails(user).password(newPassword).build();
    }
}
