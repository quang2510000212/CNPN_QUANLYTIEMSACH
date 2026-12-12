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

import vn.edu.hutech.thuvien.catalog.entity.Book;
import vn.edu.hutech.thuvien.catalog.entity.BookCopy;
import vn.edu.hutech.thuvien.catalog.entity.CopyStatus;
import vn.edu.hutech.thuvien.catalog.repository.BookCopyRepository;
import vn.edu.hutech.thuvien.catalog.repository.BookRepository;
import vn.edu.hutech.thuvien.catalog.service.CopyResponse;
import vn.edu.hutech.thuvien.catalog.service.CopyService;
import vn.edu.hutech.thuvien.catalog.web.CreateCopyRequest;
import vn.edu.hutech.thuvien.catalog.web.UpdateCopyRequest;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.exception.ConflictException;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.loan.repository.LoanItemRepository;

@ExtendWith(MockitoExtension.class)
class CopyServiceTest {

    @Mock
    BookRepository books;
    @Mock
    BookCopyRepository copies;
    @Mock
    LoanItemRepository loanItems;

    CopyService service;

    @BeforeEach
    void setUp() {
        service = new CopyService(books, copies, loanItems);
    }

    private static Book book(long id) {
        Book b = new Book();
        b.setId(id);
        return b;
    }

    private static BookCopy copy(long id, CopyStatus status) {
        BookCopy c = new BookCopy();
        c.setId(id);
        c.setBook(book(5));
        c.setBarcode("BC" + id);
        c.setShelfLocation("A1");
        c.setStatus(status);
        return c;
    }

    @Test
    void listUnknownBookThrowsNotFound() {
        when(books.existsById(9L)).thenReturn(false);
        assertThatThrownBy(() -> service.list(9L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void listReturnsCopies() {
        when(books.existsById(5L)).thenReturn(true);
        when(copies.findByBookIdOrderByBarcode(5L)).thenReturn(List.of(copy(1, CopyStatus.AVAILABLE)));
        List<CopyResponse> result = service.list(5L);
        assertThat(result).hasSize(1);
        assertThat(result.get(0).bookId()).isEqualTo(5L);
        assertThat(result.get(0).status()).isEqualTo(CopyStatus.AVAILABLE);
    }

    @Test
    void createDefaultsToAvailableAndTrims() {
        when(books.findById(5L)).thenReturn(Optional.of(book(5)));
        when(copies.existsByBarcode("BC100")).thenReturn(false);
        when(copies.save(any(BookCopy.class))).thenAnswer(inv -> {
            BookCopy c = inv.getArgument(0);
            c.setId(100L);
            return c;
        });

        CopyResponse response = service.create(5L, new CreateCopyRequest(" BC100 ", "  "));

        assertThat(response.id()).isEqualTo(100L);
        assertThat(response.barcode()).isEqualTo("BC100");
        assertThat(response.shelfLocation()).isNull();
        assertThat(response.status()).isEqualTo(CopyStatus.AVAILABLE);
    }

    @Test
    void createDuplicateBarcodeThrowsConflict() {
        when(books.findById(5L)).thenReturn(Optional.of(book(5)));
        when(copies.existsByBarcode("BC100")).thenReturn(true);
        assertThatThrownBy(() -> service.create(5L, new CreateCopyRequest("BC100", "A1")))
                .isInstanceOf(ConflictException.class);
        verify(copies, never()).save(any());
    }

    @Test
    void createForUnknownBookThrowsNotFound() {
        when(books.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.create(9L, new CreateCopyRequest("BC1", null)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void updateChangesShelfAndStatus() {
        BookCopy c = copy(1, CopyStatus.AVAILABLE);
        when(copies.findById(1L)).thenReturn(Optional.of(c));
        when(copies.save(c)).thenReturn(c);

        CopyResponse response = service.update(1L, new UpdateCopyRequest("B2", CopyStatus.DAMAGED));

        assertThat(response.shelfLocation()).isEqualTo("B2");
        assertThat(response.status()).isEqualTo(CopyStatus.DAMAGED);
    }

    @Test
    void updateToBorrowedByHandThrowsBusiness() {
        when(copies.findById(1L)).thenReturn(Optional.of(copy(1, CopyStatus.AVAILABLE)));
        assertThatThrownBy(() -> service.update(1L, new UpdateCopyRequest("A1", CopyStatus.BORROWED)))
                .isInstanceOf(BusinessException.class);
        verify(copies, never()).save(any());
    }

    @Test
    void updateAwayFromBorrowedThrowsBusiness() {
        when(copies.findById(1L)).thenReturn(Optional.of(copy(1, CopyStatus.BORROWED)));
        assertThatThrownBy(() -> service.update(1L, new UpdateCopyRequest("A1", CopyStatus.AVAILABLE)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void updateShelfOfBorrowedCopyKeepingStatusIsAllowed() {
        BookCopy c = copy(1, CopyStatus.BORROWED);
        when(copies.findById(1L)).thenReturn(Optional.of(c));
        when(copies.save(c)).thenReturn(c);

        CopyResponse response = service.update(1L, new UpdateCopyRequest("C3", CopyStatus.BORROWED));

        assertThat(response.shelfLocation()).isEqualTo("C3");
        assertThat(response.status()).isEqualTo(CopyStatus.BORROWED);
    }

    @Test
    void deleteBorrowedThrowsConflict() {
        when(copies.findById(1L)).thenReturn(Optional.of(copy(1, CopyStatus.BORROWED)));
        assertThatThrownBy(() -> service.delete(1L)).isInstanceOf(ConflictException.class);
        verify(copies, never()).delete(any());
    }

    @Test
    void deleteWithLoanHistoryThrowsConflict() {
        when(copies.findById(1L)).thenReturn(Optional.of(copy(1, CopyStatus.AVAILABLE)));
        when(loanItems.existsByCopyId(1L)).thenReturn(true);
        assertThatThrownBy(() -> service.delete(1L)).isInstanceOf(ConflictException.class);
    }

    @Test
    void deleteAvailableCopyRemovesIt() {
        BookCopy c = copy(1, CopyStatus.AVAILABLE);
        when(copies.findById(1L)).thenReturn(Optional.of(c));
        when(loanItems.existsByCopyId(1L)).thenReturn(false);
        service.delete(1L);
        verify(copies).delete(c);
    }
}
