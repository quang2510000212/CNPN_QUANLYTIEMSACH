package vn.edu.hutech.thuvien.catalog.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import vn.edu.hutech.thuvien.catalog.entity.Author;
import vn.edu.hutech.thuvien.catalog.entity.Book;
import vn.edu.hutech.thuvien.catalog.entity.Category;
import vn.edu.hutech.thuvien.catalog.repository.BookCopyCount;
import vn.edu.hutech.thuvien.catalog.repository.BookCopyRepository;
import vn.edu.hutech.thuvien.catalog.repository.BookMatch;
import vn.edu.hutech.thuvien.catalog.repository.BookRepository;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.loan.repository.BookLoanCount;
import vn.edu.hutech.thuvien.loan.repository.BookLoanTotal;
import vn.edu.hutech.thuvien.loan.repository.LoanItemRepository;
import vn.edu.hutech.thuvien.reader.entity.Reader;
import vn.edu.hutech.thuvien.reader.repository.ReaderRepository;

@ExtendWith(MockitoExtension.class)
class RecommendationServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-12T03:00:00Z"),
            ZoneId.of("Asia/Ho_Chi_Minh"));

    @Mock
    BookRepository books;
    @Mock
    BookCopyRepository copies;
    @Mock
    LoanItemRepository loanItems;
    @Mock
    ReaderRepository readers;
    @Mock
    BookService bookService;

    RecommendationService service;

    @BeforeEach
    void setUp() {
        service = new RecommendationService(books, copies, loanItems, readers, bookService, CLOCK);
    }

    private static Book book(long id) {
        Book b = new Book();
        ReflectionTestUtils.setField(b, "id", id);
        b.setTitle("Sách " + id);
        return b;
    }

    private static BookSummary summary(long id) {
        return new BookSummary(id, "isbn" + id, "Sách " + id, List.of(), null, null, 2020, null, 1, 1);
    }

    @SuppressWarnings("unchecked")
    private void stubSummarize() {
        when(bookService.summarize(any())).thenAnswer(inv ->
                ((List<Book>) inv.getArgument(0)).stream().map(b -> summary(b.getId())).toList());
    }

    // ---- xếp hạng ----

    @Test
    void scoreWeightsAuthorOverCategoryOverAvailability() {
        assertThat(RecommendationService.score(true, false, 0, false)).isEqualTo(3.0);
        assertThat(RecommendationService.score(false, true, 0, false)).isEqualTo(2.0);
        assertThat(RecommendationService.score(true, true, 1.0, true)).isEqualTo(6.5);
    }

    @Test
    void rankCombinesAuthorCategoryPopularityAndAvailability() {
        List<BookMatch> pool = List.of(
                new BookMatch(1L, 1, 0),   // 3
                new BookMatch(2L, 0, 1),   // 2 + 1 (phổ biến nhất) + 0.5 (còn bản) = 3.5
                new BookMatch(3L, 1, 1),   // 3 + 2 + 0,5 (phổ biến 5/10) + 0,5 (còn bản) = 6
                new BookMatch(4L, 0, 1));  // 2
        Map<Long, Long> loans = Map.of(2L, 10L, 3L, 5L);
        Map<Long, Long> available = Map.of(2L, 2L, 3L, 1L);

        assertThat(RecommendationService.rank(pool, loans, available)).containsExactly(3L, 2L, 1L, 4L);
    }

    @Test
    void rankBreaksTiesByIdAndHandlesNoLoans() {
        List<BookMatch> pool = List.of(new BookMatch(9L, 0, 1), new BookMatch(5L, 0, 1));
        assertThat(RecommendationService.rank(pool, Map.of(), Map.of())).containsExactly(5L, 9L);
    }

    @Test
    void availableCopyOutranksUnavailableWhenOtherwiseEqual() {
        List<BookMatch> pool = List.of(new BookMatch(1L, 0, 1), new BookMatch(2L, 0, 1));
        assertThat(RecommendationService.rank(pool, Map.of(), Map.of(2L, 1L))).containsExactly(2L, 1L);
    }

    // ---- gợi ý cho độc giả ----

    @Test
    void recommendsFromHistoryExcludingBorrowedBooks() {
        Reader reader = new Reader();
        ReflectionTestUtils.setField(reader, "id", 5L);
        List<Long> history = List.of(1L, 2L);
        when(readers.findByKeycloakUserId("u1")).thenReturn(Optional.of(reader));
        when(loanItems.findBorrowedBookIdsByReaderId(5L)).thenReturn(history);
        when(books.findAuthorIdsByBookIds(history)).thenReturn(List.of(10L));
        when(books.findCategoryIdsByBookIds(history)).thenReturn(List.of(20L));
        when(books.findMatches(eq(List.of(10L)), eq(List.of(20L)), eq(history), any(Pageable.class)))
                .thenReturn(List.of(new BookMatch(3L, 1, 0), new BookMatch(4L, 0, 1), new BookMatch(5L, 0, 1)));
        when(loanItems.countLoansSince(eq(List.of(3L, 4L, 5L)), any(Instant.class)))
                .thenReturn(List.of(new BookLoanTotal(4L, 10L), new BookLoanTotal(5L, 2L)));
        when(copies.countByBookIds(List.of(3L, 4L, 5L))).thenReturn(List.of(
                new BookCopyCount(3L, 1L, 0L), new BookCopyCount(4L, 2L, 1L), new BookCopyCount(5L, 1L, 0L)));
        when(books.findByIdIn(any())).thenReturn(List.of(book(3), book(4)));
        stubSummarize();

        List<BookSummary> result = service.recommendFor("u1", 2);

        // điểm: sách 4 = 2 + 1 + 0,5 = 3,5; sách 3 = 3; sách 5 = 2 + 0,2 = 2,2
        assertThat(result).extracting(BookSummary::id).containsExactly(4L, 3L);
    }

    @Test
    void newcomerGetsMostBorrowedThenNewestBooks() {
        when(readers.findByKeycloakUserId("u2")).thenReturn(Optional.empty());
        when(loanItems.findTopBorrowedBooks(any(Pageable.class)))
                .thenReturn(List.of(new BookLoanCount(7L, "A", 5L), new BookLoanCount(8L, "B", 3L)));
        when(books.findByIdNotInOrderByCreatedAtDescIdDesc(any(), any(Pageable.class))).thenReturn(List.of(book(9)));
        when(books.findByIdIn(any())).thenReturn(List.of(book(9), book(8), book(7)));
        stubSummarize();

        List<BookSummary> result = service.recommendFor("u2", 3);

        assertThat(result).extracting(BookSummary::id).containsExactly(7L, 8L, 9L);
    }

    // ---- sách tương tự ----

    @Test
    void similarReturnsMatchesInDatabaseOrderAndExcludesItself() {
        Book base = book(1);
        Author author = new Author();
        author.setId(10L);
        base.getAuthors().add(author);
        Category category = new Category();
        category.setId(20L);
        base.setCategory(category);
        when(books.findById(1L)).thenReturn(Optional.of(base));
        when(books.findMatches(eq(List.of(10L)), eq(List.of(20L)), eq(List.of(1L)), any(Pageable.class)))
                .thenReturn(List.of(new BookMatch(6L, 1, 1), new BookMatch(3L, 0, 1)));
        when(books.findByIdIn(any())).thenReturn(List.of(book(3), book(6)));
        stubSummarize();

        assertThat(service.similar(1L, 6)).extracting(BookSummary::id).containsExactly(6L, 3L);
    }

    @Test
    void similarOfUnknownBookIsNotFound() {
        when(books.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.similar(99L, 6)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void rejectsOutOfRangeLimit() {
        assertThatThrownBy(() -> service.recommendFor("u1", 0)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.similar(1L, 51)).isInstanceOf(BusinessException.class);
    }
}
