package vn.edu.hutech.thuvien.catalog.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.hutech.thuvien.catalog.entity.Author;

public interface AuthorRepository extends JpaRepository<Author, Long> {

    boolean existsByNameIgnoreCase(String name);
}
