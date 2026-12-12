package vn.edu.hutech.thuvien.catalog.service;

/** Bộ lọc tra cứu sách (GET /api/books). Trường null/blank = không lọc. */
public record BookSearchCriteria(
        String keyword,
        Long categoryId,
        Long authorId,
        Long publisherId,
        Integer yearFrom,
        Integer yearTo,
        boolean availableOnly) {
}
