package vn.edu.hutech.thuvien.loan.service;

import java.time.Clock;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.hutech.thuvien.audit.Audited;
import vn.edu.hutech.thuvien.catalog.entity.Book;
import vn.edu.hutech.thuvien.catalog.entity.BookCopy;
import vn.edu.hutech.thuvien.catalog.entity.CopyStatus;
import vn.edu.hutech.thuvien.catalog.repository.BookCopyRepository;
import vn.edu.hutech.thuvien.catalog.repository.BookRepository;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.common.web.PageResponse;
import vn.edu.hutech.thuvien.loan.entity.Reservation;
import vn.edu.hutech.thuvien.loan.entity.ReservationStatus;
import vn.edu.hutech.thuvien.loan.repository.LoanItemRepository;
import vn.edu.hutech.thuvien.loan.repository.ReservationRepository;
import vn.edu.hutech.thuvien.reader.entity.Reader;
import vn.edu.hutech.thuvien.reader.repository.ReaderRepository;

/** Đặt trước sách và hàng đợi: độc giả đặt/hủy của mình, thủ thư xem toàn bộ. */
@Service
public class ReservationService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<ReservationStatus> ACTIVE = Set.of(ReservationStatus.WAITING, ReservationStatus.READY);

    private final ReservationRepository reservations;
    private final BookRepository books;
    private final ReaderRepository readers;
    private final BookCopyRepository copies;
    private final LoanItemRepository loanItems;
    private final ReservationQueueService queue;
    private final Clock clock;

    public ReservationService(ReservationRepository reservations, BookRepository books, ReaderRepository readers,
                              BookCopyRepository copies, LoanItemRepository loanItems,
                              ReservationQueueService queue, Clock clock) {
        this.reservations = reservations;
        this.books = books;
        this.readers = readers;
        this.copies = copies;
        this.loanItems = loanItems;
        this.queue = queue;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> listMine(Long readerId) {
        List<Reservation> mine = reservations.findByReaderIdWithDetails(readerId);
        Map<Long, Integer> positions = queuePositions(mine);
        return mine.stream().map(r -> ReservationResponse.of(r, positions.get(r.getId()))).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<ReservationResponse> search(ReservationStatus status, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id")));
        Page<Reservation> result = status == null
                ? reservations.findAllWithDetails(pageable)
                : reservations.findByStatusWithDetails(status, pageable);
        Map<Long, Integer> positions = queuePositions(result.getContent());
        return PageResponse.of(result, r -> ReservationResponse.of(r, positions.get(r.getId())));
    }

    @Audited(action = "RESERVE", entityType = "RESERVATION")
    @Transactional
    public ReservationResponse create(Long readerId, Long bookId) {
        Reader reader = readers.findById(readerId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy hồ sơ độc giả"));
        Book book = books.findById(bookId).orElseThrow(() -> new NotFoundException("Không tìm thấy sách"));
        if (copies.existsByBookIdAndStatus(bookId, CopyStatus.AVAILABLE)) {
            throw new BusinessException("Sách vẫn còn bản sẵn sàng, bạn có thể đến thư viện mượn trực tiếp");
        }
        if (reservations.existsByBookIdAndReaderIdAndStatusIn(bookId, readerId, ACTIVE)) {
            throw new BusinessException("Bạn đã đặt trước sách này");
        }
        if (loanItems.countActiveByReaderIdAndBookId(readerId, bookId) > 0) {
            throw new BusinessException("Bạn đang mượn sách này nên không thể đặt trước");
        }
        Reservation reservation = new Reservation();
        reservation.setBook(book);
        reservation.setReader(reader);
        reservation.setStatus(ReservationStatus.WAITING);
        reservation.setCreatedAt(clock.instant());
        reservations.save(reservation);
        Map<Long, Integer> positions = queuePositions(List.of(reservation));
        return ReservationResponse.of(reservation, positions.get(reservation.getId()));
    }

    /** Hủy đặt trước của chính độc giả; hủy READY thì nhả bản sao cho người kế tiếp hoặc về AVAILABLE. */
    @Audited(action = "CANCEL", entityType = "RESERVATION")
    @Transactional
    public void cancel(Long id, Long readerId) {
        Reservation reservation = reservations.findByIdAndReaderId(id, readerId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy đặt trước"));
        ReservationStatus before = reservation.getStatus();
        if (!ACTIVE.contains(before)) {
            throw new BusinessException("Đặt trước này không còn hiệu lực nên không thể hủy");
        }
        reservation.setStatus(ReservationStatus.CANCELLED);
        reservations.save(reservation);
        if (before == ReservationStatus.READY) {
            releaseHeldCopy(reservation.getBook().getId());
        }
    }

    /** Nhả một bản sao RESERVED của đầu sách (các bản sao cùng đầu sách có thể thay thế nhau). */
    public void releaseHeldCopy(Long bookId) {
        List<BookCopy> held = copies.findByBookIdAndStatusOrderById(bookId, CopyStatus.RESERVED);
        if (!held.isEmpty()) {
            queue.releaseCopy(held.get(0));
        }
    }

    /** Vị trí hàng đợi (từ 1) của các đặt trước WAITING trong danh sách, theo created_at rồi id. */
    private Map<Long, Integer> queuePositions(Collection<Reservation> list) {
        Set<Long> bookIds = list.stream().filter(r -> r.getStatus() == ReservationStatus.WAITING)
                .map(r -> r.getBook().getId()).collect(Collectors.toSet());
        if (bookIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, Integer> counters = new HashMap<>();
        Map<Long, Integer> positions = new HashMap<>();
        for (Reservation waiting : reservations.findQueueByBookIds(bookIds, ReservationStatus.WAITING)) {
            positions.put(waiting.getId(), counters.merge(waiting.getBook().getId(), 1, Integer::sum));
        }
        return positions;
    }
}
