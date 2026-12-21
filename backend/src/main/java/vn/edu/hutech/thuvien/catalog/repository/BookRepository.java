package vn.edu.hutech.thuvien.catalog.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.hutech.thuvien.catalog.entity.Book;

public interface BookRepository extends JpaRepository<Book, Long>, JpaSpecificationExecutor<Book> {

    /** Tra cứu có phân trang: nạp sẵn thể loại, NXB bằng join; tác giả nạp theo lô nhờ @BatchSize. */
    @Override
    @EntityGraph(attributePaths = {"category", "publisher"})
    Page<Book> findAll(Specification<Book> spec, Pageable pageable);

    boolean existsByCategoryId(Long categoryId);

    boolean existsByPublisherId(Long publisherId);

    boolean existsByAuthorsId(Long authorId);

    boolean existsByIsbn(String isbn);

    boolean existsByIsbnAndIdNot(String isbn, Long id);

    /** Mọi ISBN hiện có (chỉ cột isbn, không nạp entity) để kiểm tra trùng khi import. */
    @Query("select b.isbn from Book b")
    java.util.List<String> findAllIsbns();

    // ---- gợi ý sách (xem RecommendationService) ----

    /** Id các tác giả của tập đầu sách. */
    @Query("select distinct a.id from Book b join b.authors a where b.id in :bookIds")
    java.util.List<Long> findAuthorIdsByBookIds(@Param("bookIds") java.util.Collection<Long> bookIds);

    /** Id các thể loại của tập đầu sách. */
    @Query("select distinct b.category.id from Book b where b.id in :bookIds")
    java.util.List<Long> findCategoryIdsByBookIds(@Param("bookIds") java.util.Collection<Long> bookIds);

    /**
     * Sách (không nằm trong {@code excludedIds}) trùng ít nhất một tác giả hoặc một thể loại với tập tham chiếu,
     * kèm cờ trùng; trùng tác giả xếp trước, rồi trùng thể loại. Chỉ trả id và cờ (gom nhóm), giới hạn theo {@code pageable}.
     */
    @Query("select new vn.edu.hutech.thuvien.catalog.repository.BookMatch(b.id, "
            + "max(case when a.id in :authorIds then 1 else 0 end), "
            + "max(case when b.category.id in :categoryIds then 1 else 0 end)) "
            + "from Book b left join b.authors a "
            + "where b.id not in :excludedIds and (a.id in :authorIds or b.category.id in :categoryIds) "
            + "group by b.id "
            + "order by max(case when a.id in :authorIds then 1 else 0 end) desc, "
            + "max(case when b.category.id in :categoryIds then 1 else 0 end) desc, b.id asc")
    java.util.List<BookMatch> findMatches(@Param("authorIds") java.util.Collection<Long> authorIds,
                                          @Param("categoryIds") java.util.Collection<Long> categoryIds,
                                          @Param("excludedIds") java.util.Collection<Long> excludedIds,
                                          Pageable pageable);

    /** Đầu sách theo danh sách id, nạp sẵn thể loại và NXB (tác giả nạp theo lô nhờ @BatchSize). */
    @EntityGraph(attributePaths = {"category", "publisher"})
    java.util.List<Book> findByIdIn(java.util.Collection<Long> ids);

    /** Sách mới nhất không nằm trong {@code ids}. */
    @EntityGraph(attributePaths = {"category", "publisher"})
    java.util.List<Book> findByIdNotInOrderByCreatedAtDescIdDesc(java.util.Collection<Long> ids, Pageable pageable);
}
