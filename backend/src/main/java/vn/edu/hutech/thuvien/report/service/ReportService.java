package vn.edu.hutech.thuvien.report.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.hutech.thuvien.common.excel.ExcelWriter;
import vn.edu.hutech.thuvien.common.excel.ExcelWriter.Money;
import vn.edu.hutech.thuvien.common.exception.BusinessException;
import vn.edu.hutech.thuvien.config.ClockConfig;
import vn.edu.hutech.thuvien.loan.entity.Fine;
import vn.edu.hutech.thuvien.loan.entity.FineReason;
import vn.edu.hutech.thuvien.loan.entity.FineStatus;
import vn.edu.hutech.thuvien.loan.entity.LoanItem;
import vn.edu.hutech.thuvien.loan.repository.DayCount;
import vn.edu.hutech.thuvien.loan.repository.FineRepository;
import vn.edu.hutech.thuvien.loan.repository.LoanItemRepository;
import vn.edu.hutech.thuvien.loan.service.FineReceiptRenderer;
import vn.edu.hutech.thuvien.loan.service.LoanRulesService;

/**
 * Báo cáo mượn trả, quá hạn, tiền phạt xuất PDF hoặc Excel (docs/api-contract.md mục 9).
 * Thống kê theo ngày dùng múi giờ Việt Nam. Khoảng ngày [from, to] gồm cả hai đầu, tối đa 366 ngày.
 */
@Service
public class ReportService {

    static final int MAX_DAYS = 366;
    static final int MAX_ROWS = 5000;

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.BASIC_ISO_DATE;

    private final LoanItemRepository loanItems;
    private final FineRepository fines;
    private final LoanRulesService loanRules;
    private final ReportPdfRenderer pdf;
    private final Clock clock;

    public ReportService(LoanItemRepository loanItems, FineRepository fines, LoanRulesService loanRules,
                         ReportPdfRenderer pdf, Clock clock) {
        this.loanItems = loanItems;
        this.fines = fines;
        this.loanRules = loanRules;
        this.pdf = pdf;
        this.clock = clock;
    }

    /**
     * Mượn trả theo ngày: số cuốn mượn, số cuốn trả trong ngày, và số cuốn quá hạn có hạn trả đúng ngày đó
     * (chưa trả hoặc trả sau hạn).
     */
    @Transactional(readOnly = true)
    public ReportFile loans(LocalDate from, LocalDate to, ReportFormat format) {
        checkRange(from, to);
        var start = from.atStartOfDay(ClockConfig.ZONE).toInstant();
        var end = to.plusDays(1).atStartOfDay(ClockConfig.ZONE).toInstant();
        Map<LocalDate, Long> borrowed = byDay(loanItems.countBorrowedByDay(start, end));
        Map<LocalDate, Long> returned = byDay(loanItems.countReturnedByDay(start, end));
        Map<LocalDate, Long> overdue = byDay(loanItems.countOverdueByDueDate(from, to));

        List<List<Object>> rows = new ArrayList<>();
        long totalBorrowed = 0;
        long totalReturned = 0;
        long totalOverdue = 0;
        for (LocalDate day = from; !day.isAfter(to); day = day.plusDays(1)) {
            long b = borrowed.getOrDefault(day, 0L);
            long r = returned.getOrDefault(day, 0L);
            long o = overdue.getOrDefault(day, 0L);
            rows.add(row(day, b, r, o));
            totalBorrowed += b;
            totalReturned += r;
            totalOverdue += o;
        }
        ReportData data = new ReportData("BÁO CÁO MƯỢN TRẢ SÁCH", period(from, to),
                List.of("Ngày", "Lượt mượn", "Lượt trả", "Quá hạn"), new float[] {30, 25, 25, 25}, rows,
                row("Tổng cộng", totalBorrowed, totalReturned, totalOverdue));
        return build("bao-cao-muon-tra", data, format);
    }

    /** Các cuốn đang mượn đã quá hạn tính đến hôm nay, kèm số ngày trễ và tiền phạt dự kiến (ngày trễ × phạt mỗi ngày). */
    @Transactional(readOnly = true)
    public ReportFile overdue(ReportFormat format) {
        LocalDate today = LocalDate.now(clock);
        List<LoanItem> items = loanItems.findOverdueOpen(today, PageRequest.of(0, MAX_ROWS + 1));
        requireWithinLimit(items.size());
        long finePerDay = loanRules.current().getFinePerDay();

        List<List<Object>> rows = new ArrayList<>();
        long totalDays = 0;
        long totalFine = 0;
        for (LoanItem item : items) {
            long days = Math.max(0, ChronoUnit.DAYS.between(item.getDueDate(), today));
            long fine = days * finePerDay;
            totalDays += days;
            totalFine += fine;
            rows.add(row(item.getLoan().getReader().getFullName(), item.getLoan().getReader().getCardNumber(),
                    item.getCopy().getBook().getTitle(), item.getCopy().getBarcode(), item.getDueDate(), days,
                    new Money(fine)));
        }
        List<String> info = new ArrayList<>();
        info.add("Tính đến ngày: " + DATE.format(today));
        info.add("Số cuốn quá hạn: " + items.size());
        info.add(stamp());
        ReportData data = new ReportData("DANH SÁCH SÁCH QUÁ HẠN", info,
                List.of("Độc giả", "Mã thẻ", "Sách", "Mã vạch", "Hạn trả", "Số ngày trễ", "Phạt dự kiến"),
                new float[] {20, 12, 28, 12, 12, 10, 14}, rows,
                row("Tổng cộng", null, items.size() + " cuốn", null, null, totalDays, new Money(totalFine)));
        return build("bao-cao-qua-han", data, format);
    }

