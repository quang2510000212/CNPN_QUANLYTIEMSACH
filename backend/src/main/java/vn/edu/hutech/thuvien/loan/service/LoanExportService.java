package vn.edu.hutech.thuvien.loan.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.hutech.thuvien.common.excel.ExcelFile;
import vn.edu.hutech.thuvien.common.excel.ExcelWriter;
import vn.edu.hutech.thuvien.loan.entity.Loan;
import vn.edu.hutech.thuvien.loan.entity.LoanItem;
import vn.edu.hutech.thuvien.loan.repository.LoanItemRepository;
import vn.edu.hutech.thuvien.loan.repository.LoanRepository;

/** Xuất phiếu mượn ra Excel (mỗi dòng một cuốn sách) theo cùng bộ lọc với GET /api/loans, tối đa 5000 phiếu. */
@Service
public class LoanExportService {

    public static final int MAX_LOANS = 5000;
    private static final List<String> HEADERS = List.of("Mã phiếu", "Mã thẻ", "Độc giả", "Tên sách", "Mã vạch",
            "Ngày mượn", "Hạn trả", "Ngày trả", "Tình trạng");

    private final LoanRepository loans;
    private final LoanItemRepository loanItems;
    private final Clock clock;

    public LoanExportService(LoanRepository loans, LoanItemRepository loanItems, Clock clock) {
        this.loans = loans;
        this.loanItems = loanItems;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public ExcelFile export(Long readerId, MyLoanStatus status, boolean overdue) {
        LocalDate today = LocalDate.now(clock);
        List<Loan> found = loans.findAll(LoanSpecifications.search(readerId, status, overdue, today),
                PageRequest.of(0, MAX_LOANS, Sort.by(Sort.Direction.DESC, "createdAt")
                        .and(Sort.by(Sort.Direction.DESC, "id")))).getContent();
        Map<Long, List<LoanItem>> itemsByLoan = found.isEmpty() ? Map.of()
                : loanItems.findByLoanIds(found.stream().map(Loan::getId).toList()).stream()
                        .collect(Collectors.groupingBy(i -> i.getLoan().getId(), LinkedHashMap::new,
                                Collectors.toList()));

        List<List<Object>> rows = new ArrayList<>();
        for (Loan loan : found) {
            for (LoanItem item : itemsByLoan.getOrDefault(loan.getId(), List.of())) {
                List<Object> row = new ArrayList<>();
                row.add(loan.getId());
                row.add(loan.getReader().getCardNumber());
                row.add(loan.getReader().getFullName());
                row.add(item.getCopy().getBook().getTitle());
                row.add(item.getCopy().getBarcode());
                row.add(loan.getCreatedAt());
                row.add(item.getDueDate());
                row.add(item.getReturnedAt());
                row.add(statusText(item, today));
                rows.add(row);
            }
        }
        String filename = "phieu-muon-" + DateTimeFormatter.BASIC_ISO_DATE.format(today) + ".xlsx";
        return new ExcelFile(filename, ExcelWriter.write("Phiếu mượn", HEADERS, rows));
    }

    private static String statusText(LoanItem item, LocalDate today) {
        if (item.getReturnedAt() != null) {
            return "Đã trả";
        }
        return item.getDueDate().isBefore(today) ? "Quá hạn" : "Đang mượn";
    }
}
