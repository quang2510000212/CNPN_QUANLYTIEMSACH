package vn.edu.hutech.thuvien.loan.web;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import vn.edu.hutech.thuvien.common.web.PageResponse;
import vn.edu.hutech.thuvien.loan.service.LoanCheckResponse;
import vn.edu.hutech.thuvien.loan.service.LoanResponse;
import vn.edu.hutech.thuvien.loan.service.LoanService;
import vn.edu.hutech.thuvien.loan.service.MyLoanStatus;

/** Phiếu mượn (docs/api-contract.md mục 7): lập và tra cứu cần LOAN_CREATE. */
@RestController
@RequestMapping("/api/loans")
public class LoanController {

    private final LoanService service;

    public LoanController(LoanService service) {
        this.service = service;
    }

    @GetMapping("/check")
    @PreAuthorize("hasAuthority('LOAN_CREATE')")
    public LoanCheckResponse check(@RequestParam String cardNumber) {
        return service.check(cardNumber);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('LOAN_CREATE')")
    @ResponseStatus(HttpStatus.CREATED)
    public LoanResponse create(Authentication auth, @Valid @RequestBody CreateLoanRequest request) {
        return service.create(auth.getName(), request.readerId(), request.barcodes());
    }

    @GetMapping
    @PreAuthorize("hasAuthority('LOAN_CREATE')")
    public PageResponse<LoanResponse> list(
            @RequestParam(required = false) Long readerId,
            @RequestParam(required = false) MyLoanStatus status,
            @RequestParam(defaultValue = "false") boolean overdue,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.search(readerId, status, overdue, page, size);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('LOAN_CREATE')")
    public LoanResponse get(@PathVariable Long id) {
        return service.get(id);
    }
}