    /** Các khoản phạt phát sinh trong kỳ, tách đã thu / chưa thu. */
    @Transactional(readOnly = true)
    public ReportFile fines(LocalDate from, LocalDate to, ReportFormat format) {
        checkRange(from, to);
        var start = from.atStartOfDay(ClockConfig.ZONE).toInstant();
        var end = to.plusDays(1).atStartOfDay(ClockConfig.ZONE).toInstant();
        List<Fine> found = fines.findCreatedBetween(start, end, PageRequest.of(0, MAX_ROWS + 1));
        requireWithinLimit(found.size());

        List<List<Object>> rows = new ArrayList<>();
        long paid = 0;
        long unpaid = 0;
        for (Fine fine : found) {
            if (fine.getStatus() == FineStatus.PAID) {
                paid += fine.getAmount();
            } else {
                unpaid += fine.getAmount();
            }
            rows.add(row(fine.getCreatedAt(), fine.getReader().getCardNumber(), fine.getReader().getFullName(),
                    fine.getLoanItem() == null ? "—" : fine.getLoanItem().getCopy().getBook().getTitle(),
                    reasonText(fine.getReason()), new Money(fine.getAmount()),
                    fine.getStatus() == FineStatus.PAID ? "Đã thu" : "Chưa thu"));
        }
        List<String> info = new ArrayList<>(period(from, to));
        info.add("Đã thu: " + FineReceiptRenderer.formatMoney(paid) + "   Chưa thu: "
                + FineReceiptRenderer.formatMoney(unpaid) + "   Tổng: " + FineReceiptRenderer.formatMoney(paid + unpaid));
        ReportData data = new ReportData("BÁO CÁO TIỀN PHẠT", info,
                List.of("Ngày lập", "Mã thẻ", "Độc giả", "Sách", "Lý do", "Số tiền", "Trạng thái"),
                new float[] {16, 11, 18, 25, 14, 12, 10}, rows,
                row("Tổng cộng", null, null, found.size() + " khoản", null, new Money(paid + unpaid), null));
        return build("bao-cao-tien-phat", data, format);
    }

    // ---- hỗ trợ ----

    /** from <= to và không quá 366 ngày (tính cả hai đầu). */
    static void checkRange(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new BusinessException("Phải nhập từ ngày và đến ngày");
        }
        if (from.isAfter(to)) {
            throw new BusinessException("Từ ngày không được sau đến ngày");
        }
        if (ChronoUnit.DAYS.between(from, to) + 1 > MAX_DAYS) {
            throw new BusinessException("Khoảng thời gian báo cáo tối đa " + MAX_DAYS + " ngày");
        }
    }

    private static void requireWithinLimit(int size) {
        if (size > MAX_ROWS) {
            throw new BusinessException("Báo cáo quá " + MAX_ROWS + " dòng, hãy thu hẹp khoảng thời gian");
        }
    }

    private List<String> period(LocalDate from, LocalDate to) {
        return List.of("Kỳ báo cáo: " + DATE.format(from) + " - " + DATE.format(to), stamp());
    }

    private String stamp() {
        return "Ngày lập: " + DATE_TIME.format(LocalDateTime.now(clock));
    }

    private ReportFile build(String baseName, ReportData data, ReportFormat format) {
        byte[] content = format == ReportFormat.PDF
                ? pdf.render(data)
                : ExcelWriter.write("Báo cáo", titleLines(data), data.headers(), data.rows(), data.totalRow());
        String filename = baseName + "-" + STAMP.format(LocalDate.now(clock)) + "." + format.extension();
        return new ReportFile(filename, format.contentType(), content);
    }

    private static List<String> titleLines(ReportData data) {
        List<String> lines = new ArrayList<>();
        lines.add(data.title());
        lines.addAll(data.infoLines());
        return lines;
    }

    private static Map<LocalDate, Long> byDay(List<DayCount> counts) {
        Map<LocalDate, Long> result = new HashMap<>();
        for (DayCount c : counts) {
            result.put(LocalDate.parse(c.getDay()), c.getCnt() == null ? 0L : c.getCnt());
        }
        return result;
    }

    private static List<Object> row(Object... values) {
        List<Object> row = new ArrayList<>(values.length);
        for (Object v : values) {
            row.add(v);
        }
        return row;
    }

    private static String reasonText(FineReason reason) {
        if (reason == null) {
            return "";
        }
        return switch (reason) {
            case OVERDUE -> "Trả trễ hạn";
            case DAMAGED -> "Hư hỏng";
            case LOST -> "Mất sách";
        };
    }
}
