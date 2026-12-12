package vn.edu.hutech.thuvien.catalog.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import vn.edu.hutech.thuvien.catalog.entity.Author;
import vn.edu.hutech.thuvien.catalog.entity.Book;
import vn.edu.hutech.thuvien.catalog.entity.Category;
import vn.edu.hutech.thuvien.catalog.entity.Publisher;
import vn.edu.hutech.thuvien.catalog.repository.AuthorRepository;
import vn.edu.hutech.thuvien.catalog.repository.BookCopyCount;
import vn.edu.hutech.thuvien.catalog.repository.BookCopyRepository;
import vn.edu.hutech.thuvien.catalog.repository.BookRepository;
import vn.edu.hutech.thuvien.catalog.repository.CategoryRepository;
import vn.edu.hutech.thuvien.catalog.repository.PublisherRepository;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.web.PageResponse;
import vn.edu.hutech.thuvien.loan.repository.LoanItemRepository;
import vn.edu.hutech.thuvien.loan.repository.ReservationRepository;

/** Tra cứu sách: chuẩn hóa từ khóa, phân trang/sắp xếp, đếm bản sao gom nhóm. */
@ExtendWith(MockitoExtension.class)
class BookSearchTest {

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

    private static final BookSearchCriteria NO_FILTER = new BookSearchCriteria(null, null, null, null, null, null, false);

    private static Book book(long id, String title) {
        Category category = new Category();
        category.setName("Tin học");
        Publisher publisher = new Publisher();
        publisher.setName("NXB Trẻ");
        Author author = new Author();
        author.setName("Tác giả " + id);
        Book b = new Book();
        b.setId(id);
        b.setTitle(title);
        b.setIsbn("97800000000" + id);
        b.setCategory(category);
        b.setPublisher(publisher);
        b.getAuthors().add(author);
        return b;
    }

    @Test
    void normalizeStripsVietnameseDiacriticsAndCase() {
        assertThat(BookSpecifications.normalize("  Lập Trình Đẹp  ")).isEqualTo("lap trinh dep");
        assertThat(BookSpecifications.normalize("Nguyễn Nhật Ánh")).isEqualTo("nguyen nhat anh");
        assertThat(BookSpecifications.normalize(null)).isEmpty();
        assertThat(BookSpecifications.normalize("   ")).isEmpty();
    }

    @Test
    void likePatternEscapesWildcards() {
        assertThat(BookSpecifications.likePattern("50%_off")).isEqualTo("%50\\%\\_off%");
        assertThat(BookSpecifications.likePattern("a\\b")).isEqualTo("%a\\\\b%");
    }

    @Test
    void specificationIsBuiltForAllFilters() {
        Specification<Book> spec = BookSpecifications.search(
                new BookSearchCriteria("java", 1L, 2L, 3L, 2000, 2020, true));
        assertThat(spec).isNotNull();
    }

    @Test
    @SuppressWarnings("unchecked")
    void searchCountsCopiesWithOneGroupedQueryForWholePage() {
        List<Book> content = List.of(book(1, "A"), book(2, "B"));
        Pageable pageable = PageRequest.of(0, 20);
        Page<Book> page = new PageImpl<>(content, pageable, 2);
        when(books.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);
        when(copies.countByBookIds(List.of(1L, 2L)))
                .thenReturn(List.of(new BookCopyCount(1L, 3L, 2L)));

        PageResponse<BookSummary> result = service.search(NO_FILTER, 0, 20, "title,asc");

        assertThat(result.content()).hasSize(2);
        assertThat(result.content().get(0).totalCopies()).isEqualTo(3);
        assertThat(result.content().get(0).availableCopies()).isEqualTo(2);
        assertThat(result.content().get(1).totalCopies()).isZero();
        assertThat(result.totalElements()).isEqualTo(2);
        verify(copies).countByBookIds(List.of(1L, 2L));
    }

    @Test
    @SuppressWarnings("unchecked")
    void searchEmptyPageSkipsCountQuery() {
        when(books.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<Book>(List.of(), PageRequest.of(0, 20), 0));

        PageResponse<BookSummary> result = service.search(NO_FILTER, 0, 20, "title,asc");

        assertThat(result.content()).isEmpty();
        assertThat(result.totalPages()).isZero();
        org.mockito.Mockito.verifyNoInteractions(copies);
    }

    @Test
    @SuppressWarnings("unchecked")
    void searchUsesRequestedSortAndCapsSizeAt100() {
        when(books.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<Book>(List.of(), PageRequest.of(0, 100), 0));

        service.search(NO_FILTER, 2, 500, "publishYear,desc");

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(books).findAll(any(Specification.class), captor.capture());
        Pageable pageable = captor.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(2);
        assertThat(pageable.getPageSize()).isEqualTo(100);
        assertThat(pageable.getSort().getOrderFor("publishYear").getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThat(pageable.getSort().getOrderFor("id")).isNotNull();
    }

    @Test
    void defaultSortIsTitleAscending() {
        Pageable pageable = BookService.toPageable(0, 20, null);
        assertThat(pageable.getSort().getOrderFor("title").getDirection()).isEqualTo(Sort.Direction.ASC);
        assertThat(BookService.toPageable(0, 20, "createdAt").getSort().getOrderFor("createdAt").isAscending())
                .isTrue();
    }

    @Test
    void invalidSortFieldDirectionPageOrSizeThrowBusiness() {
        assertThatThrownBy(() -> BookService.toPageable(0, 20, "price,asc")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> BookService.toPageable(0, 20, "title,up")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> BookService.toPageable(-1, 20, "title")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> BookService.toPageable(0, 0, "title")).isInstanceOf(BusinessException.class);
    }
}
