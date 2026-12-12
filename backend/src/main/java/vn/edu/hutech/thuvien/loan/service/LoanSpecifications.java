package vn.edu.hutech.thuvien.loan.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;

import org.springframework.data.jpa.domain.Specification;

import vn.edu.hutech.thuvien.loan.entity.Loan;
import vn.edu.hutech.thuvien.loan.entity.LoanItem;

/** Điều kiện lọc phiếu mượn: theo độc giả, còn sách chưa trả (ACTIVE), đã trả hết (RETURNED), có sách quá hạn. */
final class LoanSpecifications {

    private LoanSpecifications() {
    }

    static Specification<Loan> search(Long readerId, MyLoanStatus status, boolean overdue, LocalDate today) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (readerId != null) {
                predicates.add(cb.equal(root.get("reader").get("id"), readerId));
            }
            if (overdue) {
                predicates.add(cb.exists(openItems(root, query.subquery(Long.class), cb, today)));
            } else if (status == MyLoanStatus.ACTIVE) {
                predicates.add(cb.exists(openItems(root, query.subquery(Long.class), cb, null)));
            } else if (status == MyLoanStatus.RETURNED) {
                predicates.add(cb.not(cb.exists(openItems(root, query.subquery(Long.class), cb, null))));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    /** Subquery: các dòng chưa trả của phiếu; nếu {@code dueBefore} khác null thì chỉ lấy dòng có hạn trả trước ngày đó. */
    private static Subquery<Long> openItems(Root<Loan> loan, Subquery<Long> sub,
                                            jakarta.persistence.criteria.CriteriaBuilder cb, LocalDate dueBefore) {
        Root<LoanItem> item = sub.from(LoanItem.class);
        List<Predicate> where = new ArrayList<>();
        where.add(cb.equal(item.get("loan"), loan));
        where.add(cb.isNull(item.get("returnedAt")));
        if (dueBefore != null) {
            where.add(cb.lessThan(item.<LocalDate>get("dueDate"), dueBefore));
        }
        return sub.select(cb.literal(1L)).where(where.toArray(new Predicate[0]));
    }
}
