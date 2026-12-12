package vn.edu.hutech.thuvien.loan.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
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
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

import vn.edu.hutech.thuvien.catalog.entity.Book;
import vn.edu.hutech.thuvien.catalog.entity.BookCopy;
import vn.edu.hutech.thuvien.common.excel.ExcelFile;
import vn.edu.hutech.thuvien.loan.entity.Loan;
import vn.edu.hutech.thuvien.loan.entity.LoanItem;
import vn.edu.hutech.thuvien.loan.repository.LoanItemRepository;
import vn.edu.hutech.thuvien.loan.repository.LoanRepository;
import vn.edu.hutech.thuvien.reader.entity.Reader;

@ExtendWith(MockitoExtension.class)
class LoanExportServiceTest {

    @Mock
    LoanRepository loans;
    @Mock
    LoanItemRepository loanItems;

    @Test
    void exportsOneRowPerItemWithStatus() throws Exception {
        Clock clock = Clock.fixed(Instant.parse("2026-12-12T03:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"));
        Reader reader = new Reader();
        reader.setCardNumber("DG000001");
        reader.setFullName("Nguyễn An");
        Loan loan = new Loan();
        ReflectionTestUtils.setField(loan, "id", 5L);
        loan.setReader(reader);
        loan.setCreatedAt(Instant.parse("2026-12-01T02:00:00Z"));

        Book book = new Book();
        book.setTitle("Clean Code");
        BookCopy copy = new BookCopy();
        copy.setBook(book);
        copy.setBarcode("BC000001");
        LoanItem overdue = new LoanItem();
        overdue.setLoan(loan);
        overdue.setCopy(copy);
        overdue.setDueDate(LocalDate.of(2026, 12, 10));
        LoanItem returned = new LoanItem();
        returned.setLoan(loan);
        returned.setCopy(copy);
        returned.setDueDate(LocalDate.of(2026, 12, 10));
        returned.setReturnedAt(Instant.parse("2026-12-09T02:00:00Z"));

        when(loans.findAll(any(Specification.class), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(loan)));
        when(loanItems.findByLoanIds(List.of(5L))).thenReturn(List.of(overdue, returned));

        ExcelFile file = new LoanExportService(loans, loanItems, clock).export(null, null, false);

        assertThat(file.filename()).isEqualTo("phieu-muon-20261212.xlsx");
        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(file.content()))) {
            Sheet sheet = wb.getSheetAt(0);
            DataFormatter fmt = new DataFormatter(java.util.Locale.US);
            assertThat(sheet.getLastRowNum()).isEqualTo(2);
            assertThat(fmt.formatCellValue(sheet.getRow(1).getCell(6))).isEqualTo("10/12/2026");
            assertThat(fmt.formatCellValue(sheet.getRow(1).getCell(8))).isEqualTo("Quá hạn");
            assertThat(fmt.formatCellValue(sheet.getRow(2).getCell(8))).isEqualTo("Đã trả");
            assertThat(fmt.formatCellValue(sheet.getRow(2).getCell(7))).isEqualTo("09/12/2026 09:00");
        }
    }
}
