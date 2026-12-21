package vn.edu.hutech.thuvien.catalog.service;

import java.util.List;

/** BookSummary theo docs/api-contract.md mục 5. */
public record BookSummary(
        Long id,
        String isbn,
        String title,
        List<IdName> authors,
        IdName category,
        IdName publisher,
        Integer publishYear,
        String coverUrl,
        long totalCopies,
        long availableCopies) {
}
