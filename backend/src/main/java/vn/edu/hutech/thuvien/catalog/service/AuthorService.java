package vn.edu.hutech.thuvien.catalog.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.hutech.thuvien.audit.Audited;
import vn.edu.hutech.thuvien.catalog.entity.Author;
import vn.edu.hutech.thuvien.catalog.repository.BookRepository;
import vn.edu.hutech.thuvien.catalog.repository.AuthorRepository;

@Service
public class AuthorService extends CatalogItemService<Author> {

    public AuthorService(AuthorRepository authors, BookRepository books) {
        super(authors, Author::new, books::existsByAuthorsId, "tác giả");
    }

    @Override
    @Audited(action = "CREATE", entityType = "AUTHOR")
    @Transactional
    public CatalogItemResponse create(String name, String description) {
        return super.create(name, description);
    }

    @Override
    @Audited(action = "UPDATE", entityType = "AUTHOR")
    @Transactional
    public CatalogItemResponse update(Long id, String name, String description) {
        return super.update(id, name, description);
    }

    @Override
    @Audited(action = "DELETE", entityType = "AUTHOR")
    @Transactional
    public void delete(Long id) {
        super.delete(id);
    }
}
