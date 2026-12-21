package vn.edu.hutech.thuvien.loan.service;

import java.math.BigDecimal;

import vn.edu.hutech.thuvien.loan.entity.LoanRules;

/** LoanRules theo docs/api-contract.md mục 7. */
public record LoanRulesResponse(
        int loanDays,
        int maxBooksStudent,
        int maxBooksLecturer,
        long finePerDay,
        BigDecimal damageFineRate,
        BigDecimal lostFineRate,
        int holdDays,
        int maxRenewals) {

    public static LoanRulesResponse from(LoanRules r) {
        return new LoanRulesResponse(r.getLoanDays(), r.getMaxBooksStudent(), r.getMaxBooksLecturer(),
                r.getFinePerDay(), r.getDamageFineRate(), r.getLostFineRate(), r.getHoldDays(), r.getMaxRenewals());
    }
}
