package vn.edu.hutech.thuvien.common.excel;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import vn.edu.hutech.thuvien.common.excel.ExcelWriter.Money;

class ExcelWriterTest {

    @Test
    void writesBoldHeaderFormattedDatesMoneyAndTotalRow() throws Exception {
        List<Object> row = Arrays.asList("Clean Code", LocalDate.of(2026, 12, 5), new Money(1234567), 3,
                Instant.parse("2026-12-05T03:30:00Z"), null);
        byte[] bytes = ExcelWriter.write("Thử", List.of("Báo cáo thử", "Kỳ: tháng 12"),
                List.of("Tên", "Ngày", "Tiền", "SL", "Giờ", "Trống"), List.<List<Object>>of(row),
                Arrays.asList("Tổng", null, new Money(1234567), 3, null, null));

        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            Sheet sheet = wb.getSheet("Thử");
            DataFormatter fmt = new DataFormatter(java.util.Locale.US);
            assertThat(fmt.formatCellValue(sheet.getRow(0).getCell(0))).isEqualTo("Báo cáo thử");
            // dòng 0-1 tiêu đề, dòng 2 trống, dòng 3 header, dòng 4 dữ liệu, dòng 5 tổng
            Cell header = sheet.getRow(3).getCell(0);
            assertThat(header.getStringCellValue()).isEqualTo("Tên");
            assertThat(wb.getFontAt(header.getCellStyle().getFontIndex()).getBold()).isTrue();

            Row data = new Row(sheet.getRow(4), fmt);
            assertThat(data.text(0)).isEqualTo("Clean Code");
            assertThat(data.text(1)).isEqualTo("05/12/2026");
            assertThat(data.text(2)).isEqualTo("1,234,567");
            assertThat(data.text(3)).isEqualTo("3");
            assertThat(data.text(4)).isEqualTo("05/12/2026 10:30");

            Row total = new Row(sheet.getRow(5), fmt);
            assertThat(total.text(0)).isEqualTo("Tổng");
            assertThat(total.text(2)).isEqualTo("1,234,567");
            assertThat(sheet.getColumnWidth(0)).isGreaterThan(8 * 256);
        }
    }

    @Test
    void writesHeaderOnlyWhenNoRows() throws Exception {
        byte[] bytes = ExcelWriter.write("Rỗng", List.of("A", "B"), List.of());
        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            assertThat(wb.getSheetAt(0).getLastRowNum()).isZero();
            assertThat(wb.getSheetAt(0).getRow(0).getCell(1).getStringCellValue()).isEqualTo("B");
        }
    }

    private record Row(org.apache.poi.ss.usermodel.Row row, DataFormatter fmt) {
        String text(int col) {
            return fmt.formatCellValue(row.getCell(col));
        }
    }
}
