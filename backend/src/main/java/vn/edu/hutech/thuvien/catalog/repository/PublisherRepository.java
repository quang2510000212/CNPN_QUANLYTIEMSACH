package vn.edu.hutech.thuvien.catalog.repository;

import vn.edu.hutech.thuvien.catalog.entity.Publisher;

public interface PublisherRepository extends NamedItemRepository<Publisher> {

    boolean existsByNameIgnoreCase(String name);
}
