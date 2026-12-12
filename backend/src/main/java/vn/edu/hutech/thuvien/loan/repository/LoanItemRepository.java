package vn.edu.hutech.thuvien.loan.repository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.hutech.thuvien.loan.entity.LoanItem;

public interface LoanItemRepository extends JpaRepository<LoanItem, Long> {

    @Query("select count(i) from LoanItem i where i.loan.reader.id = :readerId and i.returnedAt is null")
    long countActiveByReaderId(@Param("readerId") Long readerId);

    /** Số sách đang mượn của nhiều độc giả bằng một query (độc giả không có dòng nào = 0). */
    @Query("select new vn.edu.hutech.thuvien.loan.repository.ReaderCount(i.loan.reader.id, count(i)) "
            + "from LoanItem i where i.loan.reader.id in :readerIds and i.returnedAt is null "
            + "group by i.loan.reader.id")
    List<ReaderCount> countActiveByReaderIds(@Param("readerIds") Collection<Long> readerIds);

    /** Sách đang mượn của một độc giả, hạn trả gần nhất trước; nạp sẵn phiếu, bản sao, sách (không N+1). */
    @Query("select i from LoanItem i join fetch i.loan l join fetch i.copy c join fetch c.book "
            + "where l.reader.id = :readerId and i.returnedAt is null order by i.dueDate asc, i.id asc")
    List<LoanItem> findActiveByReaderId(@Param("readerId") Long readerId);

    /** Lịch sử đã trả của một độc giả, mới trả trước. */
    @Query("select i from LoanItem i join fetch i.loan l join fetch i.copy c join fetch c.book "
            + "where l.reader.id = :readerId and i.returnedAt is not null order by i.returnedAt desc, i.id desc")
    List<LoanItem> findReturnedByReaderId(@Param("readerId") Long readerId);

    /** Đầu sách đã từng được mượn (có lịch sử mượn của bất kỳ bản sao nào). */
    boolean existsByCopyBookId(Long bookId);

    /** Bản sao đã từng được mượn. */
    boolean existsByCopyId(Long copyId);

    /** Các dòng mượn của nhiều phiếu bằng một query; nạp sẵn bản sao và sách (không N+1). */
    @Query("select i from LoanItem i join fetch i.copy c join fetch c.book where i.loan.id in :loanIds order by i.id")
    List<LoanItem> findByLoanIds(@Param("loanIds") Collection<Long> loanIds);

    /** Lượt mượn đang mở (chưa trả) của bản sao theo mã vạch; nạp sẵn phiếu, độc giả, bản sao, sách. */
    @Query("select i from LoanItem i join fetch i.loan l join fetch l.reader join fetch i.copy c join fetch c.book "
            + "where c.barcode = :barcode and i.returnedAt is null")
    Optional<LoanItem> findOpenByBarcode(@Param("barcode") String barcode);

    /** Đọc các lượt mượn theo id kèm khóa ghi để hai quầy không cùng trả một cuốn. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from LoanItem i where i.id in :ids")
    List<LoanItem> findAllByIdForUpdate(@Param("ids") Collection<Long> ids);

    /** Số cuốn của đầu sách mà độc giả đang mượn (chưa trả). */
    @Query("select count(i) from LoanItem i where i.loan.reader.id = :readerId and i.copy.book.id = :bookId "
            + "and i.returnedAt is null")
    long countActiveByReaderIdAndBookId(@Param("readerId") Long readerId, @Param("bookId") Long bookId);

    /** Lượt mượn theo id nhưng chỉ khi thuộc độc giả đã cho; nạp sẵn phiếu, bản sao, sách. */
    @Query("select i from LoanItem i join fetch i.loan l join fetch i.copy c join fetch c.book "
            + "where i.id = :id and l.reader.id = :readerId")
    Optional<LoanItem> findOwnedById(@Param("id") Long id, @Param("readerId") Long readerId);

    // ---- thống kê dashboard (truy vấn gom nhóm, không nạp entity) ----

    /** Số cuốn đang mượn (chưa trả). */
    @Query("select count(i) from LoanItem i where i.returnedAt is null")
    long countOpen();

    /** Số cuốn đang mượn đã quá hạn (hạn trả trước {@code today}). */
    @Query("select count(i) from LoanItem i where i.returnedAt is null and i.dueDate < :today")
    long countOpenOverdue(@Param("today") LocalDate today);

    /** Số lượt mượn (cuốn) theo tháng "YYYY-MM" (giờ Việt Nam) kể từ {@code from}; tháng không có lượt mượn không xuất hiện. */
    @Query(value = "select to_char(l.created_at at time zone 'Asia/Ho_Chi_Minh', 'YYYY-MM') as month, "
            + "count(i.id) as cnt from loan_items i join loans l on l.id = i.loan_id "
            + "where l.created_at >= :from group by 1 order by 1", nativeQuery = true)
    List<MonthlyCount> countByMonthSince(@Param("from") Instant from);

