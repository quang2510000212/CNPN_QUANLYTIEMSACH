package vn.edu.hutech.thuvien.catalog.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.hutech.thuvien.catalog.entity.Publisher;

public interface PublisherRepository extends JpaRepository<Publisher, Long> {

    boolean existsByNameIgnoreCase(String name);
}
