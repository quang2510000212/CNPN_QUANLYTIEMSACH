package vn.edu.hutech.thuvien.catalog.service;

import vn.edu.hutech.thuvien.catalog.entity.BookCopy;
import vn.edu.hutech.thuvien.catalog.entity.CopyStatus;

/** Copy theo docs/api-contract.md mục 5. */
public record CopyResponse(Long id, Long bookId, String barcode, String shelfLocation, CopyStatus status) {

    static CopyResponse from(BookCopy copy) {
        return new CopyResponse(copy.getId(), copy.getBook().getId(), copy.getBarcode(),
                copy.getShelfLocation(), copy.getStatus());
    }
}
