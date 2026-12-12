package vn.edu.hutech.thuvien.loan.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.exception.ConflictException;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.common.pdf.PdfFonts;
import vn.edu.hutech.thuvien.loan.entity.Fine;
import vn.edu.hutech.thuvien.loan.entity.FineStatus;
import vn.edu.hutech.thuvien.loan.repository.FineRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FineServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-12T03:00:00Z"),
            ZoneId.of("Asia/Ho_Chi_Minh"));

    @Mock
    FineRepository fines;

    FineService service;

    @BeforeEach
    void setUp() {
        service = new FineService(fines, new FineReceiptRenderer(new PdfFonts()), CLOCK);
    }

    private static Fine unpaid() {
        Fine fine = FineReceiptRendererTest.paidFine(12, 30000);
        fine.setStatus(FineStatus.UNPAID);
        fine.setPaidAt(null);
        fine.setCollectedBy(null);
        return fine;
    }

    @Test
    void payMarksFinePaidWithCollectorAndTime() {
        Fine fine = unpaid();
        when(fines.findByIdForUpdate(12L)).thenReturn(Optional.of(fine));

        FineResponse res = service.pay(12L, "thuthu");

        assertThat(res.status()).isEqualTo(FineStatus.PAID);
        assertThat(res.collectedBy()).isEqualTo("thuthu");
        assertThat(res.paidAt()).isEqualTo(Instant.parse("2026-12-12T03:00:00Z"));
        assertThat(fine.getStatus()).isEqualTo(FineStatus.PAID);
        verify(fines).save(fine);
    }

    @Test
    void payAlreadyPaidIsConflict() {
        Fine fine = FineReceiptRendererTest.paidFine(12, 30000);
        when(fines.findByIdForUpdate(12L)).thenReturn(Optional.of(fine));

        assertThatThrownBy(() -> service.pay(12L, "thuthu")).isInstanceOf(ConflictException.class);
        assertThat(fine.getCollectedBy()).isEqualTo("thuthu");
    }

    @Test
    void payUnknownFineIsNotFound() {
        when(fines.findByIdForUpdate(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.pay(99L, "thuthu")).isInstanceOf(NotFoundException.class);
    }

    @Test
    void receiptOfPaidFineIsPdf() {
        when(fines.findByIdWithDetails(12L)).thenReturn(Optional.of(FineReceiptRendererTest.paidFine(12, 30000)));

        FineService.Receipt receipt = service.receipt(12L);

        assertThat(receipt.filename()).isEqualTo("bien-nhan-BN000012.pdf");
        assertThat(new String(receipt.content(), 0, 4, StandardCharsets.ISO_8859_1)).isEqualTo("%PDF");
        assertThat(receipt.content().length).isGreaterThan(1000);
    }

    @Test
    void receiptOfUnpaidFineIsRejected() {
        when(fines.findByIdWithDetails(12L)).thenReturn(Optional.of(unpaid()));
        assertThatThrownBy(() -> service.receipt(12L)).isInstanceOf(BusinessException.class);
    }

    @Test
    void receiptOfUnknownFineIsNotFound() {
        when(fines.findByIdWithDetails(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.receipt(99L)).isInstanceOf(NotFoundException.class);
    }
}
