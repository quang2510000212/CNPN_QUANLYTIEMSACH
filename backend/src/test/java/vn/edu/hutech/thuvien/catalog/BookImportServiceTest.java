package vn.edu.hutech.thuvien.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.Clock;
import java.time.Instant;
import java.util.List;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import vn.edu.hutech.thuvien.catalog.entity.Book;
import vn.edu.hutech.thuvien.catalog.entity.BookCopy;
import vn.edu.hutech.thuvien.catalog.repository.AuthorRepository;
import vn.edu.hutech.thuvien.catalog.repository.BookCopyRepository;
import vn.edu.hutech.thuvien.catalog.repository.BookRepository;
import vn.edu.hutech.thuvien.catalog.repository.CategoryRepository;
import vn.edu.hutech.thuvien.catalog.repository.PublisherRepository;
import vn.edu.hutech.thuvien.catalog.service.BookImportResult;
import vn.edu.hutech.thuvien.catalog.service.BookImportService;
import vn.edu.hutech.thuvien.common.exception.BusinessException;

@ExtendWith(MockitoExtension.class)
class BookImportServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-12T03:00:00Z"),
            java.time.ZoneId.of("Asia/Ho_Chi_Minh"));

    @Mock
    BookRepository books;
    @Mock
    BookCopyRepository copies;
    @Mock
    AuthorRepository authors;
    @Mock
    CategoryRepository categories;
    @Mock
    PublisherRepository publishers;

    BookImportService service;

    @BeforeEach
    void setUp() {
        service = new BookImportService(books, copies, authors, categories, publishers, CLOCK);
        lenient().when(authors.save(any())).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(categories.save(any())).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(publishers.save(any())).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(books.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    /** rows: mỗi phần tử là một dòng dữ liệu 9 cột; thêm dòng tiêu đề ở đầu. */
    private static byte[] xlsx(String[]... rows) throws Exception {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Sách");
            Row head = sheet.createRow(0);
            String[] headers = {"ISBN", "Tên sách", "Tác giả", "Thể loại", "NXB", "Năm XB", "Giá", "Mô tả", "Số bản"};
            for (int i = 0; i < headers.length; i++) {
                head.createCell(i).setCellValue(headers[i]);
            }
            for (int r = 0; r < rows.length; r++) {
                Row row = sheet.createRow(r + 1);
                for (int c = 0; c < rows[r].length; c++) {
                    row.createCell(c).setCellValue(rows[r][c]);
                }
            }
            wb.write(out);
            return out.toByteArray();
        }
    }

    private static MockMultipartFile file(byte[] content) {
        return new MockMultipartFile("file", "sach.xlsx", "application/octet-stream", content);
    }

    private static String[] row(String isbn, String title, String authors, String category, String publisher,
                                String year, String price, String desc, String copies) {
        return new String[] {isbn, title, authors, category, publisher, year, price, desc, copies};
    }

    private static final String[] GOOD = row("978-0-13-235088-4", "Clean Code", "Robert C. Martin; Dưới Cờ",
            "Tin học", "Prentice Hall", "2008", "300000", "Mô tả", "2");

    @Test
    void importsValidRowCreatingNewItemsAndSequentialBarcodes() throws Exception {
        when(copies.maxAutoBarcodeNumber()).thenReturn(42L);

        BookImportResult result = service.importBooks(file(xlsx(GOOD)), false);

        assertThat(result.imported()).isEqualTo(1);
        assertThat(result.skipped()).isZero();
        assertThat(result.errors()).isEmpty();
        ArgumentCaptor<Book> book = ArgumentCaptor.forClass(Book.class);
        verify(books).save(book.capture());
        assertThat(book.getValue().getAuthors()).hasSize(2);
        assertThat(book.getValue().getCategory().getName()).isEqualTo("Tin học");
        assertThat(book.getValue().getPublishYear()).isEqualTo(2008);
        assertThat(book.getValue().getPrice()).isEqualTo(300000L);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Iterable<BookCopy>> saved = ArgumentCaptor.forClass(Iterable.class);
        verify(copies).saveAll(saved.capture());
        assertThat(saved.getValue()).extracting(BookCopy::getBarcode).containsExactly("BC000043", "BC000044");
    }

    @Test
    void errorsWithoutSkipWriteNothing() throws Exception {
        when(books.findAllIsbns()).thenReturn(List.of("9780132350884"));
        byte[] data = xlsx(GOOD,
                row("123", "", "", "", "", "abc", "-5", "", "99"),
                row("978-3-16-148410-0", "Sách tốt", "A", "B", "C", "", "", "", ""));

        BookImportResult result = service.importBooks(file(data), false);

        assertThat(result.imported()).isZero();
        assertThat(result.skipped()).isEqualTo(2);
        assertThat(result.errors()).extracting(BookImportResult.RowError::row).containsExactly(2, 3);
        assertThat(result.errors().get(0).message()).contains("đã tồn tại");
        assertThat(result.errors().get(1).message()).contains("ISBN", "Tên sách", "tác giả", "Năm", "Giá", "Số bản");
        verify(books, never()).save(any());
        verify(copies, never()).saveAll(any());
    }

    @Test
    void skipErrorsImportsValidRowsOnly() throws Exception {
        byte[] data = xlsx(GOOD, row("bad", "X", "A", "B", "C", "", "", "", ""));

        BookImportResult result = service.importBooks(file(data), true);

        assertThat(result.imported()).isEqualTo(1);
        assertThat(result.skipped()).isEqualTo(1);
        assertThat(result.errors()).hasSize(1);
        assertThat(result.errors().get(0).row()).isEqualTo(3);
        verify(books).save(any(Book.class));
    }

    @Test
    void duplicateIsbnInsideFileIsReported() throws Exception {
        byte[] data = xlsx(GOOD, row("9780132350884", "Bản trùng", "A", "B", "C", "", "", "", "0"));

        BookImportResult result = service.importBooks(file(data), false);

        assertThat(result.errors()).hasSize(1);
        assertThat(result.errors().get(0).row()).isEqualTo(3);
        assertThat(result.errors().get(0).message()).contains("trùng với dòng 2");
        verify(books, never()).save(any());
    }

    @Test
    void rejectsNonXlsxContent() {
        MockMultipartFile fake = file("không phải excel".getBytes());
        assertThatThrownBy(() -> service.importBooks(fake, false)).isInstanceOf(BusinessException.class);
    }

    @Test
    void rejectsWrongExtensionAndOversizeFile() {
        MockMultipartFile csv = new MockMultipartFile("file", "sach.csv", "text/csv", "a,b".getBytes());
        assertThatThrownBy(() -> service.importBooks(csv, false)).isInstanceOf(BusinessException.class);

        MockMultipartFile big = new MockMultipartFile("file", "sach.xlsx", "application/octet-stream",
                new byte[5 * 1024 * 1024 + 1]);
        assertThatThrownBy(() -> service.importBooks(big, false))
                .isInstanceOf(BusinessException.class).hasMessageContaining("5MB");
    }

    @Test
    void templateIsReadableWorkbookWithBoldHeaderAndExampleRow() throws Exception {
        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(service.template()))) {
            Sheet sheet = wb.getSheetAt(0);
            assertThat(sheet.getRow(0).getCell(0).getStringCellValue()).isEqualTo("ISBN");
            assertThat(sheet.getRow(0).getCell(8).getStringCellValue()).isEqualTo("Số bản");
            assertThat(wb.getFontAt(sheet.getRow(0).getCell(0).getCellStyle().getFontIndex()).getBold()).isTrue();
            assertThat(sheet.getRow(1).getCell(1).getStringCellValue()).isEqualTo("Clean Code");
        }
    }
}
