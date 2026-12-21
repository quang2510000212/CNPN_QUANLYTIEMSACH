package vn.edu.hutech.thuvien.loan.web;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import vn.edu.hutech.thuvien.loan.service.LoanRulesResponse;
import vn.edu.hutech.thuvien.loan.service.LoanRulesService;

/** Quy định mượn (docs/api-contract.md mục 7): xem chỉ cần đăng nhập, sửa cần ROLE_MANAGE. */
@RestController
@RequestMapping("/api/loan-rules")
public class LoanRulesController {

    private final LoanRulesService service;

    public LoanRulesController(LoanRulesService service) {
        this.service = service;
    }

    @GetMapping
    public LoanRulesResponse get() {
        return service.get();
    }

    @PutMapping
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public LoanRulesResponse update(@Valid @RequestBody LoanRulesRequest request) {
        return service.update(request);
    }
}
