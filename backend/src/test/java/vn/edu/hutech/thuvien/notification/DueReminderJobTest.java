package vn.edu.hutech.thuvien.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import vn.edu.hutech.thuvien.catalog.entity.Book;
import vn.edu.hutech.thuvien.catalog.entity.BookCopy;
import vn.edu.hutech.thuvien.loan.entity.Loan;
import vn.edu.hutech.thuvien.loan.entity.LoanItem;
import vn.edu.hutech.thuvien.loan.repository.LoanItemRepository;
import vn.edu.hutech.thuvien.notification.entity.NotificationType;
import vn.edu.hutech.thuvien.notification.repository.NotificationRepository;
import vn.edu.hutech.thuvien.notification.service.DueReminderJob;
import vn.edu.hutech.thuvien.notification.service.NotificationService;
import vn.edu.hutech.thuvien.reader.entity.Reader;

@ExtendWith(MockitoExtension.class)
class DueReminderJobTest {

    /** 07:00 ngày 12/12/2026 giờ Việt Nam. */
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-12T00:00:00Z"),
            ZoneId.of("Asia/Ho_Chi_Minh"));
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 12);
    private static final Instant START_OF_DAY = Instant.parse("2026-12-11T17:00:00Z");

    @Mock
    LoanItemRepository loanItems;
    @Mock
    NotificationRepository notificationRepository;
    @Mock
    NotificationService notificationService;
    @Mock
    JavaMailSender mailSender;

    DueReminderJob job;

    @BeforeEach
    void setUp() {
        job = new DueReminderJob(loanItems, notificationRepository, notificationService, mailSender, CLOCK,
                "noreply@thuvien.local");
    }

    private static LoanItem item(long id, LocalDate due) {
        Reader reader = new Reader();
        ReflectionTestUtils.setField(reader, "id", 3L);
        reader.setFullName("Nguyễn An");
        reader.setEmail("an@example.com");
        reader.setKeycloakUserId("kc-3");
        Loan loan = new Loan();
        loan.setReader(reader);
        Book book = new Book();
        book.setTitle("Clean Code");
        BookCopy copy = new BookCopy();
        copy.setBook(book);
        copy.setBarcode("BC000007");
        LoanItem item = new LoanItem();
        item.setId(id);
        item.setLoan(loan);
        item.setCopy(copy);
        item.setDueDate(due);
        return item;
    }

    @Test
    void remindsDueInTwoDaysAndFirstOverdueDay() {
        LoanItem soon = item(11, TODAY.plusDays(2));
        LoanItem late = item(12, TODAY.minusDays(1));
        when(loanItems.findOpenByDueDate(TODAY.plusDays(2))).thenReturn(List.of(soon));
        when(loanItems.findOpenByDueDate(TODAY.minusDays(1))).thenReturn(List.of(late));
        when(notificationRepository.existsByTypeAndRefIdAndCreatedAtGreaterThanEqual(any(), any(), eq(START_OF_DAY)))
                .thenReturn(false);

        DueReminderJob.Result result = job.runDailyReminders();

        assertThat(result).isEqualTo(new DueReminderJob.Result(1, 1));
        verify(notificationService).notify(eq(soon.getLoan().getReader()), eq(NotificationType.DUE_SOON),
                eq("Sách sắp đến hạn trả"), any(), eq(11L));
        verify(notificationService).notify(eq(late.getLoan().getReader()), eq(NotificationType.OVERDUE),
                eq("Sách đã quá hạn trả"), any(), eq(12L));
        ArgumentCaptor<SimpleMailMessage> mail = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, org.mockito.Mockito.times(2)).send(mail.capture());
        SimpleMailMessage first = mail.getAllValues().get(0);
        assertThat(first.getTo()).containsExactly("an@example.com");
        assertThat(first.getFrom()).isEqualTo("noreply@thuvien.local");
        assertThat(first.getText()).contains("Clean Code").contains("14/12/2026");
    }

    @Test
    void mailFailureDoesNotBreakJob() {
        when(loanItems.findOpenByDueDate(TODAY.plusDays(2))).thenReturn(List.of(item(11, TODAY.plusDays(2))));
        when(loanItems.findOpenByDueDate(TODAY.minusDays(1))).thenReturn(List.of());
        when(notificationRepository.existsByTypeAndRefIdAndCreatedAtGreaterThanEqual(any(), any(), any()))
                .thenReturn(false);
        doThrow(new MailSendException("SMTP down")).when(mailSender).send(any(SimpleMailMessage.class));

        DueReminderJob.Result result = job.runDailyReminders();

        assertThat(result.dueSoon()).isEqualTo(1);
        verify(notificationService).notify(any(), eq(NotificationType.DUE_SOON), any(), any(), eq(11L));
    }

    @Test
    void skipsItemsAlreadyRemindedToday() {
        when(loanItems.findOpenByDueDate(TODAY.plusDays(2))).thenReturn(List.of(item(11, TODAY.plusDays(2))));
        when(loanItems.findOpenByDueDate(TODAY.minusDays(1))).thenReturn(List.of());
        when(notificationRepository.existsByTypeAndRefIdAndCreatedAtGreaterThanEqual(NotificationType.DUE_SOON, 11L,
                START_OF_DAY)).thenReturn(true);

        DueReminderJob.Result result = job.runDailyReminders();

        assertThat(result).isEqualTo(new DueReminderJob.Result(0, 0));
        verify(notificationService, never()).notify(any(), any(), any(), any(), any());
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }
}
