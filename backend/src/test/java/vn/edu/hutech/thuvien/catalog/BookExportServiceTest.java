package vn.edu.hutech.thuvien.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import vn.edu.hutech.thuvien.catalog.entity.Author;
import vn.edu.hutech.thuvien.catalog.entity.Book;
import vn.edu.hutech.thuvien.catalog.entity.Category;
import vn.edu.hutech.thuvien.catalog.entity.Publisher;
import vn.edu.hutech.thuvien.catalog.repository.BookCopyCount;
import vn.edu.hutech.thuvien.catalog.repository.BookCopyRepository;
import vn.edu.hutech.thuvien.catalog.repository.BookRepository;
import vn.edu.hutech.thuvien.catalog.service.BookExportService;
import vn.edu.hutech.thuvien.catalog.service.BookSearchCriteria;
import vn.edu.hutech.thuvien.common.excel.ExcelFile;

@ExtendWith(MockitoExtension.class)
class BookExportServiceTest {

    @Mock
    BookRepository books;
    @Mock
    BookCopyRepository copies;

    @Test
    void exportsRowsWithCountsAndDatedFilename() throws Exception {
        Book book = new Book();
        ReflectionTestUtils.setField(book, "id", 7L);
        book.setIsbn("9780132350884");
        book.setTitle("Clean Code");
        Category category = new Category();
        category.setName("Tin học");
        Publisher publisher = new Publisher();
        publisher.setName("Prentice Hall");
        Author a1 = new Author();
        a1.setName("Robert C. Martin");
        Author a2 = new Author();
        a2.setName("An");
        book.setCategory(category);
        book.setPublisher(publisher);
        book.getAuthors().add(a1);
        book.getAuthors().add(a2);
        book.setPublishYear(2008);
        book.setPrice(300000);
        when(books.findAll(any(org.springframework.data.jpa.domain.Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(book)));
        when(copies.countByBookIds(List.of(7L))).thenReturn(List.of(new BookCopyCount(7L, 3L, 2L)));

        Clock clock = Clock.fixed(Instant.parse("2026-12-12T03:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"));
        ExcelFile file = new BookExportService(books, copies, clock)
                .export(new BookSearchCriteria(null, null, null, null, null, null, false));

        assertThat(file.filename()).isEqualTo("sach-20261212.xlsx");
        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(file.content()))) {
            Sheet sheet = wb.getSheetAt(0);
            DataFormatter fmt = new DataFormatter(java.util.Locale.US);
            assertThat(sheet.getRow(0).getCell(1).getStringCellValue()).isEqualTo("Tên sách");
            assertThat(fmt.formatCellValue(sheet.getRow(1).getCell(2))).isEqualTo("An; Robert C. Martin");
            assertThat(fmt.formatCellValue(sheet.getRow(1).getCell(6))).isEqualTo("300,000");
            assertThat(fmt.formatCellValue(sheet.getRow(1).getCell(7))).isEqualTo("3");
            assertThat(fmt.formatCellValue(sheet.getRow(1).getCell(8))).isEqualTo("2");
        }
    }
}
