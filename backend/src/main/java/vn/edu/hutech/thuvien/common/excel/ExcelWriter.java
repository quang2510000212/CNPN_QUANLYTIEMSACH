package vn.edu.hutech.thuvien.common.excel;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.DecimalFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CreationHelper;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import vn.edu.hutech.thuvien.config.ClockConfig;

/**
 * Ghi file Excel (.xlsx) một sheet: dòng tiêu đề in đậm, ngày dd/MM/yyyy, tiền #,##0, độ rộng cột tự tính theo nội dung.
 * Kiểu giá trị ô: String, Number (số), {@link Money} (tiền), LocalDate, LocalDateTime, Instant (giờ Việt Nam), null (ô trống).
 */
public final class ExcelWriter {

    public static final String XLSX_CONTENT_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private static final int MAX_WIDTH_CHARS = 60;
    private static final int MAX_TEXT = 32000;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private ExcelWriter() {
    }

    /** Số tiền VND, hiển thị định dạng #,##0. */
    public record Money(long amount) {
    }

    /** Sheet gồm một dòng tiêu đề và các dòng dữ liệu. */
    public static byte[] write(String sheetName, List<String> headers, List<List<Object>> rows) {
        return write(sheetName, List.of(), headers, rows, null);
    }

    /**
     * Sheet có thêm các dòng tiêu đề báo cáo ở đầu (in đậm, mỗi dòng một ô) và dòng tổng cộng ở cuối (in đậm, có thể null).
     */
    public static byte[] write(String sheetName, List<String> titleLines, List<String> headers,
                               List<List<Object>> rows, List<Object> totalRow) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Styles styles = new Styles(workbook);
            Sheet sheet = workbook.createSheet(sheetName);
            int[] widths = new int[headers.size()];

            int rowIndex = 0;
            for (String line : titleLines) {
                Cell cell = sheet.createRow(rowIndex++).createCell(0);
                cell.setCellValue(line);
                cell.setCellStyle(styles.bold);
            }
            if (!titleLines.isEmpty()) {
                rowIndex++; // dòng trống giữa tiêu đề và bảng
            }

            Row head = sheet.createRow(rowIndex++);
            for (int c = 0; c < headers.size(); c++) {
                Cell cell = head.createCell(c);
                cell.setCellValue(headers.get(c));
                cell.setCellStyle(styles.bold);
                widths[c] = Math.max(widths[c], headers.get(c).length());
            }
            for (List<Object> values : rows) {
                writeRow(sheet.createRow(rowIndex++), values, styles, widths, false);
            }
            if (totalRow != null) {
                writeRow(sheet.createRow(rowIndex), totalRow, styles, widths, true);
            }
            for (int c = 0; c < widths.length; c++) {
                sheet.setColumnWidth(c, (Math.min(widths[c], MAX_WIDTH_CHARS) + 2) * 256);
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Không tạo được file Excel", e);
        }
    }

    private static void writeRow(Row row, List<Object> values, Styles styles, int[] widths, boolean bold) {
        for (int c = 0; c < values.size() && c < widths.length; c++) {
            Object value = values.get(c);
            if (value == null) {
                continue;
            }
            Cell cell = row.createCell(c);
            String shown;
            CellStyle style;
            if (value instanceof Money money) {
                cell.setCellValue((double) money.amount());
                style = bold ? styles.boldMoney : styles.money;
                shown = new DecimalFormat("#,##0").format(money.amount());
            } else if (value instanceof Number number) {
                cell.setCellValue(number.doubleValue());
                style = bold ? styles.bold : null;
                shown = String.valueOf(number);
            } else if (value instanceof LocalDate date) {
                cell.setCellValue(toDate(date.atStartOfDay()));
                style = styles.date;
                shown = DATE.format(date);
            } else if (value instanceof LocalDateTime dateTime) {
                cell.setCellValue(toDate(dateTime));
                style = styles.dateTime;
                shown = DATE_TIME.format(dateTime);
            } else if (value instanceof Instant instant) {
                LocalDateTime local = LocalDateTime.ofInstant(instant, ClockConfig.ZONE);
                cell.setCellValue(toDate(local));
                style = styles.dateTime;
                shown = DATE_TIME.format(local);
            } else {
                String text = value.toString();
                shown = text.length() > MAX_TEXT ? text.substring(0, MAX_TEXT) : text;
                cell.setCellValue(shown);
                style = bold ? styles.bold : null;
            }
            if (style != null) {
                cell.setCellStyle(style);
            }
            widths[c] = Math.max(widths[c], shown.length());
        }
    }

    /** Giữ nguyên giờ trên đồng hồ khi POI đổi Date sang số ngày của Excel (POI dùng múi giờ mặc định). */
    private static Date toDate(LocalDateTime dateTime) {
        return Date.from(dateTime.atZone(ZoneId.systemDefault()).toInstant());
    }

    private static final class Styles {
        final CellStyle bold;
        final CellStyle money;
        final CellStyle boldMoney;
        final CellStyle date;
        final CellStyle dateTime;

        Styles(Workbook workbook) {
            CreationHelper helper = workbook.getCreationHelper();
            Font boldFont = workbook.createFont();
            boldFont.setBold(true);

            bold = workbook.createCellStyle();
            bold.setFont(boldFont);

            money = workbook.createCellStyle();
            money.setDataFormat(helper.createDataFormat().getFormat("#,##0"));

            boldMoney = workbook.createCellStyle();
            boldMoney.setFont(boldFont);
            boldMoney.setDataFormat(helper.createDataFormat().getFormat("#,##0"));

            date = workbook.createCellStyle();
            date.setDataFormat(helper.createDataFormat().getFormat("dd/MM/yyyy"));

            dateTime = workbook.createCellStyle();
            dateTime.setDataFormat(helper.createDataFormat().getFormat("dd/MM/yyyy HH:mm"));
        }
    }
}
