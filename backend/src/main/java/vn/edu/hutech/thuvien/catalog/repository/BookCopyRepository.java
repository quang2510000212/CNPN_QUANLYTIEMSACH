package vn.edu.hutech.thuvien.catalog.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.hutech.thuvien.catalog.entity.BookCopy;

public interface BookCopyRepository extends JpaRepository<BookCopy, Long> {

    java.util.Optional<BookCopy> findByBarcode(String barcode);

    boolean existsByBarcode(String barcode);
}
