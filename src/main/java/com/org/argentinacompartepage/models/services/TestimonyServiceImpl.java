package com.org.argentinacompartepage.models.services;

import com.org.argentinacompartepage.entities.TestimonyEntity;
import com.org.argentinacompartepage.models.daos.TestimonyDao;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TestimonyServiceImpl implements TestimonyService {

    private final TestimonyDao testimonyDao;

    public TestimonyServiceImpl(TestimonyDao testimonyDao) {
        this.testimonyDao = testimonyDao;
    }

    @Override
    public List<TestimonyEntity> ListAll() {
        return testimonyDao.findAll();
    }

    @Override
    public TestimonyEntity findById(Long id) {
        return testimonyDao.findById(id)
                .orElseThrow(() -> new RuntimeException("Testimonio no encontrado"));
    }

    @Override
    public void save(TestimonyEntity testimony) {
        testimonyDao.save(testimony);
    }

    @Override
    public void delete(Long id) {
        testimonyDao.deleteById(id);
    }

    @Override
    public List<TestimonyEntity> searchByName(String nombre) {
        return testimonyDao.findByNombreContainingIgnoreCase(nombre);
    }

    @Override
    public List<TestimonyEntity> listActiveOrdered() {
        return testimonyDao.findByActivoTrueOrderByFechaCreacionDesc();
    }

    @Override
    public List<TestimonyEntity> listFeaturedActive() {
        return testimonyDao.findByDestacadoTrueAndActivoTrueOrderByFechaCreacionDesc();
    }

    @Override
    public List<TestimonyEntity> filterTestimonies(String nombre, String email, Boolean activo, Boolean destacado, Long id) {
        return testimonyDao.filterTestimonies(nombre, email, activo, destacado, id);
    }

    @Override
    public Page<TestimonyEntity> listActivePage(int page, int size) {
        Sort order = Sort.by(Sort.Order.desc("destacado"), Sort.Order.desc("fechaCreacion"), Sort.Order.desc("id"));
        int safeSize = Math.min(Math.max(size, 1), 48);
        Page<TestimonyEntity> result = testimonyDao.findByActivoTrue(PageRequest.of(Math.max(page, 0), safeSize, order));
        // A page number past the end (for example ?page=1000000) shows the last page instead.
        if (result.getTotalPages() > 0 && result.getNumber() >= result.getTotalPages()) {
            result = testimonyDao.findByActivoTrue(PageRequest.of(result.getTotalPages() - 1, safeSize, order));
        }
        return result;
    }
}
