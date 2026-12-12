package vn.edu.hutech.thuvien.catalog.repository;

/** Sách ứng viên gợi ý: sameAuthor/sameCategory là 1 nếu trùng tác giả/thể loại với tập tham chiếu, ngược lại 0. */
public record BookMatch(Long bookId, Integer sameAuthor, Integer sameCategory) {

    public boolean hasSameAuthor() {
        return sameAuthor != null && sameAuthor > 0;
    }

    public boolean hasSameCategory() {
        return sameCategory != null && sameCategory > 0;
    }
}
