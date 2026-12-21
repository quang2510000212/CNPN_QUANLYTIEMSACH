package vn.edu.hutech.thuvien.loan.service;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.criteria.Predicate;

import org.springframework.data.jpa.domain.Specification;

import vn.edu.hutech.thuvien.loan.entity.Fine;
import vn.edu.hutech.thuvien.loan.entity.FineStatus;

/** Điều kiện lọc khoản phạt theo trạng thái và độc giả (null = không lọc). */
final class FineSpecifications {

    private FineSpecifications() {
    }

    static Specification<Fine> search(FineStatus status, Long readerId) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (readerId != null) {
                predicates.add(cb.equal(root.get("reader").get("id"), readerId));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
