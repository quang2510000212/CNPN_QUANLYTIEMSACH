package vn.edu.hutech.thuvien.loan.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.hutech.thuvien.loan.entity.Fine;
import vn.edu.hutech.thuvien.loan.entity.FineStatus;

public interface FineRepository extends JpaRepository<Fine, Long>, JpaSpecificationExecutor<Fine> {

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

    /** Tra cứu phân trang theo điều kiện; nạp sẵn độc giả, lượt mượn, bản sao, sách (không N+1). */
    @Override
    @EntityGraph(attributePaths = {"reader", "loanItem", "loanItem.copy", "loanItem.copy.book"})
    Page<Fine> findAll(Specification<Fine> spec, Pageable pageable);

    /** Khoản phạt kèm chi tiết, dùng để in biên nhận. */
    @Query("select f from Fine f join fetch f.reader left join fetch f.loanItem li left join fetch li.copy c "
            + "left join fetch c.book where f.id = :id")
    Optional<Fine> findByIdWithDetails(@Param("id") Long id);

    /** Đọc khoản phạt kèm khóa ghi để hai quầy không cùng thu một khoản. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from Fine f where f.id = :id")
    Optional<Fine> findByIdForUpdate(@Param("id") Long id);

    /** Tổng tiền các khoản phạt theo trạng thái (0 nếu chưa có). */
    @Query("select coalesce(sum(f.amount), 0) from Fine f where f.status = :status")
    long sumAmountByStatus(@Param("status") FineStatus status);

    /** Khoản phạt tạo trong khoảng [from, to), cũ nhất trước; nạp sẵn độc giả, lượt mượn, bản sao, sách. */
    @Query("select f from Fine f join fetch f.reader left join fetch f.loanItem li left join fetch li.copy c "
            + "left join fetch c.book where f.createdAt >= :from and f.createdAt < :to "
            + "order by f.createdAt asc, f.id asc")
    List<Fine> findCreatedBetween(@Param("from") Instant from, @Param("to") Instant to, Pageable pageable);
}
