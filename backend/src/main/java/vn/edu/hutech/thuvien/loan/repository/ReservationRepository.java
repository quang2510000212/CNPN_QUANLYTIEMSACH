package vn.edu.hutech.thuvien.loan.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.hutech.thuvien.loan.entity.Reservation;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    boolean existsByBookId(Long bookId);
}
