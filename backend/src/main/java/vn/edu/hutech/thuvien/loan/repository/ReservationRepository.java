package vn.edu.hutech.thuvien.loan.repository;

import java.util.Collection;
import java.util.List;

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
}
