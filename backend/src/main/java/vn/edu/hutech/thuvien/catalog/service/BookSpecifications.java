package vn.edu.hutech.thuvien.catalog.service;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;

import org.springframework.data.jpa.domain.Specification;

import vn.edu.hutech.thuvien.catalog.entity.Author;
import vn.edu.hutech.thuvien.catalog.entity.Book;
import vn.edu.hutech.thuvien.catalog.entity.BookCopy;
import vn.edu.hutech.thuvien.catalog.entity.CopyStatus;

/**
 * Điều kiện tra cứu sách. Từ khóa tìm theo tên sách, tên tác giả, ISBN, không phân biệt hoa thường và không dấu:
 * so khớp lower(f_unaccent(cột)) (hàm f_unaccent và index tạo ở V5__search_unaccent.sql) với từ khóa đã bỏ dấu ở Java.
 */
public final class BookSpecifications {

    private static final char ESCAPE = '\\';

    private BookSpecifications() {
    }

    public static Specification<Book> search(BookSearchCriteria criteria) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            String keyword = normalize(criteria.keyword());
            if (!keyword.isEmpty()) {
                predicates.add(keywordPredicate(root, query.subquery(Long.class), cb, keyword));
            }
            if (criteria.categoryId() != null) {
                predicates.add(cb.equal(root.get("category").get("id"), criteria.categoryId()));
            }
            if (criteria.publisherId() != null) {
                predicates.add(cb.equal(root.get("publisher").get("id"), criteria.publisherId()));
            }
            if (criteria.authorId() != null) {
                Subquery<Long> sq = query.subquery(Long.class);
                Root<Book> sub = sq.from(Book.class);
                Join<Book, Author> author = sub.join("authors");
                sq.select(sub.<Long>get("id")).where(
                        cb.equal(sub.get("id"), root.get("id")),
                        cb.equal(author.get("id"), criteria.authorId()));
                predicates.add(cb.exists(sq));
            }
            if (criteria.yearFrom() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.<Integer>get("publishYear"), criteria.yearFrom()));
            }
            if (criteria.yearTo() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.<Integer>get("publishYear"), criteria.yearTo()));
            }
            if (criteria.availableOnly()) {
                Subquery<Long> sq = query.subquery(Long.class);
                Root<BookCopy> copy = sq.from(BookCopy.class);
                sq.select(copy.<Long>get("id")).where(
                        cb.equal(copy.get("book").get("id"), root.get("id")),
                        cb.equal(copy.get("status"), CopyStatus.AVAILABLE));
                predicates.add(cb.exists(sq));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static Predicate keywordPredicate(Root<Book> root, Subquery<Long> authorQuery, CriteriaBuilder cb,
                                              String keyword) {
        String pattern = likePattern(keyword);
        List<Predicate> any = new ArrayList<>();
        any.add(cb.like(unaccentedLower(cb, root.get("title")), pattern, ESCAPE));
        any.add(cb.like(cb.lower(root.<String>get("isbn")), pattern, ESCAPE));
        if (keyword.matches("[0-9-]+")) {
            // ISBN có thể nhập không gạch ngang
            Expression<String> plainIsbn = cb.function("replace", String.class,
                    root.get("isbn"), cb.literal("-"), cb.literal(""));
            any.add(cb.like(plainIsbn, likePattern(keyword.replace("-", "")), ESCAPE));
        }

        Root<Book> sub = authorQuery.from(Book.class);
        Join<Book, Author> author = sub.join("authors");
        authorQuery.select(sub.<Long>get("id")).where(
                cb.equal(sub.get("id"), root.get("id")),
                cb.like(unaccentedLower(cb, author.get("name")), pattern, ESCAPE));
        any.add(cb.exists(authorQuery));

        return cb.or(any.toArray(new Predicate[0]));
    }

    private static Expression<String> unaccentedLower(CriteriaBuilder cb, Expression<?> column) {
        return cb.lower(cb.function("f_unaccent", String.class, column));
    }

    /** Bỏ dấu tiếng Việt, đ thành d, chữ thường, bỏ khoảng trắng đầu cuối. Null trả về chuỗi rỗng. */
    static String normalize(String text) {
        if (text == null) {
            return "";
        }
        String decomposed = Normalizer.normalize(text.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return decomposed.replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT);
    }

    /** %từ khóa% với các ký tự đặc biệt của LIKE được escape. */
    static String likePattern(String keyword) {
        String escaped = keyword.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
