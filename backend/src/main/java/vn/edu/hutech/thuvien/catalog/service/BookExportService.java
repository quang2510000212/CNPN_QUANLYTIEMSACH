package vn.edu.hutech.thuvien.catalog.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.hutech.thuvien.catalog.entity.Author;
import vn.edu.hutech.thuvien.catalog.entity.Book;
import vn.edu.hutech.thuvien.catalog.repository.BookCopyCount;
import vn.edu.hutech.thuvien.catalog.repository.BookCopyRepository;
import vn.edu.hutech.thuvien.catalog.repository.BookRepository;
import vn.edu.hutech.thuvien.common.excel.ExcelWriter;
import vn.edu.hutech.thuvien.common.excel.ExcelWriter.Money;
import vn.edu.hutech.thuvien.common.excel.ExcelFile;

/** Xuất danh sách sách ra Excel theo cùng bộ lọc với tra cứu, tối đa {@value #MAX_ROWS} dòng. */
@Service
public class BookExportService {

    public static final int MAX_ROWS = 5000;
    private static final List<String> HEADERS = List.of("ISBN", "Tên sách", "Tác giả", "Thể loại", "Nhà xuất bản",
            "Năm XB", "Giá", "Tổng số bản", "Còn sẵn");

    private final BookRepository books;
    private final BookCopyRepository copies;
    private final Clock clock;

    public BookExportService(BookRepository books, BookCopyRepository copies, Clock clock) {
        this.books = books;
        this.copies = copies;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public ExcelFile export(BookSearchCriteria criteria) {
        List<Book> found = books.findAll(BookSpecifications.search(criteria),
                PageRequest.of(0, MAX_ROWS, Sort.by("title").and(Sort.by("id")))).getContent();
        List<Long> ids = found.stream().map(Book::getId).toList();
        Map<Long, BookCopyCount> counts = ids.isEmpty() ? Map.of()
                : copies.countByBookIds(ids).stream()
                        .collect(Collectors.toMap(BookCopyCount::bookId, Function.identity()));

        List<List<Object>> rows = new ArrayList<>();
        for (Book book : found) {
            BookCopyCount count = counts.get(book.getId());
            List<Object> row = new ArrayList<>();
            row.add(book.getIsbn());
            row.add(book.getTitle());
            row.add(book.getAuthors().stream().map(Author::getName).sorted(String.CASE_INSENSITIVE_ORDER)
                    .collect(Collectors.joining("; ")));
            row.add(book.getCategory().getName());
            row.add(book.getPublisher().getName());
            row.add(book.getPublishYear());
            row.add(new Money(book.getPrice()));
            row.add(count == null || count.total() == null ? 0L : count.total());
            row.add(count == null || count.available() == null ? 0L : count.available());
            rows.add(row);
        }
        String filename = "sach-" + DateTimeFormatter.BASIC_ISO_DATE.format(LocalDate.now(clock)) + ".xlsx";
        return new ExcelFile(filename, ExcelWriter.write("Sách", HEADERS, rows));
    }
}
