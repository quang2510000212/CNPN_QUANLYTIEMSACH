package vn.edu.hutech.thuvien.loan.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.hutech.thuvien.loan.entity.Fine;
import vn.edu.hutech.thuvien.loan.entity.FineStatus;

public interface FineRepository extends JpaRepository<Fine, Long> {

    long countByReaderIdAndStatus(Long readerId, FineStatus status);

    /** Khoản phạt của một độc giả, mới nhất trước; nạp sẵn độc giả, lượt mượn, bản sao, sách (không N+1). */
    @Query("select f from Fine f join fetch f.reader left join fetch f.loanItem li left join fetch li.copy c "
            + "left join fetch c.book where f.reader.id = :readerId order by f.createdAt desc, f.id desc")
    List<Fine> findByReaderIdWithDetails(@Param("readerId") Long readerId);

    /** Số khoản phạt theo trạng thái của nhiều độc giả bằng một query. */
    @Query("select new vn.edu.hutech.thuvien.loan.repository.ReaderCount(f.reader.id, count(f)) "
            + "from Fine f where f.reader.id in :readerIds and f.status = :status group by f.reader.id")
    List<ReaderCount> countByReaderIdsAndStatus(@Param("readerIds") Collection<Long> readerIds,
                                                @Param("status") FineStatus status);
}
