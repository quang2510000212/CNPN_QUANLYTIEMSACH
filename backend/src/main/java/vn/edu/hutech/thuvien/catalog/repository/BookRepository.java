package vn.edu.hutech.thuvien.catalog.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hutech.thuvien.catalog.entity.Book;

public interface BookRepository extends JpaRepository<Book, Long>, JpaSpecificationExecutor<Book> {

    /** Tra cứu có phân trang: nạp sẵn thể loại, NXB bằng join; tác giả nạp theo lô nhờ @BatchSize. */
    @Override
    @EntityGraph(attributePaths = {"category", "publisher"})
    Page<Book> findAll(Specification<Book> spec, Pageable pageable);

    boolean existsByCategoryId(Long categoryId);

    boolean existsByPublisherId(Long publisherId);

    boolean existsByAuthorsId(Long authorId);

    boolean existsByIsbn(String isbn);

    boolean existsByIsbnAndIdNot(String isbn, Long id);

    /** Mọi ISBN hiện có (chỉ cột isbn, không nạp entity) để kiểm tra trùng khi import. */
    @Query("select b.isbn from Book b")
    java.util.List<String> findAllIsbns();
}
