package vn.edu.hutech.thuvien.loan.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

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
}
