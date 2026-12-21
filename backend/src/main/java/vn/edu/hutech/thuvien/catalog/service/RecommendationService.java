package vn.edu.hutech.thuvien.catalog.service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.hutech.thuvien.catalog.entity.Author;
import vn.edu.hutech.thuvien.catalog.entity.Book;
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

/**
 * Gợi ý sách theo nội dung (content-based), không cần dữ liệu của độc giả khác.
 *
 * <p><b>Gợi ý cho độc giả</b> ({@link #recommendFor}): lấy tập sách độc giả đã từng mượn (cả đã trả), rút ra tập tác giả
 * và tập thể loại của chúng. Ứng viên là sách chưa mượn có trùng ít nhất một tác giả hoặc một thể loại trong hai tập
 * đó (một truy vấn gom nhóm, lấy tối đa {@value #POOL_SIZE} ứng viên, trùng tác giả xếp trước). Điểm mỗi ứng viên:
 * <pre>
 *   điểm = 3 × (trùng tác giả: 1 hoặc 0) + 2 × (trùng thể loại: 1 hoặc 0)
 *          + độ phổ biến chuẩn hóa (số lượt mượn 90 ngày gần đây / số lượt lớn nhất trong nhóm ứng viên, từ 0 đến 1)
 *          + 0,5 nếu còn ít nhất một bản sao AVAILABLE
 * </pre>
 * Sắp xếp giảm dần theo điểm, hòa thì theo id nhỏ trước. Thiếu thì bù bằng sách mượn nhiều nhất rồi sách mới nhất
 * (vẫn loại sách đã mượn). Độc giả chưa có lịch sử, hoặc người dùng không phải độc giả, nhận danh sách sách được
 * mượn nhiều nhất (bù bằng sách mới nhất nếu chưa đủ).
 *
 * <p><b>Sách tương tự</b> ({@link #similar}): sách khác cùng tác giả xếp trước, rồi sách cùng thể loại.
 */
@Service
public class RecommendationService {

    static final double WEIGHT_AUTHOR = 3.0;
    static final double WEIGHT_CATEGORY = 2.0;
    static final double WEIGHT_AVAILABLE = 0.5;
    static final int POOL_SIZE = 200;
    static final int POPULARITY_DAYS = 90;
    static final int MAX_LIMIT = 50;

    private final BookRepository books;
    private final BookCopyRepository copies;
    private final LoanItemRepository loanItems;
    private final ReaderRepository readers;
    private final BookService bookService;
    private final Clock clock;

    public RecommendationService(BookRepository books, BookCopyRepository copies, LoanItemRepository loanItems,
                                 ReaderRepository readers, BookService bookService, Clock clock) {
        this.books = books;
        this.copies = copies;
        this.loanItems = loanItems;
        this.readers = readers;
        this.bookService = bookService;
        this.clock = clock;
    }

    /** Gợi ý cho người dùng có Keycloak user id {@code userId} (có thể không phải độc giả). */
    @Transactional(readOnly = true)
    public List<BookSummary> recommendFor(String userId, int limit) {
        checkLimit(limit);
        List<Long> history = readers.findByKeycloakUserId(userId)
                .map(Reader::getId)
                .map(loanItems::findBorrowedBookIdsByReaderId)
                .orElse(List.of());
        if (history.isEmpty()) {
            return load(fill(List.of(), Set.of(), limit));
        }

        List<Long> authorIds = books.findAuthorIdsByBookIds(history);
        List<Long> categoryIds = books.findCategoryIdsByBookIds(history);
        List<BookMatch> pool = books.findMatches(orSentinel(authorIds), orSentinel(categoryIds), history,
                PageRequest.of(0, POOL_SIZE));

        List<Long> ranked = List.of();
        if (!pool.isEmpty()) {
            List<Long> poolIds = pool.stream().map(BookMatch::bookId).toList();
            Instant since = clock.instant().minus(POPULARITY_DAYS, ChronoUnit.DAYS);
            Map<Long, Long> popularity = loanItems.countLoansSince(poolIds, since).stream()
                    .collect(Collectors.toMap(BookLoanTotal::bookId, BookLoanTotal::count, Long::sum));
            Map<Long, Long> available = copies.countByBookIds(poolIds).stream()
                    .collect(Collectors.toMap(BookCopyCount::bookId, c -> c.available() == null ? 0L : c.available()));
            ranked = rank(pool, popularity, available).stream().limit(limit).toList();
        }
        return load(fill(ranked, new HashSet<>(history), limit));
    }

