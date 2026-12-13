package com.org.argentinacompartepage.models.services;

import com.org.argentinacompartepage.entities.NewsEntity;
import com.org.argentinacompartepage.entities.enums.NewsStatus;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.Optional;

public interface NewsService {
    List<NewsEntity> ListAll();
    NewsEntity findById(Long id);
    void save(NewsEntity news);
    void delete(Long id);
    List<NewsEntity> searchByTitle(String titulo);
    List<NewsEntity> listPublished();
    List<NewsEntity> listFeaturedPublished();
    List<NewsEntity> filterNews(String titulo, String categoria, NewsStatus estado, String autor, Long id);

    /** Published news whose scheduled date (if any) has passed, newest first, filtered by text and category. */
    Page<NewsEntity> searchVisible(String texto, String categoria, int page, int size);

    /** The news item only if visitors are allowed to see it. */
    Optional<NewsEntity> findVisibleById(Long id);

    /** Up to {@code limit} visible news items, newest first, excluding {@code excludeId}. */
    List<NewsEntity> latestVisible(int limit, Long excludeId);

    List<String> visibleCategories();
}
