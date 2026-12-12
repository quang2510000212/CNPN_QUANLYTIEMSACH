package vn.edu.hutech.thuvien.loan.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import org.junit.jupiter.api.Test;

import vn.edu.hutech.thuvien.catalog.entity.Book;
import vn.edu.hutech.thuvien.catalog.entity.BookCopy;
import vn.edu.hutech.thuvien.common.pdf.PdfFonts;
import vn.edu.hutech.thuvien.loan.entity.Fine;
import vn.edu.hutech.thuvien.loan.entity.FineReason;
import vn.edu.hutech.thuvien.loan.entity.FineStatus;
import vn.edu.hutech.thuvien.loan.entity.LoanItem;
import vn.edu.hutech.thuvien.reader.entity.Reader;

class FineReceiptRendererTest {

    private final FineReceiptRenderer renderer = new FineReceiptRenderer(new PdfFonts());

    static Fine paidFine(long id, long amount) {
        Book book = new Book();
        book.setId(10L);
        book.setTitle("Lập trình Java căn bản");
        BookCopy copy = new BookCopy();
        copy.setId(1L);
        copy.setBook(book);
        LoanItem item = new LoanItem();
        item.setId(3L);
        item.setCopy(copy);
        Reader reader = new Reader();
        reader.setId(7L);
        reader.setFullName("Nguyễn Văn Ánh");
        reader.setCardNumber("DG000007");
        Fine fine = new Fine();
        fine.setId(id);
        fine.setReader(reader);
        fine.setLoanItem(item);
        fine.setAmount(amount);
        fine.setReason(FineReason.OVERDUE);
        fine.setStatus(FineStatus.PAID);
        fine.setPaidAt(Instant.parse("2026-12-12T03:00:00Z"));
        fine.setCollectedBy("thuthu");
        return fine;
    }

    @Test
    void rendersNonEmptyPdf() {
        byte[] pdf = renderer.render(paidFine(12, 30000));

        assertThat(pdf.length).isGreaterThan(1000);
        assertThat(new String(pdf, 0, 4, StandardCharsets.ISO_8859_1)).isEqualTo("%PDF");
    }

    @Test
    void rendersFineWithoutLoanItem() {
        Fine fine = paidFine(13, 5000);
        fine.setLoanItem(null);

        byte[] pdf = renderer.render(fine);

        assertThat(new String(pdf, 0, 4, StandardCharsets.ISO_8859_1)).isEqualTo("%PDF");
    }

    @Test
    void formatsMoneyWithDotGrouping() {
        assertThat(FineReceiptRenderer.formatMoney(30000)).isEqualTo("30.000 đ");
        assertThat(FineReceiptRenderer.formatMoney(1250000)).isEqualTo("1.250.000 đ");
        assertThat(FineReceiptRenderer.formatMoney(500)).isEqualTo("500 đ");
    }

    @Test
    void receiptNumberIsPaddedFineId() {
        assertThat(FineReceiptRenderer.receiptNumber(paidFine(12, 1))).isEqualTo("BN000012");
    }
}
