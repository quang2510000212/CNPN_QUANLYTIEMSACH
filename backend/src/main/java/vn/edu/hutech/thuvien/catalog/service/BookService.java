package vn.edu.hutech.thuvien.catalog.service;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import vn.edu.hutech.thuvien.audit.Audited;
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
import vn.edu.hutech.thuvien.catalog.web.BookRequest;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.exception.ConflictException;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.common.web.PageResponse;
import vn.edu.hutech.thuvien.loan.repository.LoanItemRepository;
import vn.edu.hutech.thuvien.loan.repository.ReservationRepository;

/** Đầu sách: CRUD, ảnh bìa, đếm bản sao (tổng / còn sẵn) từ book_copies. */
@Service
public class BookService {

    static final String COVER_URL_PREFIX = "/api/files/covers/";
    static final int MAX_PAGE_SIZE = 100;
    static final String DEFAULT_SORT = "title,asc";
    /** Tên trường sắp xếp cho phép (theo tên thuộc tính của Book). */
    private static final Set<String> SORT_FIELDS = Set.of("title", "publishYear", "createdAt");

    private final BookRepository books;
    private final BookCopyRepository copies;
    private final CategoryRepository categories;
    private final PublisherRepository publishers;
    private final AuthorRepository authors;
    private final LoanItemRepository loanItems;
    private final ReservationRepository reservations;
    private final CoverStorage coverStorage;

    public BookService(BookRepository books, BookCopyRepository copies, CategoryRepository categories,
                       PublisherRepository publishers, AuthorRepository authors, LoanItemRepository loanItems,
                       ReservationRepository reservations, CoverStorage coverStorage) {
        this.books = books;
        this.copies = copies;
        this.categories = categories;
        this.publishers = publishers;
        this.authors = authors;
        this.loanItems = loanItems;
        this.reservations = reservations;
        this.coverStorage = coverStorage;
    }

    /**
     * Tra cứu sách: lọc theo criteria, phân trang, sắp xếp ("trường,asc|desc"; trường: title, publishYear, createdAt).
     * Đếm bản sao của cả trang bằng một query gom nhóm theo book_id.
     */
    @Transactional(readOnly = true)
    public PageResponse<BookSummary> search(BookSearchCriteria criteria, int page, int size, String sort) {
        Pageable pageable = toPageable(page, size, sort);
        Page<Book> result = books.findAll(BookSpecifications.search(criteria), pageable);
        Map<Long, BookCopyCount> counts = countsFor(result.getContent().stream().map(Book::getId).toList());
        return PageResponse.of(result, book -> toSummary(book, counts));
    }

    static Pageable toPageable(int page, int size, String sort) {
        if (page < 0) {
            throw new BusinessException("Số trang phải từ 0 trở lên");
        }
        if (size < 1) {
            throw new BusinessException("Kích thước trang phải từ 1 trở lên");
        }
        String[] parts = (sort == null || sort.isBlank() ? DEFAULT_SORT : sort).split(",");
        String field = parts[0].trim();
        if (!SORT_FIELDS.contains(field)) {
            throw new BusinessException("Chỉ được sắp xếp theo: title, publishYear, createdAt");
        }
        String direction = parts.length > 1 ? parts[1].trim().toLowerCase() : "asc";
        if (!direction.equals("asc") && !direction.equals("desc")) {
            throw new BusinessException("Chiều sắp xếp phải là asc hoặc desc");
        }
        Sort order = Sort.by(direction.equals("desc") ? Sort.Direction.DESC : Sort.Direction.ASC, field)
                .and(Sort.by("id")); // thứ tự phụ để phân trang ổn định
        return PageRequest.of(page, Math.min(size, MAX_PAGE_SIZE), order);
    }

    @Transactional(readOnly = true)
    public BookDetail get(Long id) {
        return toDetail(find(id));
    }

    @Audited(action = "CREATE", entityType = "BOOK")
    @Transactional
    public BookDetail create(BookRequest request) {
        String isbn = request.isbn().trim();
        if (books.existsByIsbn(isbn)) {
            throw new ConflictException("ISBN " + isbn + " đã tồn tại");
        }
        Book book = new Book();
        apply(book, request, isbn);
        return toDetail(books.save(book));
    }

    @Audited(action = "UPDATE", entityType = "BOOK")
    @Transactional
    public BookDetail update(Long id, BookRequest request) {
        Book book = find(id);
        String isbn = request.isbn().trim();
        if (books.existsByIsbnAndIdNot(isbn, id)) {
            throw new ConflictException("ISBN " + isbn + " đã tồn tại");
        }
        apply(book, request, isbn);
        return toDetail(books.save(book));
    }