    /** Đầu sách được mượn nhiều nhất (theo số lượt), nhiều lượt trước. */
    @Query("select new vn.edu.hutech.thuvien.loan.repository.BookLoanCount(b.id, b.title, count(i)) "
            + "from LoanItem i join i.copy c join c.book b group by b.id, b.title "
            + "order by count(i) desc, b.title asc, b.id asc")
    List<BookLoanCount> findTopBorrowedBooks(Pageable pageable);

    /** Số lượt mượn theo thể loại, nhiều lượt trước. */
    @Query("select new vn.edu.hutech.thuvien.loan.repository.CategoryLoanCount(cat.name, count(i)) "
            + "from LoanItem i join i.copy c join c.book b join b.category cat group by cat.id, cat.name "
            + "order by count(i) desc, cat.name asc")
    List<CategoryLoanCount> countByCategory();

    // ---- báo cáo theo ngày (giờ Việt Nam) ----

    /** Số cuốn mượn theo ngày "YYYY-MM-DD" trong khoảng [from, to). */
    @Query(value = "select to_char(l.created_at at time zone 'Asia/Ho_Chi_Minh', 'YYYY-MM-DD') as day, "
            + "count(i.id) as cnt from loan_items i join loans l on l.id = i.loan_id "
            + "where l.created_at >= :from and l.created_at < :to group by 1", nativeQuery = true)
    List<DayCount> countBorrowedByDay(@Param("from") Instant from, @Param("to") Instant to);

    /** Số cuốn trả theo ngày "YYYY-MM-DD" trong khoảng [from, to). */
    @Query(value = "select to_char(i.returned_at at time zone 'Asia/Ho_Chi_Minh', 'YYYY-MM-DD') as day, "
            + "count(i.id) as cnt from loan_items i "
            + "where i.returned_at >= :from and i.returned_at < :to group by 1", nativeQuery = true)
    List<DayCount> countReturnedByDay(@Param("from") Instant from, @Param("to") Instant to);

    /**
     * Số cuốn quá hạn theo ngày đến hạn "YYYY-MM-DD" (hạn trả trong [fromDate, toDate]): chưa trả,
     * hoặc trả sau ngày hạn.
     */
    @Query(value = "select to_char(i.due_date, 'YYYY-MM-DD') as day, count(i.id) as cnt from loan_items i "
            + "where i.due_date >= :fromDate and i.due_date <= :toDate and (i.returned_at is null "
            + "or cast(i.returned_at at time zone 'Asia/Ho_Chi_Minh' as date) > i.due_date) group by 1",
            nativeQuery = true)
    List<DayCount> countOverdueByDueDate(@Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate);

    /** Các cuốn đang mượn đã quá hạn (hạn trả trước {@code today}), hạn cũ nhất trước; nạp sẵn phiếu, độc giả, sách. */
    @Query("select i from LoanItem i join fetch i.loan l join fetch l.reader join fetch i.copy c join fetch c.book "
            + "where i.returnedAt is null and i.dueDate < :today order by i.dueDate asc, i.id asc")
    List<LoanItem> findOverdueOpen(@Param("today") LocalDate today, Pageable pageable);

    /** Các cuốn đang mượn có hạn trả đúng ngày {@code dueDate}; nạp sẵn phiếu, độc giả, sách (dùng cho job nhắc hạn). */
    @Query("select i from LoanItem i join fetch i.loan l join fetch l.reader join fetch i.copy c join fetch c.book "
            + "where i.returnedAt is null and i.dueDate = :dueDate order by i.id")
    List<LoanItem> findOpenByDueDate(@Param("dueDate") LocalDate dueDate);

    // ---- gợi ý sách ----

    /** Id các đầu sách mà độc giả đã từng mượn (cả đã trả). */
    @Query("select distinct c.book.id from LoanItem i join i.copy c where i.loan.reader.id = :readerId")
    List<Long> findBorrowedBookIdsByReaderId(@Param("readerId") Long readerId);

    /** Số lượt mượn của các đầu sách trong danh sách kể từ {@code since} (đầu sách không có lượt nào không xuất hiện). */
    @Query("select new vn.edu.hutech.thuvien.loan.repository.BookLoanTotal(c.book.id, count(i)) "
            + "from LoanItem i join i.copy c where c.book.id in :bookIds and i.loan.createdAt >= :since "
            + "group by c.book.id")
    List<BookLoanTotal> countLoansSince(@Param("bookIds") Collection<Long> bookIds, @Param("since") Instant since);
}
