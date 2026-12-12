package vn.edu.hutech.thuvien.report.service;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import org.springframework.stereotype.Component;

import vn.edu.hutech.thuvien.common.excel.ExcelWriter.Money;
import vn.edu.hutech.thuvien.common.pdf.PdfFonts;
import vn.edu.hutech.thuvien.config.ClockConfig;
import vn.edu.hutech.thuvien.loan.service.FineReceiptRenderer;

/** Vẽ báo cáo dạng bảng có kẻ ra PDF A4 ngang, tiếng Việt có dấu (font DejaVu nhúng). */
@Component
public class ReportPdfRenderer {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final PdfFonts fonts;

    public ReportPdfRenderer(PdfFonts fonts) {
        this.fonts = fonts;
    }

    public byte[] render(ReportData data) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4.rotate(), 36, 36, 36, 36);
        try {
            PdfWriter.getInstance(document, out);
            document.open();

            Paragraph title = new Paragraph(data.title(), fonts.bold(16));
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(8);
            document.add(title);
            for (String line : data.infoLines()) {
                Paragraph p = new Paragraph(line, fonts.regular(10));
                p.setSpacingAfter(2);
                document.add(p);
            }

            PdfPTable table = new PdfPTable(data.widths());
            table.setWidthPercentage(100);
            table.setSpacingBefore(10);
            table.setHeaderRows(1);
            for (String header : data.headers()) {
                PdfPCell cell = cell(header, fonts.bold(10), Element.ALIGN_CENTER);
                cell.setGrayFill(0.9f);
                table.addCell(cell);
            }
            for (java.util.List<Object> row : data.rows()) {
                addRow(table, row, fonts.regular(9));
            }
            if (data.totalRow() != null) {
                addRow(table, data.totalRow(), fonts.bold(9));
            }
            document.add(table);
        } catch (Exception e) {
            throw new IllegalStateException("Không tạo được báo cáo PDF", e);
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
        return out.toByteArray();
    }

    private void addRow(PdfPTable table, java.util.List<Object> values, Font font) {
        for (int c = 0; c < table.getNumberOfColumns(); c++) {
            Object value = c < values.size() ? values.get(c) : null;
            int align = value instanceof Number || value instanceof Money ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT;
            table.addCell(cell(text(value), font, align));
        }
    }

    private static PdfPCell cell(String text, Font font, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(align);
        cell.setPadding(4);
        return cell;
    }

    static String text(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof Money money) {
            return FineReceiptRenderer.formatMoney(money.amount());
        }
        if (value instanceof LocalDate date) {
            return DATE.format(date);
        }
        if (value instanceof java.time.Instant instant) {
            return DATE_TIME.format(LocalDateTime.ofInstant(instant, ClockConfig.ZONE));
        }
        return value.toString();
    }
}
