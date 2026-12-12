package vn.edu.hutech.thuvien.loan.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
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

    /** Đầu sách đã từng được mượn (có lịch sử mượn của bất kỳ bản sao nào). */
    boolean existsByCopyBookId(Long bookId);

    /** Bản sao đã từng được mượn. */
    boolean existsByCopyId(Long copyId);
}
