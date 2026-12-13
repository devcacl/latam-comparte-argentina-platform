package com.org.argentinacompartepage.models.daos;

import com.org.argentinacompartepage.entities.NewsEntity;
import com.org.argentinacompartepage.entities.enums.NewsStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface NewsDao extends JpaRepository<NewsEntity, Long> {

    List<NewsEntity> findByTituloContainingIgnoreCase(String titulo);

    List<NewsEntity> findByEstado(NewsStatus estado);

    List<NewsEntity> findByDestacadaTrueAndEstado(NewsStatus estado);

    List<NewsEntity> findAllByOrderByFechaPublicacionDesc();

    @Query("""
            SELECT n FROM NewsEntity n
            WHERE (:titulo IS NULL OR :titulo = '' OR
                   LOWER(n.titulo) LIKE LOWER(CONCAT('%', :titulo, '%')))
            AND   (:categoria IS NULL OR :categoria = '' OR
                   LOWER(n.categoria) LIKE LOWER(CONCAT('%', :categoria, '%')))
            AND   (:estado IS NULL OR n.estado = :estado)
            AND   (:autor IS NULL OR :autor = '' OR
                   LOWER(n.autor) LIKE LOWER(CONCAT('%', :autor, '%')))
            AND   (:id IS NULL OR n.id = :id)
            """)
    List<NewsEntity> filterNews(
            @Param("titulo") String titulo,
            @Param("categoria") String categoria,
            @Param("estado") NewsStatus estado,
            @Param("autor") String autor,
            @Param("id") Long id
    );

    /*
     * Public queries. A news item is visible on the site when it is PUBLICADO and its
     * optional "programada_para" date has already passed.
     */

    @Query("""
            SELECT n FROM NewsEntity n
            WHERE n.estado = :estado
            AND   (n.programadaPara IS NULL OR n.programadaPara <= :now)
            AND   (:texto IS NULL OR :texto = '' OR
                   LOWER(n.titulo) LIKE LOWER(CONCAT('%', :texto, '%')) OR
                   LOWER(n.resumen) LIKE LOWER(CONCAT('%', :texto, '%')))
            AND   (:categoria IS NULL OR :categoria = '' OR n.categoria = :categoria)
            """)
    Page<NewsEntity> searchVisible(
            @Param("estado") NewsStatus estado,
            @Param("now") LocalDateTime now,
            @Param("texto") String texto,
            @Param("categoria") String categoria,
            Pageable pageable
    );

    @Query("""
            SELECT n FROM NewsEntity n
            WHERE n.id = :id AND n.estado = :estado
            AND   (n.programadaPara IS NULL OR n.programadaPara <= :now)
            """)
    Optional<NewsEntity> findVisibleById(
            @Param("id") Long id,
            @Param("estado") NewsStatus estado,
            @Param("now") LocalDateTime now
    );

    @Query("""
            SELECT n FROM NewsEntity n
            WHERE n.estado = :estado AND n.destacada = true
            AND   (n.programadaPara IS NULL OR n.programadaPara <= :now)
            """)
    List<NewsEntity> findVisibleFeatured(
            @Param("estado") NewsStatus estado,
            @Param("now") LocalDateTime now,
            Pageable pageable
    );

    @Query("""
            SELECT DISTINCT n.categoria FROM NewsEntity n
            WHERE n.estado = :estado AND n.categoria IS NOT NULL AND n.categoria <> ''
            AND   (n.programadaPara IS NULL OR n.programadaPara <= :now)
            ORDER BY n.categoria
            """)
    List<String> findVisibleCategories(
            @Param("estado") NewsStatus estado,
            @Param("now") LocalDateTime now
    );
}
