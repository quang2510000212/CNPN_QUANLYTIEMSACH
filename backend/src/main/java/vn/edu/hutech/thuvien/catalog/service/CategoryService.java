package vn.edu.hutech.thuvien.catalog.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.hutech.thuvien.audit.Audited;
import vn.edu.hutech.thuvien.catalog.entity.Category;
import vn.edu.hutech.thuvien.catalog.repository.BookRepository;
import vn.edu.hutech.thuvien.catalog.repository.CategoryRepository;

@Service
public class CategoryService extends CatalogItemService<Category> {

    public CategoryService(CategoryRepository categories, BookRepository books) {
        super(categories, Category::new, books::existsByCategoryId, "thể loại");
    }

    @Override
    @Audited(action = "CREATE", entityType = "CATEGORY")
    @Transactional
    public CatalogItemResponse create(String name, String description) {
        return super.create(name, description);
    }

    @Override
    @Audited(action = "UPDATE", entityType = "CATEGORY")
    @Transactional
    public CatalogItemResponse update(Long id, String name, String description) {
        return super.update(id, name, description);
    }

    @Override
    @Audited(action = "DELETE", entityType = "CATEGORY")
    @Transactional
    public void delete(Long id) {
        super.delete(id);
    }
}
