package vn.edu.hutech.thuvien.loan.service;

import java.io.ByteArrayOutputStream;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import org.springframework.stereotype.Component;

import vn.edu.hutech.thuvien.common.pdf.PdfFonts;
import vn.edu.hutech.thuvien.config.ClockConfig;
import vn.edu.hutech.thuvien.loan.entity.Fine;
import vn.edu.hutech.thuvien.loan.entity.FineReason;

/** Vẽ biên nhận thu tiền phạt (PDF khổ A5, tiếng Việt có dấu). */
@Component
public class FineReceiptRenderer {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final PdfFonts fonts;

    public FineReceiptRenderer(PdfFonts fonts) {
        this.fonts = fonts;
    }

    /** Số biên nhận: BN + 6 chữ số theo id khoản phạt. */
    public static String receiptNumber(Fine fine) {
        return "BN" + String.format("%06d", fine.getId());
    }

    /** Định dạng tiền VND: 30000 -> "30.000 đ". */
    public static String formatMoney(long amount) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setGroupingSeparator('.');
        return new DecimalFormat("#,##0", symbols).format(amount) + " đ";
    }

    /** Khoản phạt phải đã thu (paidAt, collectedBy có giá trị) và nạp sẵn độc giả, sách. */
    public byte[] render(Fine fine) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A5, 36, 36, 40, 40);
        try {
            PdfWriter.getInstance(document, out);
            document.open();

            Paragraph title = new Paragraph("BIÊN NHẬN THU TIỀN PHẠT", fonts.bold(16));
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(4);
            document.add(title);
            Paragraph library = new Paragraph("Thư viện", fonts.regular(10));
            library.setAlignment(Element.ALIGN_CENTER);
            library.setSpacingAfter(16);
            document.add(library);

            PdfPTable table = new PdfPTable(new float[] {35, 65});
            table.setWidthPercentage(100);
            row(table, "Số biên nhận", receiptNumber(fine), false);
            row(table, "Độc giả", fine.getReader().getFullName(), false);
            row(table, "Mã thẻ", fine.getReader().getCardNumber(), false);
            row(table, "Sách", bookTitle(fine), false);
            row(table, "Lý do", reasonText(fine.getReason()), false);
            row(table, "Số tiền", formatMoney(fine.getAmount()), true);
            row(table, "Người thu", fine.getCollectedBy(), false);
            row(table, "Thời gian", fine.getPaidAt() == null ? ""
                    : TIME.format(ZonedDateTime.ofInstant(fine.getPaidAt(), ClockConfig.ZONE)), false);
            document.add(table);

            PdfPTable signatures = new PdfPTable(2);
            signatures.setWidthPercentage(100);
            signatures.setSpacingBefore(28);
            signatures.addCell(signature("Người nộp tiền"));
            signatures.addCell(signature("Người thu tiền"));
            document.add(signatures);
        } catch (Exception e) {
            throw new IllegalStateException("Không tạo được biên nhận PDF", e);
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
        return out.toByteArray();
    }

    private void row(PdfPTable table, String label, String value, boolean emphasize) {
        table.addCell(cell(label, fonts.regular(10)));
        table.addCell(cell(value == null ? "" : value, emphasize ? fonts.bold(12) : fonts.bold(10)));
    }

    private static PdfPCell cell(String text, com.lowagie.text.Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPaddingBottom(7);
        return cell;
    }

    private PdfPCell signature(String text) {
        Paragraph p = new Paragraph(text, fonts.regular(10));
        p.setAlignment(Element.ALIGN_CENTER);
        PdfPCell cell = new PdfPCell();
        cell.addElement(p);
        cell.setBorder(Rectangle.NO_BORDER);
        return cell;
    }

    private static String bookTitle(Fine fine) {
        return fine.getLoanItem() == null ? "—" : fine.getLoanItem().getCopy().getBook().getTitle();
    }

    private static String reasonText(FineReason reason) {
        if (reason == null) {
            return "";
        }
        return switch (reason) {
            case OVERDUE -> "Trả sách trễ hạn";
            case DAMAGED -> "Sách bị hư hỏng";
            case LOST -> "Làm mất sách";
        };
    }
}
