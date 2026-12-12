package vn.edu.hutech.thuvien.catalog.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.hutech.thuvien.audit.Audited;
import vn.edu.hutech.thuvien.catalog.entity.Publisher;
import vn.edu.hutech.thuvien.catalog.repository.BookRepository;
import vn.edu.hutech.thuvien.catalog.repository.PublisherRepository;

@Service
public class PublisherService extends CatalogItemService<Publisher> {

    public PublisherService(PublisherRepository publishers, BookRepository books) {
        super(publishers, Publisher::new, books::existsByPublisherId, "nhà xuất bản");
    }

    @Override
    @Audited(action = "CREATE", entityType = "PUBLISHER")
    @Transactional
    public CatalogItemResponse create(String name, String description) {
        return super.create(name, description);
    }

    @Override
    @Audited(action = "UPDATE", entityType = "PUBLISHER")
    @Transactional
    public CatalogItemResponse update(Long id, String name, String description) {
        return super.update(id, name, description);
    }

    @Override
    @Audited(action = "DELETE", entityType = "PUBLISHER")
    @Transactional
    public void delete(Long id) {
        super.delete(id);
    }
}
