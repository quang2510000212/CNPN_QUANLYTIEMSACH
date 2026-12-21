package vn.edu.hutech.thuvien.loan.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.hutech.thuvien.loan.entity.Reservation;
import vn.edu.hutech.thuvien.loan.entity.ReservationStatus;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    boolean existsByBookId(Long bookId);

    /** Trong các sách đã cho, id những sách đang có đặt trước ở trạng thái {@code status}. */
    @Query("select distinct r.book.id from Reservation r where r.book.id in :bookIds and r.status = :status")
    List<Long> findBookIdsWithStatus(@Param("bookIds") Collection<Long> bookIds,
                                     @Param("status") ReservationStatus status);

    /** Đặt trước đang ở trạng thái {@code status} của một độc giả cho một đầu sách (nếu có). */
    Optional<Reservation> findFirstByBookIdAndReaderIdAndStatus(Long bookId, Long readerId, ReservationStatus status);

    /** Người đặt trước đang chờ lâu nhất của một đầu sách (theo created_at, rồi id). */
    Optional<Reservation> findFirstByBookIdAndStatusOrderByCreatedAtAscIdAsc(Long bookId, ReservationStatus status);

    /** Đặt trước của một độc giả, mới nhất trước; nạp sẵn sách và độc giả. */
    @Query("select r from Reservation r join fetch r.book join fetch r.reader where r.reader.id = :readerId "
            + "order by r.createdAt desc, r.id desc")
    List<Reservation> findByReaderIdWithDetails(@Param("readerId") Long readerId);

    /** Đặt trước của độc giả (dùng khi hủy: chỉ thao tác được trên đặt trước của chính mình). */
    Optional<Reservation> findByIdAndReaderId(Long id, Long readerId);

    boolean existsByBookIdAndReaderIdAndStatusIn(Long bookId, Long readerId, Collection<ReservationStatus> statuses);

    /** Trang đặt trước (mọi trạng thái); nạp sẵn sách và độc giả. */
    @Query(value = "select r from Reservation r join fetch r.book join fetch r.reader",
            countQuery = "select count(r) from Reservation r")
    Page<Reservation> findAllWithDetails(Pageable pageable);

    /** Trang đặt trước theo trạng thái; nạp sẵn sách và độc giả. */
    @Query(value = "select r from Reservation r join fetch r.book join fetch r.reader where r.status = :status",
            countQuery = "select count(r) from Reservation r where r.status = :status")
    Page<Reservation> findByStatusWithDetails(@Param("status") ReservationStatus status, Pageable pageable);

    /** Hàng đợi WAITING của nhiều đầu sách theo thứ tự đặt (created_at, id) để tính queuePosition. */
    @Query("select r from Reservation r join fetch r.book where r.book.id in :bookIds and r.status = :status "
            + "order by r.createdAt asc, r.id asc")
    List<Reservation> findQueueByBookIds(@Param("bookIds") Collection<Long> bookIds,
                                         @Param("status") ReservationStatus status);

    /** Đặt trước READY đã quá hạn giữ sách. */
    @Query("select r from Reservation r join fetch r.book join fetch r.reader "
            + "where r.status = :status and r.holdUntil < :now order by r.holdUntil asc, r.id asc")
    List<Reservation> findExpired(@Param("status") ReservationStatus status, @Param("now") Instant now);
}
