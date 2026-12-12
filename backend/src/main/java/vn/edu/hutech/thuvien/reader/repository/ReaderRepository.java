package vn.edu.hutech.thuvien.reader.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hutech.thuvien.reader.entity.Reader;

public interface ReaderRepository extends JpaRepository<Reader, Long>, JpaSpecificationExecutor<Reader> {

    Optional<Reader> findByKeycloakUserId(String keycloakUserId);

    Optional<Reader> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    Optional<Reader> findByCardNumber(String cardNumber);

    /** Số thứ tự tiếp theo cho mã thẻ DG + 6 số. */
    @Query(value = "SELECT nextval('reader_card_seq')", nativeQuery = true)
    long nextCardSequence();
}
