package vn.edu.hutech.thuvien.catalog.repository;

import vn.edu.hutech.thuvien.catalog.entity.Category;

public interface CategoryRepository extends NamedItemRepository<Category> {

    boolean existsByNameIgnoreCase(String name);
}
