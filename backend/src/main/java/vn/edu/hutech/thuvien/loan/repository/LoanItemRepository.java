package vn.edu.hutech.thuvien.loan.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.hutech.thuvien.loan.entity.LoanItem;

public interface LoanItemRepository extends JpaRepository<LoanItem, Long> {

    @Query("select count(i) from LoanItem i where i.loan.reader.id = :readerId and i.returnedAt is null")
    long countActiveByReaderId(@Param("readerId") Long readerId);

    /** Đầu sách đã từng được mượn (có lịch sử mượn của bất kỳ bản sao nào). */
    boolean existsByCopyBookId(Long bookId);

    /** Bản sao đã từng được mượn. */
    boolean existsByCopyId(Long copyId);
}
