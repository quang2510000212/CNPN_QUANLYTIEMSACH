package vn.edu.hutech.thuvien.catalog.repository;

import java.util.Collection;
import java.util.List;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.hutech.thuvien.catalog.entity.BookCopy;
import vn.edu.hutech.thuvien.catalog.entity.CopyStatus;

public interface BookCopyRepository extends JpaRepository<BookCopy, Long> {

    java.util.Optional<BookCopy> findByBarcode(String barcode);

    boolean existsByBarcode(String barcode);

    List<BookCopy> findByBookIdOrderByBarcode(Long bookId);

    boolean existsByBookIdAndStatus(Long bookId, CopyStatus status);

    void deleteByBookId(Long bookId);

    /** Đếm tổng bản sao và số bản AVAILABLE cho nhiều đầu sách bằng một query (tránh N+1). */
    @Query("select new vn.edu.hutech.thuvien.catalog.repository.BookCopyCount(c.book.id, count(c), "
            + "sum(case when c.status = vn.edu.hutech.thuvien.catalog.entity.CopyStatus.AVAILABLE then 1 else 0 end)) "
            + "from BookCopy c where c.book.id in :bookIds group by c.book.id")
    List<BookCopyCount> countByBookIds(@Param("bookIds") Collection<Long> bookIds);

    /** Đọc bản sao theo mã vạch kèm khóa ghi (PESSIMISTIC_WRITE) để hai quầy không cùng mượn một bản sao. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from BookCopy c where c.barcode in :barcodes")
    List<BookCopy> findAllByBarcodeForUpdate(@Param("barcodes") Collection<String> barcodes);

    /** Bản sao của đầu sách theo trạng thái, kèm khóa ghi (dùng khi nhả bản sao RESERVED). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<BookCopy> findByBookIdAndStatusOrderById(Long bookId, CopyStatus status);

    /** Số lớn nhất trong các mã vạch dạng BC + chữ số (0 nếu chưa có) để sinh mã vạch tiếp theo. */
    @Query(value = "select coalesce(max(cast(substring(barcode from 3) as bigint)), 0) from book_copies "
            + "where barcode ~ '^BC[0-9]{1,15}$'", nativeQuery = true)
    long maxAutoBarcodeNumber();
}
