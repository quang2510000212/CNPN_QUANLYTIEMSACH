package vn.edu.hutech.thuvien.reader.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import jakarta.persistence.criteria.Predicate;

import org.springframework.data.jpa.domain.Specification;

import vn.edu.hutech.thuvien.reader.entity.Reader;
import vn.edu.hutech.thuvien.reader.entity.ReaderStatus;
import vn.edu.hutech.thuvien.reader.entity.ReaderType;

/** Điều kiện tìm độc giả: keyword khớp mã thẻ, họ tên hoặc email (không phân biệt hoa thường). */
final class ReaderSpecifications {

    private ReaderSpecifications() {
    }

    static Specification<Reader> search(String keyword, ReaderType type, ReaderStatus status) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (keyword != null && !keyword.isBlank()) {
                String pattern = likePattern(keyword.trim());
                predicates.add(cb.or(
                        cb.like(cb.lower(root.<String>get("cardNumber")), pattern, '\\'),
                        cb.like(cb.lower(root.<String>get("fullName")), pattern, '\\'),
                        cb.like(cb.lower(root.<String>get("email")), pattern, '\\')));
            }
            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    static String likePattern(String keyword) {
        String escaped = keyword.toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
