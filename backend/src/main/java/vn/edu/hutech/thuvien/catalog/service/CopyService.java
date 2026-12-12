package vn.edu.hutech.thuvien.catalog.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.hutech.thuvien.audit.Audited;
import vn.edu.hutech.thuvien.catalog.entity.Book;
import vn.edu.hutech.thuvien.catalog.entity.BookCopy;
import vn.edu.hutech.thuvien.catalog.entity.CopyStatus;
import vn.edu.hutech.thuvien.catalog.repository.BookCopyRepository;
import vn.edu.hutech.thuvien.catalog.repository.BookRepository;
import vn.edu.hutech.thuvien.catalog.web.CreateCopyRequest;
import vn.edu.hutech.thuvien.catalog.web.UpdateCopyRequest;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.exception.ConflictException;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.loan.repository.LoanItemRepository;

/** Bản sao vật lý của đầu sách. Trạng thái BORROWED chỉ do nghiệp vụ mượn/trả đặt, không sửa tay. */
@Service
public class CopyService {

    private final BookRepository books;
    private final BookCopyRepository copies;
    private final LoanItemRepository loanItems;

    public CopyService(BookRepository books, BookCopyRepository copies, LoanItemRepository loanItems) {
        this.books = books;
        this.copies = copies;
        this.loanItems = loanItems;
    }

    @Transactional(readOnly = true)
    public List<CopyResponse> list(Long bookId) {
        if (!books.existsById(bookId)) {
            throw new NotFoundException("Không tìm thấy sách");
        }
        return copies.findByBookIdOrderByBarcode(bookId).stream().map(CopyResponse::from).toList();
    }

    @Audited(action = "CREATE", entityType = "BOOK_COPY")
    @Transactional
    public CopyResponse create(Long bookId, CreateCopyRequest request) {
        Book book = books.findById(bookId).orElseThrow(() -> new NotFoundException("Không tìm thấy sách"));
        String barcode = request.barcode().trim();
        if (copies.existsByBarcode(barcode)) {
            throw new ConflictException("Mã vạch " + barcode + " đã tồn tại");
        }
        BookCopy copy = new BookCopy();
        copy.setBook(book);
        copy.setBarcode(barcode);
        copy.setShelfLocation(cleanShelf(request.shelfLocation()));
        copy.setStatus(CopyStatus.AVAILABLE);
        return CopyResponse.from(copies.save(copy));
    }

    @Audited(action = "UPDATE", entityType = "BOOK_COPY")
    @Transactional
    public CopyResponse update(Long id, UpdateCopyRequest request) {
        BookCopy copy = find(id);
        CopyStatus current = copy.getStatus();
        CopyStatus target = request.status();
        if (target != current && (target == CopyStatus.BORROWED || current == CopyStatus.BORROWED)) {
            throw new BusinessException("Không thể đổi trạng thái sang hoặc khỏi \"đang mượn\" bằng tay; "
                    + "trạng thái này do nghiệp vụ mượn trả cập nhật");
        }
        copy.setShelfLocation(cleanShelf(request.shelfLocation()));
        copy.setStatus(target);
        return CopyResponse.from(copies.save(copy));
    }

    @Audited(action = "DELETE", entityType = "BOOK_COPY")
    @Transactional
    public void delete(Long id) {
        BookCopy copy = find(id);
        if (copy.getStatus() == CopyStatus.BORROWED) {
            throw new ConflictException("Không thể xóa bản sao " + copy.getBarcode() + " vì đang được mượn");
        }
        if (loanItems.existsByCopyId(id)) {
            throw new ConflictException("Không thể xóa bản sao " + copy.getBarcode() + " vì đã có lịch sử mượn");
        }
        copies.delete(copy);
    }

    private BookCopy find(Long id) {
        return copies.findById(id).orElseThrow(() -> new NotFoundException("Không tìm thấy bản sao"));
    }

    private static String cleanShelf(String shelfLocation) {
        return shelfLocation == null || shelfLocation.isBlank() ? null : shelfLocation.trim();
    }
}
