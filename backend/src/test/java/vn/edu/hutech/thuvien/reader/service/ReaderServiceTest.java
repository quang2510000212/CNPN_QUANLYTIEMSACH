package vn.edu.hutech.thuvien.reader.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import vn.edu.hutech.thuvien.common.exception.ConflictException;
import vn.edu.hutech.thuvien.loan.entity.FineStatus;
import vn.edu.hutech.thuvien.loan.repository.FineRepository;
import vn.edu.hutech.thuvien.loan.repository.LoanItemRepository;
import vn.edu.hutech.thuvien.reader.entity.Reader;
import vn.edu.hutech.thuvien.reader.entity.ReaderStatus;
import vn.edu.hutech.thuvien.reader.entity.ReaderType;
import vn.edu.hutech.thuvien.reader.repository.ReaderRepository;
import vn.edu.hutech.thuvien.reader.web.ReaderResponse;

@ExtendWith(MockitoExtension.class)
class ReaderServiceTest {

    @Mock
    ReaderRepository readers;

    @Mock
    LoanItemRepository loanItems;

    @Mock
    FineRepository fines;

    private ReaderService service() {
        return new ReaderService(readers, loanItems, fines);
    }

    private static Reader reader(Long id, String email, String keycloakUserId) {
        Reader r = new Reader();
        r.setId(id);
        r.setCardNumber("DG000001");
        r.setFullName("Độc Giả Một");
        r.setEmail(email);
        r.setType(ReaderType.STUDENT);
        r.setStatus(ReaderStatus.ACTIVE);
        r.setCardExpiry(LocalDate.now().plusYears(1));
        r.setKeycloakUserId(keycloakUserId);
        return r;
    }

    @Test
    void findsReaderByKeycloakUserId() {
        Reader existing = reader(1L, "docgia1@thuvien.local", "kc-1");
        when(readers.findByKeycloakUserId("kc-1")).thenReturn(Optional.of(existing));

        Reader result = service().syncReader("kc-1", "docgia1@thuvien.local", "Độc Giả", "docgia1");

        assertThat(result).isSameAs(existing);
        verify(readers, never()).findByEmailIgnoreCase(any());
        verify(readers, never()).save(any(Reader.class));
    }

    @Test
    void linksExistingReaderByEmailOnFirstLogin() {
        Reader existing = reader(1L, "docgia1@thuvien.local", null);
        when(readers.findByKeycloakUserId("kc-1")).thenReturn(Optional.empty());
        when(readers.findByEmailIgnoreCase("docgia1@thuvien.local")).thenReturn(Optional.of(existing));
        when(readers.save(any(Reader.class))).thenAnswer(inv -> inv.getArgument(0));

        Reader result = service().syncReader("kc-1", "docgia1@thuvien.local", "Độc Giả", "docgia1");

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getKeycloakUserId()).isEqualTo("kc-1");
        verify(readers, never()).nextCardSequence();
    }

    @Test
    void rejectsEmailAlreadyLinkedToAnotherAccount() {
        Reader existing = reader(1L, "docgia1@thuvien.local", "kc-other");
        when(readers.findByKeycloakUserId("kc-1")).thenReturn(Optional.empty());
        when(readers.findByEmailIgnoreCase("docgia1@thuvien.local")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service().syncReader("kc-1", "docgia1@thuvien.local", "Độc Giả", "docgia1"))
                .isInstanceOf(ConflictException.class);
        verify(readers, never()).save(any(Reader.class));
    }

    @Test
    void createsNewReaderWhenNotFound() {
        when(readers.findByKeycloakUserId("kc-9")).thenReturn(Optional.empty());
        when(readers.findByEmailIgnoreCase("moi@example.com")).thenReturn(Optional.empty());
        when(readers.nextCardSequence()).thenReturn(6L);
        when(readers.save(any(Reader.class))).thenAnswer(inv -> inv.getArgument(0));

        service().syncReader("kc-9", "moi@example.com", "Người Mới", "nguoimoi");

        ArgumentCaptor<Reader> captor = ArgumentCaptor.forClass(Reader.class);
        verify(readers).save(captor.capture());
        Reader saved = captor.getValue();
        assertThat(saved.getCardNumber()).isEqualTo("DG000006");
        assertThat(saved.getFullName()).isEqualTo("Người Mới");
        assertThat(saved.getEmail()).isEqualTo("moi@example.com");
        assertThat(saved.getType()).isEqualTo(ReaderType.STUDENT);
        assertThat(saved.getStatus()).isEqualTo(ReaderStatus.ACTIVE);
        assertThat(saved.getKeycloakUserId()).isEqualTo("kc-9");
        assertThat(saved.getCardExpiry()).isEqualTo(LocalDate.now().plusYears(1));
    }

    @Test
    void createsReaderWithUsernameWhenTokenHasNoNameOrEmail() {
        when(readers.findByKeycloakUserId("kc-9")).thenReturn(Optional.empty());
        when(readers.findByEmailIgnoreCase("nguoimoi@thuvien.local")).thenReturn(Optional.empty());
        when(readers.nextCardSequence()).thenReturn(7L);
        when(readers.save(any(Reader.class))).thenAnswer(inv -> inv.getArgument(0));

        Reader saved = service().syncReader("kc-9", null, null, "nguoimoi");

        assertThat(saved.getFullName()).isEqualTo("nguoimoi");
        assertThat(saved.getEmail()).isEqualTo("nguoimoi@thuvien.local");
        assertThat(saved.getCardNumber()).isEqualTo("DG000007");
    }

    @Test
    void toResponseCountsActiveLoansAndUnpaidFines() {
        Reader r = reader(1L, "docgia1@thuvien.local", "kc-1");
        when(loanItems.countActiveByReaderId(1L)).thenReturn(2L);
        when(fines.countByReaderIdAndStatus(1L, FineStatus.UNPAID)).thenReturn(1L);

        ReaderResponse response = service().toResponse(r);

        assertThat(response.activeLoans()).isEqualTo(2L);
        assertThat(response.unpaidFines()).isEqualTo(1L);
        assertThat(response.cardNumber()).isEqualTo("DG000001");
    }

    @Test
    void updateProfileTrimsAndClearsBlankPhone() {
        Reader r = reader(1L, "docgia1@thuvien.local", "kc-1");
        r.setPhone("0900000000");
        when(readers.findById(1L)).thenReturn(Optional.of(r));
        when(readers.save(any(Reader.class))).thenAnswer(inv -> inv.getArgument(0));
        when(loanItems.countActiveByReaderId(1L)).thenReturn(0L);
        when(fines.countByReaderIdAndStatus(1L, FineStatus.UNPAID)).thenReturn(0L);

        ReaderResponse response = service().updateProfile(1L, "  Nguyễn Văn A ", " ");

        assertThat(response.fullName()).isEqualTo("Nguyễn Văn A");
        assertThat(response.phone()).isNull();
    }
}
