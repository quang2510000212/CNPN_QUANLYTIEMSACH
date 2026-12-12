package vn.edu.hutech.thuvien.reader.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.common.exception.ConflictException;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.common.web.PageResponse;
import vn.edu.hutech.thuvien.loan.entity.FineStatus;
import vn.edu.hutech.thuvien.loan.repository.FineRepository;
import vn.edu.hutech.thuvien.loan.repository.LoanItemRepository;
import vn.edu.hutech.thuvien.loan.repository.ReaderCount;
import vn.edu.hutech.thuvien.reader.entity.Reader;
import vn.edu.hutech.thuvien.reader.entity.ReaderStatus;
import vn.edu.hutech.thuvien.reader.entity.ReaderType;
import vn.edu.hutech.thuvien.reader.repository.ReaderRepository;
import vn.edu.hutech.thuvien.reader.web.ReaderRequest;
import vn.edu.hutech.thuvien.reader.web.ReaderResponse;

@ExtendWith(MockitoExtension.class)
class ReaderManagementServiceTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Mock
    ReaderRepository readers;
    @Mock
    LoanItemRepository loanItems;
    @Mock
    FineRepository fines;

    ReaderManagementService service;

    @BeforeEach
    void setUp() {
        service = new ReaderManagementService(readers, loanItems, fines);
    }

    private static Reader reader(long id, LocalDate expiry) {
        Reader r = new Reader();
        r.setId(id);
        r.setCardNumber("DG00000" + id);
        r.setFullName("Độc Giả " + id);
        r.setEmail("dg" + id + "@example.com");
        r.setType(ReaderType.STUDENT);
        r.setStatus(ReaderStatus.ACTIVE);
        r.setCardExpiry(expiry);
        return r;
    }

    private static ReaderRequest request(String email, LocalDate expiry) {
        return new ReaderRequest("  Nguyễn Văn A ", email, " 0901234567 ", ReaderType.LECTURER, expiry);
    }

    @Test
    @SuppressWarnings("unchecked")
    void searchCountsLoansAndFinesWithGroupedQueries() {
        List<Reader> content = List.of(reader(1, LocalDate.now().plusYears(1)), reader(2, LocalDate.now().plusYears(1)));
        when(readers.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(content, PageRequest.of(0, 20), 2));
        when(loanItems.countActiveByReaderIds(List.of(1L, 2L))).thenReturn(List.of(new ReaderCount(2L, 3L)));
        when(fines.countByReaderIdsAndStatus(List.of(1L, 2L), FineStatus.UNPAID))
                .thenReturn(List.of(new ReaderCount(1L, 1L)));

        PageResponse<ReaderResponse> result = service.search("dg", null, null, 0, 20);

        assertThat(result.totalElements()).isEqualTo(2);
        assertThat(result.content().get(0).activeLoans()).isZero();
        assertThat(result.content().get(0).unpaidFines()).isEqualTo(1);
        assertThat(result.content().get(1).activeLoans()).isEqualTo(3);
        assertThat(result.content().get(1).unpaidFines()).isZero();
    }

    @Test
    @SuppressWarnings("unchecked")
    void searchEmptyPageSkipsCountQueries() {
        when(readers.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<Reader>(List.of(), PageRequest.of(0, 20), 0));
        assertThat(service.search(null, null, null, 0, 20).content()).isEmpty();
        org.mockito.Mockito.verifyNoInteractions(loanItems, fines);
    }

    @Test
    void searchRejectsBadPaging() {
        assertThatThrownBy(() -> service.search(null, null, null, -1, 20)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.search(null, null, null, 0, 0)).isInstanceOf(BusinessException.class);
    }

    @Test
    void getUnknownThrowsNotFound() {
        when(readers.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.get(9L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void getReturnsCounts() {
        when(readers.findById(1L)).thenReturn(Optional.of(reader(1, LocalDate.now().plusDays(10))));
        when(loanItems.countActiveByReaderId(1L)).thenReturn(2L);
        when(fines.countByReaderIdAndStatus(1L, FineStatus.UNPAID)).thenReturn(1L);

        ReaderResponse response = service.get(1L);

        assertThat(response.activeLoans()).isEqualTo(2);
        assertThat(response.unpaidFines()).isEqualTo(1);
    }

    @Test
    void createGeneratesCardNumberAndDefaultsToActive() {
        when(readers.existsByEmailIgnoreCase("a@example.com")).thenReturn(false);
        when(readers.nextCardSequence()).thenReturn(42L);
        when(readers.save(any(Reader.class))).thenAnswer(inv -> {
            Reader r = inv.getArgument(0);
            r.setId(7L);
            return r;
        });
        LocalDate expiry = LocalDate.now(ZONE).plusYears(1);

        ReaderResponse response = service.create(request(" a@example.com ", expiry));

        assertThat(response.id()).isEqualTo(7L);
        assertThat(response.cardNumber()).isEqualTo("DG000042");
        assertThat(response.status()).isEqualTo(ReaderStatus.ACTIVE);
        assertThat(response.type()).isEqualTo(ReaderType.LECTURER);
        assertThat(response.fullName()).isEqualTo("Nguyễn Văn A");
        assertThat(response.phone()).isEqualTo("0901234567");
        assertThat(response.email()).isEqualTo("a@example.com");
        assertThat(response.cardExpiry()).isEqualTo(expiry);
    }

    @Test
    void createDuplicateEmailThrowsConflictWithoutConsumingSequence() {
        when(readers.existsByEmailIgnoreCase("a@example.com")).thenReturn(true);
        assertThatThrownBy(() -> service.create(request("a@example.com", LocalDate.now(ZONE).plusYears(1))))
                .isInstanceOf(ConflictException.class);
        verify(readers, never()).nextCardSequence();
        verify(readers, never()).save(any());
    }

    @Test
    void createWithPastExpiryThrowsBusiness() {
        when(readers.existsByEmailIgnoreCase("a@example.com")).thenReturn(false);
        assertThatThrownBy(() -> service.create(request("a@example.com", LocalDate.now(ZONE).minusDays(1))))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void updateEmailOfAnotherReaderThrowsConflict() {
        when(readers.findById(1L)).thenReturn(Optional.of(reader(1, LocalDate.now().plusYears(1))));
        when(readers.findByEmailIgnoreCase("dg2@example.com")).thenReturn(Optional.of(reader(2, LocalDate.now())));
        assertThatThrownBy(() -> service.update(1L, request("dg2@example.com", LocalDate.now().plusYears(1))))
                .isInstanceOf(ConflictException.class);
        verify(readers, never()).save(any());
    }

    @Test
    void updateKeepingOwnEmailSucceeds() {
        Reader existing = reader(1, LocalDate.now().plusYears(1));
        when(readers.findById(1L)).thenReturn(Optional.of(existing));
        when(readers.findByEmailIgnoreCase("dg1@example.com")).thenReturn(Optional.of(existing));
        when(readers.save(existing)).thenReturn(existing);

        ReaderResponse response = service.update(1L, request("dg1@example.com", LocalDate.now().plusYears(2)));

        assertThat(response.type()).isEqualTo(ReaderType.LECTURER);
        assertThat(response.fullName()).isEqualTo("Nguyễn Văn A");
    }

    @Test
    void extendAddsMonthsToCurrentExpiryWhenStillValid() {
        Reader r = reader(1, LocalDate.of(2099, 1, 31));
        when(readers.findById(1L)).thenReturn(Optional.of(r));
        when(readers.save(r)).thenReturn(r);

        ReaderResponse response = service.extend(1L, 1);

        assertThat(response.cardExpiry()).isEqualTo(LocalDate.of(2099, 2, 28));
    }

    @Test
    void extendExpiredCardCountsFromToday() {
        Reader r = reader(1, LocalDate.of(2000, 1, 1));
        when(readers.findById(1L)).thenReturn(Optional.of(r));
        when(readers.save(r)).thenReturn(r);

        ReaderResponse response = service.extend(1L, 6);

        assertThat(response.cardExpiry()).isEqualTo(LocalDate.now(ZONE).plusMonths(6));
    }

    @Test
    void extendRejectsMonthsOutOfRange() {
        assertThatThrownBy(() -> service.extend(1L, 0)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.extend(1L, 49)).isInstanceOf(BusinessException.class);
    }

    @Test
    void lockAndUnlockChangeStatus() {
        Reader r = reader(1, LocalDate.now().plusYears(1));
        when(readers.findById(1L)).thenReturn(Optional.of(r));
        when(readers.save(r)).thenReturn(r);

        assertThat(service.lock(1L, true).status()).isEqualTo(ReaderStatus.LOCKED);
        assertThat(service.lock(1L, false).status()).isEqualTo(ReaderStatus.ACTIVE);
    }
}