    @Audited(action = "DELETE", entityType = "BOOK")
    @Transactional
    public void delete(Long id) {
        Book book = find(id);
        if (copies.existsByBookIdAndStatus(id, CopyStatus.BORROWED)) {
            throw new ConflictException("Không thể xóa sách \"" + book.getTitle() + "\" vì còn bản sao đang được mượn");
        }
        if (loanItems.existsByCopyBookId(id) || reservations.existsByBookId(id)) {
            throw new ConflictException("Không thể xóa sách \"" + book.getTitle()
                    + "\" vì đã có lịch sử mượn hoặc đặt trước");
        }
        copies.deleteByBookId(id);
        books.delete(book);
        if (book.getCoverFilename() != null) {
            coverStorage.delete(book.getCoverFilename());
        }
    }

    @Audited(action = "UPDATE", entityType = "BOOK")
    @Transactional
    public CoverResponse uploadCover(Long id, MultipartFile file) {
        Book book = find(id);
        String oldFilename = book.getCoverFilename();
        String newFilename = coverStorage.store(id, file);
        book.setCoverFilename(newFilename);
        books.save(book);
        if (oldFilename != null) {
            coverStorage.delete(oldFilename);
        }
        return new CoverResponse(coverUrl(newFilename));
    }

    // ---- dùng chung với phần tra cứu / bản sao ----

    Book find(Long id) {
        return books.findById(id).orElseThrow(() -> new NotFoundException("Không tìm thấy sách"));
    }

    BookDetail toDetail(Book book) {
        BookCopyCount count = countsFor(List.of(book.getId())).get(book.getId());
        return new BookDetail(book.getId(), book.getIsbn(), book.getTitle(), authorRefs(book),
                IdName.of(book.getCategory()), IdName.of(book.getPublisher()), book.getPublishYear(),
                coverUrl(book.getCoverFilename()), total(count), available(count), book.getDescription(),
                book.getPrice(), book.getCreatedAt(), book.getUpdatedAt());
    }

    /** Dựng BookSummary cho danh sách sách (giữ nguyên thứ tự), đếm bản sao bằng một query gom nhóm. */
    @Transactional(readOnly = true)
    public List<BookSummary> summarize(List<Book> list) {
        Map<Long, BookCopyCount> counts = countsFor(list.stream().map(Book::getId).toList());
        return list.stream().map(book -> toSummary(book, counts)).toList();
    }

    BookSummary toSummary(Book book, Map<Long, BookCopyCount> counts) {
        BookCopyCount count = counts.get(book.getId());
        return new BookSummary(book.getId(), book.getIsbn(), book.getTitle(), authorRefs(book),
                IdName.of(book.getCategory()), IdName.of(book.getPublisher()), book.getPublishYear(),
                coverUrl(book.getCoverFilename()), total(count), available(count));
    }

    /** Một query gom nhóm theo book_id cho cả danh sách. */
    Map<Long, BookCopyCount> countsFor(Collection<Long> bookIds) {
        if (bookIds.isEmpty()) {
            return Map.of();
        }
        return copies.countByBookIds(bookIds).stream()
                .collect(Collectors.toMap(BookCopyCount::bookId, Function.identity()));
    }

    /** /api/files/covers/{filename}, hoặc null nếu sách chưa có ảnh bìa. */
    public static String coverUrl(String filename) {
        return filename == null ? null : COVER_URL_PREFIX + filename;
    }

    private static long total(BookCopyCount count) {
        return count == null || count.total() == null ? 0 : count.total();
    }

    private static long available(BookCopyCount count) {
        return count == null || count.available() == null ? 0 : count.available();
    }

    private static List<IdName> authorRefs(Book book) {
        return book.getAuthors().stream()
                .sorted(Comparator.comparing(Author::getName, String.CASE_INSENSITIVE_ORDER))
                .map(IdName::of)
                .toList();
    }

    private void apply(Book book, BookRequest request, String isbn) {
        Category category = categories.findById(request.categoryId())
                .orElseThrow(() -> new BusinessException("Thể loại không tồn tại"));
        Publisher publisher = publishers.findById(request.publisherId())
                .orElseThrow(() -> new BusinessException("Nhà xuất bản không tồn tại"));
        Set<Long> authorIds = new LinkedHashSet<>(request.authorIds());
        List<Author> found = authors.findAllById(authorIds);
        if (new HashSet<>(found.stream().map(Author::getId).toList()).size() != authorIds.size()) {
            throw new BusinessException("Có tác giả không tồn tại");
        }
        book.setIsbn(isbn);
        book.setTitle(request.title().trim());
        book.setCategory(category);
        book.setPublisher(publisher);
        book.setAuthors(new LinkedHashSet<>(found));
        book.setPublishYear(request.publishYear());
        book.setDescription(request.description() == null || request.description().isBlank()
                ? null : request.description().trim());
        book.setPrice(request.price() == null ? 0 : request.price());
    }
}
