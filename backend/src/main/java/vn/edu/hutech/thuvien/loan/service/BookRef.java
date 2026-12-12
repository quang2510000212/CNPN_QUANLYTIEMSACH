package vn.edu.hutech.thuvien.loan.service;

import vn.edu.hutech.thuvien.catalog.entity.Book;

/** Tham chiếu gọn tới sách trong LoanItem/Reservation: { id, title }. */
public record BookRef(Long id, String title) {

    public static BookRef of(Book book) {
        return new BookRef(book.getId(), book.getTitle());
    }
}
