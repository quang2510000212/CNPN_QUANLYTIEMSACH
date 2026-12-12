package vn.edu.hutech.thuvien.catalog.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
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
}
