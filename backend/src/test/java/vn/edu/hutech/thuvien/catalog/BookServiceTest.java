package vn.edu.hutech.thuvien.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import vn.edu.hutech.thuvien.catalog.entity.Author;
import vn.edu.hutech.thuvien.catalog.entity.Book;
import vn.edu.hutech.thuvien.catalog.entity.Category;
import vn.edu.hutech.thuvien.catalog.entity.CopyStatus;
import vn.edu.hutech.thuvien.catalog.entity.Publisher;
import vn.edu.hutech.thuvien.catalog.repository.AuthorRepository;
import vn.edu.hutech.thuvien.catalog.repository.BookCopyCount;
import vn.edu.hutech.thuvien.catalog.repository.BookCopyRepository;
import vn.edu.hutech.thuvien.catalog.repository.BookRepository;
import vn.edu.hutech.thuvien.catalog.repository.CategoryRepository;
import vn.edu.hutech.thuvien.catalog.repository.PublisherRepository;
import vn.edu.hutech.thuvien.catalog.service.BookDetail;
import vn.edu.hutech.thuvien.catalog.service.BookService;
import vn.edu.hutech.thuvien.catalog.service.CoverResponse;
import vn.edu.hutech.thuvien.catalog.service.CoverStorage;
import vn.edu.hutech.thuvien.catalog.web.BookRequest;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.exception.ConflictException;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.loan.repository.LoanItemRepository;
import vn.edu.hutech.thuvien.loan.repository.ReservationRepository;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    BookRepository books;
    @Mock
    BookCopyRepository copies;
    @Mock
    CategoryRepository categories;
    @Mock
    PublisherRepository publishers;
    @Mock
    AuthorRepository authors;
    @Mock
    LoanItemRepository loanItems;
    @Mock
    ReservationRepository reservations;
    @Mock
    CoverStorage coverStorage;

    BookService service;

    @BeforeEach
    void setUp() {
        service = new BookService(books, copies, categories, publishers, authors, loanItems, reservations,
                coverStorage);
    }

    private static Category category(long id) {
        Category c = new Category();
        ReflectionTestUtils.setField(c, "id", id);
        c.setName("Tin học");
        return c;
    }

    private static Publisher publisher(long id) {
        Publisher p = new Publisher();
        ReflectionTestUtils.setField(p, "id", id);
        p.setName("NXB Trẻ");
        return p;
    }

    private static Author author(long id, String name) {
        Author a = new Author();
        ReflectionTestUtils.setField(a, "id", id);
        a.setName(name);
        return a;
    }

    private static Book book(long id) {
        Book b = new Book();
        b.setId(id);
        b.setIsbn("9780132350884");
        b.setTitle("Clean Code");
        b.setCategory(category(1));
        b.setPublisher(publisher(2));
        b.getAuthors().add(author(3, "Robert C. Martin"));
        b.setPrice(300000);
        return b;
    }

    private static BookRequest request(String isbn) {
        return new BookRequest(isbn, " Clean Code ", List.of(3L), 1L, 2L, 2008, "Mô tả", 300000L);
    }

    private void stubReferences() {
        when(categories.findById(1L)).thenReturn(Optional.of(category(1)));
        when(publishers.findById(2L)).thenReturn(Optional.of(publisher(2)));
        when(authors.findAllById(any())).thenReturn(List.of(author(3, "Robert C. Martin")));
    }

    @Test
    void getReturnsDetailWithCopyCounts() {
        when(books.findById(5L)).thenReturn(Optional.of(book(5)));
        when(copies.countByBookIds(List.of(5L))).thenReturn(List.of(new BookCopyCount(5L, 4L, 3L)));

        BookDetail detail = service.get(5L);

        assertThat(detail.title()).isEqualTo("Clean Code");
        assertThat(detail.totalCopies()).isEqualTo(4);
        assertThat(detail.availableCopies()).isEqualTo(3);
        assertThat(detail.authors()).extracting("name").containsExactly("Robert C. Martin");
        assertThat(detail.coverUrl()).isNull();
    }

    @Test
    void getBuildsCoverUrlAndZeroCountsWhenNoCopies() {
        Book b = book(5);
        b.setCoverFilename("book-5-abc.png");
        when(books.findById(5L)).thenReturn(Optional.of(b));
        when(copies.countByBookIds(List.of(5L))).thenReturn(List.of());

        BookDetail detail = service.get(5L);

        assertThat(detail.coverUrl()).isEqualTo("/api/files/covers/book-5-abc.png");
        assertThat(detail.totalCopies()).isZero();
        assertThat(detail.availableCopies()).isZero();
    }

    @Test
    void getUnknownThrowsNotFound() {
        when(books.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.get(9L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void createSavesTrimmedBook() {
        when(books.existsByIsbn("9780132350884")).thenReturn(false);
        stubReferences();
        when(books.save(any(Book.class))).thenAnswer(inv -> {
            Book saved = inv.getArgument(0);
            saved.setId(11L);
            return saved;
        });
        when(copies.countByBookIds(List.of(11L))).thenReturn(List.of());

        BookDetail detail = service.create(request(" 9780132350884 "));

        assertThat(detail.id()).isEqualTo(11L);
        assertThat(detail.title()).isEqualTo("Clean Code");
        assertThat(detail.isbn()).isEqualTo("9780132350884");
    }

    @Test
    void createDuplicateIsbnThrowsConflict() {
        when(books.existsByIsbn("9780132350884")).thenReturn(true);
        assertThatThrownBy(() -> service.create(request("9780132350884")))
                .isInstanceOf(ConflictException.class);
        verify(books, never()).save(any());
    }

    @Test
    void createWithUnknownCategoryThrowsBusiness() {
        when(books.existsByIsbn("9780132350884")).thenReturn(false);
        when(categories.findById(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.create(request("9780132350884")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Thể loại");
    }

    @Test
    void createWithUnknownPublisherThrowsBusiness() {
        when(books.existsByIsbn("9780132350884")).thenReturn(false);
        when(categories.findById(1L)).thenReturn(Optional.of(category(1)));
        when(publishers.findById(2L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.create(request("9780132350884")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Nhà xuất bản");
    }

    @Test
    void createWithMissingAuthorThrowsBusiness() {
        when(books.existsByIsbn("9780132350884")).thenReturn(false);
        when(categories.findById(1L)).thenReturn(Optional.of(category(1)));
        when(publishers.findById(2L)).thenReturn(Optional.of(publisher(2)));
        when(authors.findAllById(any())).thenReturn(List.of());
        assertThatThrownBy(() -> service.create(request("9780132350884")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("tác giả");
    }

    @Test
    void updateDuplicateIsbnOfAnotherBookThrowsConflict() {
        when(books.findById(5L)).thenReturn(Optional.of(book(5)));
        when(books.existsByIsbnAndIdNot("9780132350884", 5L)).thenReturn(true);
        assertThatThrownBy(() -> service.update(5L, request("9780132350884")))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void updateChangesFields() {
        Book existing = book(5);
        when(books.findById(5L)).thenReturn(Optional.of(existing));
        when(books.existsByIsbnAndIdNot("9780132350884", 5L)).thenReturn(false);
        stubReferences();
        when(books.save(existing)).thenReturn(existing);
        when(copies.countByBookIds(List.of(5L))).thenReturn(List.of(new BookCopyCount(5L, 1L, 1L)));

        BookDetail detail = service.update(5L, request("9780132350884"));

        assertThat(detail.publishYear()).isEqualTo(2008);
        assertThat(detail.description()).isEqualTo("Mô tả");
    }

    @Test
    void deleteWithBorrowedCopyThrowsConflict() {
        when(books.findById(5L)).thenReturn(Optional.of(book(5)));
        when(copies.existsByBookIdAndStatus(5L, CopyStatus.BORROWED)).thenReturn(true);
        assertThatThrownBy(() -> service.delete(5L)).isInstanceOf(ConflictException.class);
        verify(books, never()).delete(any());
    }

    @Test
    void deleteWithLoanHistoryThrowsConflict() {
        when(books.findById(5L)).thenReturn(Optional.of(book(5)));
        when(copies.existsByBookIdAndStatus(5L, CopyStatus.BORROWED)).thenReturn(false);
        when(loanItems.existsByCopyBookId(5L)).thenReturn(true);
        assertThatThrownBy(() -> service.delete(5L)).isInstanceOf(ConflictException.class);
        verify(copies, never()).deleteByBookId(any());
    }

    @Test
    void deleteRemovesCopiesBookAndCover() {
        Book b = book(5);
        b.setCoverFilename("book-5-old.jpg");
        when(books.findById(5L)).thenReturn(Optional.of(b));
        when(copies.existsByBookIdAndStatus(5L, CopyStatus.BORROWED)).thenReturn(false);
        when(loanItems.existsByCopyBookId(5L)).thenReturn(false);
        when(reservations.existsByBookId(5L)).thenReturn(false);

        service.delete(5L);

        verify(copies).deleteByBookId(5L);
        verify(books).delete(b);
        verify(coverStorage).delete("book-5-old.jpg");
    }

    @Test
    void uploadCoverReplacesAndDeletesOldFile() {
        Book b = book(5);
        b.setCoverFilename("book-5-old.jpg");
        MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", new byte[] {1});
        when(books.findById(5L)).thenReturn(Optional.of(b));
        when(coverStorage.store(5L, file)).thenReturn("book-5-new.png");

        CoverResponse response = service.uploadCover(5L, file);

        assertThat(response.coverUrl()).isEqualTo("/api/files/covers/book-5-new.png");
        assertThat(b.getCoverFilename()).isEqualTo("book-5-new.png");
        verify(books).save(b);
        verify(coverStorage).delete("book-5-old.jpg");
    }
}
