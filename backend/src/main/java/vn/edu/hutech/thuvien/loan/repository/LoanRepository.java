package vn.edu.hutech.thuvien.loan.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.hutech.thuvien.loan.entity.Loan;

public interface LoanRepository extends JpaRepository<Loan, Long> {
}
