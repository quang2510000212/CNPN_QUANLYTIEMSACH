package vn.edu.hutech.thuvien.catalog.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.hutech.thuvien.catalog.entity.Book;

public interface BookRepository extends JpaRepository<Book, Long> {

    boolean existsByCategoryId(Long categoryId);

    boolean existsByPublisherId(Long publisherId);

    boolean existsByAuthorsId(Long authorId);
}
