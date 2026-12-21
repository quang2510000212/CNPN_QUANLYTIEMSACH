package vn.edu.hutech.thuvien.loan.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.hutech.thuvien.audit.Audited;
import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.loan.entity.LoanRules;
import vn.edu.hutech.thuvien.loan.repository.LoanRulesRepository;
import vn.edu.hutech.thuvien.loan.web.LoanRulesRequest;

/** Quy định mượn (một dòng id = 1), dùng chung cho các nghiệp vụ mượn/trả/đặt trước/gia hạn. */
@Service
public class LoanRulesService {

    static final int LOAN_RULES_ID = 1;

    private final LoanRulesRepository repository;

    public LoanRulesService(LoanRulesRepository repository) {
        this.repository = repository;
    }

    /** Quy định hiện hành. */
    @Transactional(readOnly = true)
    public LoanRules current() {
        return repository.findById(LOAN_RULES_ID)
                .orElseThrow(() -> new NotFoundException("Chưa cấu hình quy định mượn sách"));
    }

    @Transactional(readOnly = true)
    public LoanRulesResponse get() {
        return LoanRulesResponse.from(current());
    }

    @Audited(action = "UPDATE", entityType = "LOAN_RULES")
    @Transactional
    public LoanRulesResponse update(LoanRulesRequest request) {
        LoanRules rules = repository.findById(LOAN_RULES_ID).orElseGet(() -> {
            LoanRules created = new LoanRules();
            created.setId(LOAN_RULES_ID);
            return created;
        });
        rules.setLoanDays(request.loanDays());
        rules.setMaxBooksStudent(request.maxBooksStudent());
        rules.setMaxBooksLecturer(request.maxBooksLecturer());
        rules.setFinePerDay(request.finePerDay());
        rules.setDamageFineRate(scale(request.damageFineRate()));
        rules.setLostFineRate(scale(request.lostFineRate()));
        rules.setHoldDays(request.holdDays());
        rules.setMaxRenewals(request.maxRenewals());
        return LoanRulesResponse.from(repository.save(rules));
    }

    private static BigDecimal scale(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
