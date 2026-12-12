package vn.edu.hutech.thuvien.loan.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.hutech.thuvien.loan.entity.Fine;
import vn.edu.hutech.thuvien.loan.entity.FineStatus;

public interface FineRepository extends JpaRepository<Fine, Long> {

    long countByReaderIdAndStatus(Long readerId, FineStatus status);
}
