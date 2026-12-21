package vn.edu.hutech.thuvien.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;

import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import vn.edu.hutech.thuvien.catalog.entity.Book;
import vn.edu.hutech.thuvien.catalog.entity.BookCopy;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.pdf.PdfFonts;
import vn.edu.hutech.thuvien.loan.entity.Fine;
import vn.edu.hutech.thuvien.loan.entity.FineReason;
import vn.edu.hutech.thuvien.loan.entity.FineStatus;
import vn.edu.hutech.thuvien.loan.entity.Loan;
import vn.edu.hutech.thuvien.loan.entity.LoanItem;
import vn.edu.hutech.thuvien.loan.entity.LoanRules;
import vn.edu.hutech.thuvien.loan.repository.DayCount;
import vn.edu.hutech.thuvien.loan.repository.FineRepository;
import vn.edu.hutech.thuvien.loan.repository.LoanItemRepository;
import vn.edu.hutech.thuvien.loan.service.LoanRulesService;
import vn.edu.hutech.thuvien.reader.entity.Reader;
import vn.edu.hutech.thuvien.report.service.ReportFile;
import vn.edu.hutech.thuvien.report.service.ReportFormat;
import vn.edu.hutech.thuvien.report.service.ReportPdfRenderer;
import vn.edu.hutech.thuvien.report.service.ReportService;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-12T03:00:00Z"),
            ZoneId.of("Asia/Ho_Chi_Minh"));

    @Mock
    LoanItemRepository loanItems;
    @Mock
    FineRepository fines;
    @Mock
    LoanRulesService loanRules;

    ReportService service;

    @BeforeEach
    void setUp() {
        service = new ReportService(loanItems, fines, loanRules, new ReportPdfRenderer(new PdfFonts()), CLOCK);
    }

    private static DayCount day(String day, long count) {
        return new DayCount() {
            @Override
            public String getDay() {
                return day;
            }

            @Override
            public Long getCnt() {
                return count;
            }
        };
    }

    private static Sheet sheet(ReportFile file, Workbook[] holder) throws Exception {
        holder[0] = new XSSFWorkbook(new ByteArrayInputStream(file.content()));
        return holder[0].getSheetAt(0);
    }

    private static String cell(Sheet sheet, int row, int col) {
        return new DataFormatter(Locale.US).formatCellValue(sheet.getRow(row).getCell(col));
    }

    @Test
    void loansReportXlsxHasOneRowPerDayAndTotals() throws Exception {
        when(loanItems.countBorrowedByDay(any(Instant.class), any(Instant.class)))
                .thenReturn(List.of(day("2026-12-01", 3), day("2026-12-03", 2)));
        when(loanItems.countReturnedByDay(any(Instant.class), any(Instant.class)))
                .thenReturn(List.of(day("2026-12-02", 4)));
        when(loanItems.countOverdueByDueDate(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 3)))
                .thenReturn(List.of(day("2026-12-03", 1)));

        ReportFile file = service.loans(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 3), ReportFormat.XLSX);

        assertThat(file.filename()).isEqualTo("bao-cao-muon-tra-20261212.xlsx");
        Workbook[] wb = new Workbook[1];
        try {
            Sheet sheet = sheet(file, wb);
            // dòng 0-2: tiêu đề, kỳ, ngày lập; dòng 3 trống; dòng 4 header; 5-7 dữ liệu; 8 tổng
            assertThat(cell(sheet, 0, 0)).isEqualTo("BÁO CÁO MƯỢN TRẢ SÁCH");
            assertThat(cell(sheet, 1, 0)).isEqualTo("Kỳ báo cáo: 01/12/2026 - 03/12/2026");
            assertThat(cell(sheet, 4, 1)).isEqualTo("Lượt mượn");
            assertThat(cell(sheet, 5, 0)).isEqualTo("01/12/2026");
            assertThat(cell(sheet, 5, 1)).isEqualTo("3");
            assertThat(cell(sheet, 6, 2)).isEqualTo("4");
            assertThat(cell(sheet, 7, 3)).isEqualTo("1");
            assertThat(cell(sheet, 8, 0)).isEqualTo("Tổng cộng");
            assertThat(cell(sheet, 8, 1)).isEqualTo("5");
            assertThat(cell(sheet, 8, 2)).isEqualTo("4");
            assertThat(cell(sheet, 8, 3)).isEqualTo("1");
        } finally {
            wb[0].close();
        }
    }

    @Test
    void loansReportPdfStartsWithPdfHeader() {
        when(loanItems.countBorrowedByDay(any(Instant.class), any(Instant.class))).thenReturn(List.of());
        when(loanItems.countReturnedByDay(any(Instant.class), any(Instant.class))).thenReturn(List.of());
        when(loanItems.countOverdueByDueDate(any(LocalDate.class), any(LocalDate.class))).thenReturn(List.of());

        ReportFile file = service.loans(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 7), ReportFormat.PDF);

        assertThat(file.contentType()).isEqualTo("application/pdf");
        assertThat(file.filename()).endsWith(".pdf");
        assertThat(new String(file.content(), 0, 4, java.nio.charset.StandardCharsets.ISO_8859_1)).isEqualTo("%PDF");
    }

    @Test
    void rejectsInvalidRanges() {
        LocalDate d = LocalDate.of(2026, 12, 1);
        assertThatThrownBy(() -> service.loans(d, d.minusDays(1), ReportFormat.PDF))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.fines(d, d.plusDays(366), ReportFormat.XLSX))
                .isInstanceOf(BusinessException.class).hasMessageContaining("366");
        verifyNoInteractions(loanItems, fines);
    }

    @Test
    void acceptsExactly366Days() {
        when(loanItems.countBorrowedByDay(any(Instant.class), any(Instant.class))).thenReturn(List.of());
        when(loanItems.countReturnedByDay(any(Instant.class), any(Instant.class))).thenReturn(List.of());
        when(loanItems.countOverdueByDueDate(any(LocalDate.class), any(LocalDate.class))).thenReturn(List.of());
        LocalDate from = LocalDate.of(2026, 1, 1);
        ReportFile file = service.loans(from, from.plusDays(365), ReportFormat.XLSX);
        assertThat(file.content()).isNotEmpty();
    }

    private static LoanItem overdueItem(LocalDate due) {
        Reader reader = new Reader();
        reader.setFullName("Nguyễn An");
        reader.setCardNumber("DG000001");
        Loan loan = new Loan();
        loan.setReader(reader);
        Book book = new Book();
        book.setTitle("Clean Code");
        BookCopy copy = new BookCopy();
        copy.setBook(book);
        copy.setBarcode("BC000001");
        LoanItem item = new LoanItem();
        item.setLoan(loan);
        item.setCopy(copy);
        item.setDueDate(due);
        return item;
    }

    @Test
    void overdueReportComputesDaysLateAndExpectedFine() throws Exception {
        LoanRules rules = new LoanRules();
        rules.setFinePerDay(5000);
        when(loanRules.current()).thenReturn(rules);
        when(loanItems.findOverdueOpen(any(LocalDate.class), any(Pageable.class)))
                .thenReturn(List.of(overdueItem(LocalDate.of(2026, 12, 9))));

        ReportFile xlsx = service.overdue(ReportFormat.XLSX);
        Workbook[] wb = new Workbook[1];
        try {
            Sheet sheet = sheet(xlsx, wb);
            // 0 tiêu đề, 1 tính đến, 2 số cuốn, 3 ngày lập, 4 trống, 5 header, 6 dữ liệu, 7 tổng
            assertThat(cell(sheet, 5, 0)).isEqualTo("Độc giả");
            assertThat(cell(sheet, 6, 0)).isEqualTo("Nguyễn An");
            assertThat(cell(sheet, 6, 4)).isEqualTo("09/12/2026");
            assertThat(cell(sheet, 6, 5)).isEqualTo("3");
            assertThat(cell(sheet, 6, 6)).isEqualTo("15,000");
            assertThat(cell(sheet, 7, 6)).isEqualTo("15,000");
        } finally {
            wb[0].close();
        }
        ReportFile pdf = service.overdue(ReportFormat.PDF);
        assertThat(new String(pdf.content(), 0, 4, java.nio.charset.StandardCharsets.ISO_8859_1)).isEqualTo("%PDF");
    }

    @Test
    void finesReportSeparatesPaidAndUnpaid() throws Exception {
        Reader reader = new Reader();
        reader.setFullName("Trần Bình");
        reader.setCardNumber("DG000002");
        Fine paid = fine(reader, 30000, FineStatus.PAID);
        Fine unpaid = fine(reader, 10000, FineStatus.UNPAID);
        when(fines.findCreatedBetween(any(Instant.class), any(Instant.class), any(Pageable.class)))
                .thenReturn(List.of(paid, unpaid));

        ReportFile file = service.fines(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 12), ReportFormat.XLSX);

        Workbook[] wb = new Workbook[1];
        try {
            Sheet sheet = sheet(file, wb);
            // 0 tiêu đề, 1 kỳ, 2 ngày lập, 3 tổng hợp, 4 trống, 5 header, 6-7 dữ liệu, 8 tổng
            assertThat(cell(sheet, 3, 0)).contains("Đã thu: 30.000 đ").contains("Chưa thu: 10.000 đ")
                    .contains("Tổng: 40.000 đ");
            assertThat(cell(sheet, 6, 6)).isEqualTo("Đã thu");
            assertThat(cell(sheet, 7, 6)).isEqualTo("Chưa thu");
            assertThat(cell(sheet, 7, 5)).isEqualTo("10,000");
            assertThat(cell(sheet, 8, 5)).isEqualTo("40,000");
        } finally {
            wb[0].close();
        }
    }

    private static Fine fine(Reader reader, long amount, FineStatus status) {
        Fine fine = new Fine();
        ReflectionTestUtils.setField(fine, "id", amount);
        fine.setReader(reader);
        fine.setAmount(amount);
        fine.setReason(FineReason.OVERDUE);
        fine.setStatus(status);
        fine.setCreatedAt(Instant.parse("2026-12-10T03:00:00Z"));
        return fine;
    }

    @Test
    void formatParsing() {
        assertThat(ReportFormat.parse("XLSX")).isEqualTo(ReportFormat.XLSX);
        assertThat(ReportFormat.parse(null)).isEqualTo(ReportFormat.PDF);
        assertThatThrownBy(() -> ReportFormat.parse("docx")).isInstanceOf(BusinessException.class);
    }
}
