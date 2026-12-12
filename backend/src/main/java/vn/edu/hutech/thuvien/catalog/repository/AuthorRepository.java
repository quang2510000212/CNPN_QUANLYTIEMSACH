package vn.edu.hutech.thuvien.catalog.repository;

import vn.edu.hutech.thuvien.catalog.entity.Author;

public interface AuthorRepository extends NamedItemRepository<Author> {

    boolean existsByNameIgnoreCase(String name);
}
