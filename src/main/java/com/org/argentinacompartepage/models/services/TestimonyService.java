package com.org.argentinacompartepage.models.services;

import com.org.argentinacompartepage.entities.TestimonyEntity;

import org.springframework.data.domain.Page;

import java.util.List;

public interface TestimonyService {
    List<TestimonyEntity> ListAll();

    TestimonyEntity findById(Long id);

    void save(TestimonyEntity testimony);

    void delete(Long id);

    List<TestimonyEntity> searchByName(String nombre);

    List<TestimonyEntity> listActiveOrdered();

    List<TestimonyEntity> listFeaturedActive();

    List<TestimonyEntity> filterTestimonies(String nombre, String email, Boolean activo, Boolean destacado, Long id);

    /** Active testimonies for the public page: featured first, then newest. */
    Page<TestimonyEntity> listActivePage(int page, int size);
}
