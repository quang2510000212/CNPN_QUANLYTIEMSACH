package vn.edu.hutech.thuvien.notification.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import vn.edu.hutech.thuvien.config.ClockConfig;
import vn.edu.hutech.thuvien.loan.entity.LoanItem;
import vn.edu.hutech.thuvien.loan.repository.LoanItemRepository;
import vn.edu.hutech.thuvien.notification.entity.NotificationType;
import vn.edu.hutech.thuvien.notification.repository.NotificationRepository;
import vn.edu.hutech.thuvien.reader.entity.Reader;

/**
 * Job 07:00 hằng ngày (giờ Việt Nam) nhắc trả sách: lượt mượn chưa trả có hạn trả sau 2 ngày thì gửi DUE_SOON, có hạn
 * trả là hôm qua (ngày đầu quá hạn) thì gửi OVERDUE. Mỗi lượt tạo thông báo trong ứng dụng và gửi email. Lỗi gửi
 * email chỉ ghi log, không làm hỏng job. Không gửi lại nếu hôm nay đã có thông báo cùng loại cho lượt mượn đó.
 */
@Component
public class DueReminderJob {

    /** Số thông báo đã tạo cho từng loại trong một lần chạy. */
    public record Result(int dueSoon, int overdue) {
    }

    static final int DUE_SOON_DAYS = 2;

    private static final Logger log = LoggerFactory.getLogger(DueReminderJob.class);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final LoanItemRepository loanItems;
    private final NotificationRepository notificationRepository;
    private final NotificationService notificationService;
    private final JavaMailSender mailSender;
    private final Clock clock;
    private final String mailFrom;

    public DueReminderJob(LoanItemRepository loanItems, NotificationRepository notificationRepository,
                          NotificationService notificationService, JavaMailSender mailSender, Clock clock,
                          @Value("${app.mail.from:noreply@thuvien.local}") String mailFrom) {
        this.loanItems = loanItems;
        this.notificationRepository = notificationRepository;
        this.notificationService = notificationService;
        this.mailSender = mailSender;
        this.clock = clock;
        this.mailFrom = mailFrom;
    }

    @Scheduled(cron = "0 0 7 * * *", zone = "Asia/Ho_Chi_Minh")
    public Result runDailyReminders() {
        LocalDate today = LocalDate.now(clock);
        Instant startOfDay = today.atStartOfDay(ClockConfig.ZONE).toInstant();
        int dueSoon = remind(loanItems.findOpenByDueDate(today.plusDays(DUE_SOON_DAYS)),
                NotificationType.DUE_SOON, startOfDay);
        int overdue = remind(loanItems.findOpenByDueDate(today.minusDays(1)), NotificationType.OVERDUE, startOfDay);
        log.info("Job nhắc hạn trả sách: {} nhắc sắp đến hạn, {} nhắc quá hạn", dueSoon, overdue);
        return new Result(dueSoon, overdue);
    }

    private int remind(List<LoanItem> items, NotificationType type, Instant startOfDay) {
        int sent = 0;
        for (LoanItem item : items) {
            try {
                if (notificationRepository.existsByTypeAndRefIdAndCreatedAtGreaterThanEqual(type, item.getId(),
                        startOfDay)) {
                    continue;
                }
                Reader reader = item.getLoan().getReader();
                String title = type == NotificationType.DUE_SOON ? "Sách sắp đến hạn trả" : "Sách đã quá hạn trả";
                String message = message(item, type);
                notificationService.notify(reader, type, title, message, item.getId());
                sendMail(reader, title, message);
                sent++;
            } catch (RuntimeException e) {
                log.warn("Không xử lý được nhắc hạn cho lượt mượn {}: {}", item.getId(), e.getMessage());
            }
        }
        return sent;
    }

    private static String message(LoanItem item, NotificationType type) {
        String book = "\"" + item.getCopy().getBook().getTitle() + "\" (mã vạch " + item.getCopy().getBarcode() + ")";
        String due = DATE.format(item.getDueDate());
        if (type == NotificationType.DUE_SOON) {
            return "Sách " + book + " bạn đang mượn sẽ đến hạn trả vào ngày " + due + " (còn " + DUE_SOON_DAYS
                    + " ngày). Vui lòng trả sách đúng hạn để tránh bị phạt.";
        }
        return "Sách " + book + " bạn đang mượn đã quá hạn trả từ ngày " + due
                + ". Vui lòng trả sách sớm nhất có thể; tiền phạt được tính theo số ngày trễ.";
    }

    /** Lỗi gửi email (máy chủ mail tắt, địa chỉ sai...) chỉ ghi log mức cảnh báo. */
    private void sendMail(Reader reader, String subject, String message) {
        if (reader.getEmail() == null || reader.getEmail().isBlank()) {
            return;
        }
        try {
            SimpleMailMessage mail = new SimpleMailMessage();
            mail.setFrom(mailFrom);
            mail.setTo(reader.getEmail());
            mail.setSubject(subject);
            mail.setText("Chào " + reader.getFullName() + ",\n\n" + message + "\n\nTrân trọng,\nThư viện");
            mailSender.send(mail);
        } catch (RuntimeException e) {
            log.warn("Không gửi được email nhắc hạn tới {}: {}", reader.getEmail(), e.getMessage());
        }
    }
}
