package vn.edu.hutech.thuvien.catalog.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

import vn.edu.hutech.thuvien.catalog.entity.CatalogItem;

/** Repository chung cho các danh mục có tên duy nhất (không phân biệt hoa thường). */
@NoRepositoryBean
public interface NamedItemRepository<T extends CatalogItem> extends JpaRepository<T, Long> {

    Optional<T> findByNameIgnoreCase(String name);
}
