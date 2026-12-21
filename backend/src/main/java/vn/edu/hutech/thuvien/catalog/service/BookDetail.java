package vn.edu.hutech.thuvien.catalog.service;

import java.time.Instant;
import java.util.List;

/** BookDetail = BookSummary + description, price, createdAt, updatedAt (docs/api-contract.md mục 5). */
public record BookDetail(
        Long id,
        String isbn,
        String title,
        List<IdName> authors,
        IdName category,
        IdName publisher,
        Integer publishYear,
        String coverUrl,
        long totalCopies,
        long availableCopies,
        String description,
        long price,
        Instant createdAt,
        Instant updatedAt) {
}