    /** Sách tương tự: cùng tác giả trước, rồi cùng thể loại, loại chính nó. 404 nếu sách không tồn tại. */
    @Transactional(readOnly = true)
    public List<BookSummary> similar(Long bookId, int limit) {
        checkLimit(limit);
        Book book = books.findById(bookId).orElseThrow(() -> new NotFoundException("Không tìm thấy sách"));
        List<Long> authorIds = book.getAuthors().stream().map(Author::getId).toList();
        List<Long> ids = books.findMatches(orSentinel(authorIds), List.of(book.getCategory().getId()),
                List.of(bookId), PageRequest.of(0, limit)).stream().map(BookMatch::bookId).toList();
        return load(ids);
    }

    // ---- thuật toán xếp hạng (thuần, dễ kiểm thử) ----

    /** Điểm của một ứng viên; {@code popularity} đã chuẩn hóa về 0..1. */
    static double score(boolean sameAuthor, boolean sameCategory, double popularity, boolean available) {
        return (sameAuthor ? WEIGHT_AUTHOR : 0) + (sameCategory ? WEIGHT_CATEGORY : 0) + popularity
                + (available ? WEIGHT_AVAILABLE : 0);
    }

    /**
     * Xếp hạng ứng viên theo điểm giảm dần (hòa thì id nhỏ trước).
     *
     * @param loansRecent số lượt mượn gần đây theo id sách (thiếu = 0)
     * @param availableCopies số bản AVAILABLE theo id sách (thiếu = 0)
     */
    static List<Long> rank(List<BookMatch> pool, Map<Long, Long> loansRecent, Map<Long, Long> availableCopies) {
        long maxLoans = loansRecent.values().stream().mapToLong(Long::longValue).max().orElse(0);
        record Scored(Long bookId, double score) {
        }
        return pool.stream()
                .map(m -> {
                    double popularity = maxLoans == 0 ? 0 : (double) loansRecent.getOrDefault(m.bookId(), 0L) / maxLoans;
                    boolean available = availableCopies.getOrDefault(m.bookId(), 0L) > 0;
                    return new Scored(m.bookId(), score(m.hasSameAuthor(), m.hasSameCategory(), popularity, available));
                })
                .sorted(Comparator.<Scored>comparingDouble(Scored::score).reversed().thenComparing(Scored::bookId))
                .map(Scored::bookId)
                .toList();
    }

    // ---- hỗ trợ ----

    /** Bù cho đủ {@code limit}: sách mượn nhiều nhất, rồi sách mới nhất; luôn loại {@code excluded} và sách đã chọn. */
    private List<Long> fill(List<Long> chosen, Collection<Long> excluded, int limit) {
        List<Long> result = new ArrayList<>(chosen);
        if (result.size() >= limit) {
            return result;
        }
        Set<Long> skip = new HashSet<>(excluded);
        skip.addAll(result);
        for (BookLoanCount top : loanItems.findTopBorrowedBooks(PageRequest.of(0, limit + skip.size()))) {
            if (result.size() >= limit) {
                break;
            }
            if (skip.add(top.bookId())) {
                result.add(top.bookId());
            }
        }
        if (result.size() < limit) {
            books.findByIdNotInOrderByCreatedAtDescIdDesc(orSentinel(skip), PageRequest.of(0, limit - result.size()))
                    .forEach(b -> result.add(b.getId()));
        }
        return result;
    }

    /** BookSummary theo đúng thứ tự {@code ids}. */
    private List<BookSummary> load(List<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        Map<Long, Book> byId = books.findByIdIn(ids).stream().collect(Collectors.toMap(Book::getId, Function.identity()));
        return bookService.summarize(ids.stream().map(byId::get).filter(b -> b != null).toList());
    }

    /** Tham số IN không được rỗng: dùng id không tồn tại (-1) thay cho tập rỗng. */
    private static List<Long> orSentinel(Collection<Long> ids) {
        return ids.isEmpty() ? List.of(-1L) : new ArrayList<>(ids);
    }

    private static void checkLimit(int limit) {
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new BusinessException("Số lượng phải từ 1 đến " + MAX_LIMIT);
        }
    }
}
