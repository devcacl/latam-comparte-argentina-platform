package com.org.argentinacompartepage.models.services;

import com.org.argentinacompartepage.entities.NewsEntity;
import com.org.argentinacompartepage.entities.enums.NewsStatus;
import com.org.argentinacompartepage.models.daos.NewsDao;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class NewsServiceImpl implements NewsService {

    /** Newest first; news without a publication date go last. */
    private static final Sort NEWEST_FIRST = Sort.by(
            Sort.Order.desc("fechaPublicacion").nullsLast(),
            Sort.Order.desc("createdAt"),
            Sort.Order.desc("id"));

    /** Hard upper bound so a crafted ?size= cannot load the whole table. */
    private static final int MAX_PAGE_SIZE = 48;

    private final NewsDao newsDao;

    public NewsServiceImpl(NewsDao newsDao) {
        this.newsDao = newsDao;
    }

    @Override
    public List<NewsEntity> ListAll() {
        return newsDao.findAll();
    }

    @Override
    public NewsEntity findById(Long id) {
        return newsDao.findById(id)
                .orElseThrow(() -> new RuntimeException("Noticia no encontrada"));
    }

    @Override
    public void save(NewsEntity news) {
        newsDao.save(news);
    }

    @Override
    public void delete(Long id) {
        newsDao.deleteById(id);
    }

    @Override
    public List<NewsEntity> searchByTitle(String titulo) {
        return newsDao.findByTituloContainingIgnoreCase(titulo);
    }

    @Override
    public List<NewsEntity> listPublished() {
        return newsDao.searchVisible(NewsStatus.PUBLICADO, now(), null, null, Pageable.unpaged(NEWEST_FIRST))
                .getContent();
    }

    @Override
    public List<NewsEntity> listFeaturedPublished() {
        return newsDao.findVisibleFeatured(NewsStatus.PUBLICADO, now(), Pageable.unpaged(NEWEST_FIRST));
    }

    @Override
    public List<NewsEntity> filterNews(String titulo, String categoria, NewsStatus estado, String autor, Long id) {
        return newsDao.filterNews(titulo, categoria, estado, autor, id);
    }

    @Override
    public Page<NewsEntity> searchVisible(String texto, String categoria, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(Math.max(page, 0), safeSize, NEWEST_FIRST);
        Page<NewsEntity> result = newsDao.searchVisible(NewsStatus.PUBLICADO, now(), trimToNull(texto),
                trimToNull(categoria), pageable);
        // A page number past the end (for example ?page=1000000) shows the last page instead.
        if (result.getTotalPages() > 0 && result.getNumber() >= result.getTotalPages()) {
            pageable = PageRequest.of(result.getTotalPages() - 1, safeSize, NEWEST_FIRST);
            result = newsDao.searchVisible(NewsStatus.PUBLICADO, now(), trimToNull(texto),
                    trimToNull(categoria), pageable);
        }
        return result;
    }

    @Override
    public Optional<NewsEntity> findVisibleById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return newsDao.findVisibleById(id, NewsStatus.PUBLICADO, now());
    }

    @Override
    public List<NewsEntity> latestVisible(int limit, Long excludeId) {
        // Fetch one extra row so the list is still full after removing the excluded item.
        Pageable pageable = PageRequest.of(0, limit + 1, NEWEST_FIRST);
        return newsDao.searchVisible(NewsStatus.PUBLICADO, now(), null, null, pageable).getContent().stream()
                .filter(news -> excludeId == null || !excludeId.equals(news.getId()))
                .limit(limit)
                .toList();
    }

    @Override
    public List<String> visibleCategories() {
        return newsDao.findVisibleCategories(NewsStatus.PUBLICADO, now());
    }

    private LocalDateTime now() {
        return LocalDateTime.now();
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
