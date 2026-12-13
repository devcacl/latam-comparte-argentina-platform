package com.org.argentinacompartepage.controllers.support;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

/**
 * Cuts an already filtered list into one page.
 *
 * The admin lists compute their summary metrics over the whole filtered result, so they
 * load the list once and paginate it here. This is fine for the volumes a foundation's
 * panel handles; if a table grows to many thousands of rows, move the paging into the
 * repository queries instead.
 */
public final class PageSlicer {

    /** Cards per page in the admin lists (two columns, five rows). */
    public static final int ADMIN_PAGE_SIZE = 10;

    private PageSlicer() {
    }

    public static <T> Page<T> slice(List<T> items, int requestedPage, int size) {
        int totalPages = Math.max(1, (int) Math.ceil(items.size() / (double) size));
        int page = Math.min(Math.max(requestedPage, 0), totalPages - 1);
        int from = page * size;
        int to = Math.min(from + size, items.size());
        return new PageImpl<>(items.subList(from, to), PageRequest.of(page, size), items.size());
    }
}
