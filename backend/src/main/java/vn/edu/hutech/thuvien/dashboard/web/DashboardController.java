package vn.edu.hutech.thuvien.dashboard.web;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import vn.edu.hutech.thuvien.dashboard.service.DashboardService;
import vn.edu.hutech.thuvien.dashboard.service.DashboardService.MonthCount;
import vn.edu.hutech.thuvien.dashboard.service.DashboardSummary;
import vn.edu.hutech.thuvien.loan.repository.BookLoanCount;
import vn.edu.hutech.thuvien.loan.repository.CategoryLoanCount;

/** Dashboard thống kê (docs/api-contract.md mục 9); cần REPORT_VIEW. */
@RestController
@RequestMapping("/api/dashboard")
@PreAuthorize("hasAuthority('REPORT_VIEW')")
public class DashboardController {

    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping("/summary")
    public DashboardSummary summary() {
        return service.summary();
    }

    @GetMapping("/loans-by-month")
    public List<MonthCount> loansByMonth(@RequestParam(defaultValue = "12") int months) {
        return service.loansByMonth(months);
    }

    @GetMapping("/top-books")
    public List<BookLoanCount> topBooks(@RequestParam(defaultValue = "10") int limit) {
        return service.topBooks(limit);
    }

    @GetMapping("/category-share")
    public List<CategoryLoanCount> categoryShare() {
        return service.categoryShare();
    }
}
