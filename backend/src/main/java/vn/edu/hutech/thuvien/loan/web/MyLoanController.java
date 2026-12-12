package vn.edu.hutech.thuvien.loan.web;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import vn.edu.hutech.thuvien.loan.service.FineResponse;
import vn.edu.hutech.thuvien.loan.service.MyLoanResponse;
import vn.edu.hutech.thuvien.loan.service.MyLoanService;
import vn.edu.hutech.thuvien.loan.service.MyLoanStatus;
import vn.edu.hutech.thuvien.reader.service.ReaderService;

/** Sách đang mượn, lịch sử và khoản phạt của tôi (docs/api-contract.md mục 1); cần LOAN_VIEW_OWN. */
@RestController
@RequestMapping("/api/me")
public class MyLoanController {

    private final ReaderService readerService;
    private final MyLoanService service;

    public MyLoanController(ReaderService readerService, MyLoanService service) {
        this.readerService = readerService;
        this.service = service;
    }

    @GetMapping("/loans")
    @PreAuthorize("hasAuthority('LOAN_VIEW_OWN')")
    public List<MyLoanResponse> loans(JwtAuthenticationToken auth,
                                      @RequestParam(required = false) MyLoanStatus status) {
        return service.loans(readerId(auth), status);
    }

    @GetMapping("/fines")
    @PreAuthorize("hasAuthority('LOAN_VIEW_OWN')")
    public List<FineResponse> fines(JwtAuthenticationToken auth) {
        return service.fines(readerId(auth));
    }

    @PostMapping("/loans/{loanItemId}/renew")
    @PreAuthorize("hasAuthority('LOAN_RENEW_OWN')")
    public MyLoanResponse renew(JwtAuthenticationToken auth, @PathVariable Long loanItemId) {
        return service.renew(loanItemId, readerId(auth));
    }

    /** Hồ sơ độc giả theo sub của token; không có hồ sơ thì 404. */
    private Long readerId(JwtAuthenticationToken auth) {
        return readerService.requireByKeycloakId(auth.getToken().getSubject()).getId();
    }
}
