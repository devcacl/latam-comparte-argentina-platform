package com.org.argentinacompartepage.models.services;

import com.org.argentinacompartepage.entities.UserEntity;
import com.org.argentinacompartepage.entities.enums.RoleName;

import java.util.List;
import java.util.Optional;

public interface UserService {
    List<UserEntity> ListAll();

    UserEntity findById(Long id);

    Optional<UserEntity> findByEmail(String email);

    void save(UserEntity user);

    /**
     * Saves the user, hashing {@code rawPassword} first when it is not blank.
     * A blank value keeps the current hash, which is how edits leave the password unchanged.
     */
    void save(UserEntity user, String rawPassword);

    void delete(Long id);

    List<UserEntity> searchByName(String nombre);

    List<UserEntity> filterUsers(String nombre, String email, RoleName rol, Boolean activo, Long id);
}
