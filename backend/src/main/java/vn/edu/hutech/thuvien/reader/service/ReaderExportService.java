package vn.edu.hutech.thuvien.reader.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.hutech.thuvien.common.excel.ExcelFile;
import vn.edu.hutech.thuvien.common.excel.ExcelWriter;
import vn.edu.hutech.thuvien.loan.entity.FineStatus;
import vn.edu.hutech.thuvien.loan.repository.FineRepository;
import vn.edu.hutech.thuvien.loan.repository.LoanItemRepository;
import vn.edu.hutech.thuvien.loan.repository.ReaderCount;
import vn.edu.hutech.thuvien.reader.entity.Reader;
import vn.edu.hutech.thuvien.reader.entity.ReaderStatus;
import vn.edu.hutech.thuvien.reader.entity.ReaderType;
import vn.edu.hutech.thuvien.reader.repository.ReaderRepository;

/** Xuất danh sách độc giả ra Excel theo cùng bộ lọc với tra cứu, tối đa {@value #MAX_ROWS} dòng. */
@Service
public class ReaderExportService {

    public static final int MAX_ROWS = 5000;
    private static final List<String> HEADERS = List.of("Mã thẻ", "Họ tên", "Email", "Điện thoại", "Loại",
            "Hạn thẻ", "Trạng thái", "Đang mượn", "Khoản phạt chưa đóng", "Ngày tạo");

    private final ReaderRepository readers;
    private final LoanItemRepository loanItems;
    private final FineRepository fines;
    private final Clock clock;

    public ReaderExportService(ReaderRepository readers, LoanItemRepository loanItems, FineRepository fines,
                               Clock clock) {
        this.readers = readers;
        this.loanItems = loanItems;
        this.fines = fines;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public ExcelFile export(String keyword, ReaderType type, ReaderStatus status) {
        List<Reader> found = readers.findAll(ReaderSpecifications.search(keyword, type, status),
                PageRequest.of(0, MAX_ROWS, Sort.by("cardNumber").and(Sort.by("id")))).getContent();
        List<Long> ids = found.stream().map(Reader::getId).toList();
        Map<Long, Long> active = ids.isEmpty() ? Map.of() : toMap(loanItems.countActiveByReaderIds(ids));
        Map<Long, Long> unpaid = ids.isEmpty() ? Map.of()
                : toMap(fines.countByReaderIdsAndStatus(ids, FineStatus.UNPAID));

        List<List<Object>> rows = new ArrayList<>();
        for (Reader r : found) {
            List<Object> row = new ArrayList<>();
            row.add(r.getCardNumber());
            row.add(r.getFullName());
            row.add(r.getEmail());
            row.add(r.getPhone());
            row.add(r.getType() == ReaderType.LECTURER ? "Giảng viên" : "Sinh viên");
            row.add(r.getCardExpiry());
            row.add(r.getStatus() == ReaderStatus.LOCKED ? "Đã khóa" : "Hoạt động");
            row.add(active.getOrDefault(r.getId(), 0L));
            row.add(unpaid.getOrDefault(r.getId(), 0L));
            row.add(r.getCreatedAt());
            rows.add(row);
        }
        String filename = "doc-gia-" + DateTimeFormatter.BASIC_ISO_DATE.format(LocalDate.now(clock)) + ".xlsx";
        return new ExcelFile(filename, ExcelWriter.write("Độc giả", HEADERS, rows));
    }

    private static Map<Long, Long> toMap(Collection<ReaderCount> counts) {
        return counts.stream().collect(Collectors.toMap(ReaderCount::readerId, ReaderCount::count, Long::sum));
    }
}
