package vn.edu.hutech.thuvien.loan.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import vn.edu.hutech.thuvien.loan.entity.Loan;

public interface LoanRepository extends JpaRepository<Loan, Long>, JpaSpecificationExecutor<Loan> {

    /** Tra cứu phân trang: nạp sẵn độc giả bằng join; các dòng mượn nạp theo lô qua LoanItemRepository. */
    @Override
    @EntityGraph(attributePaths = {"reader"})
    Page<Loan> findAll(Specification<Loan> spec, Pageable pageable);
}
