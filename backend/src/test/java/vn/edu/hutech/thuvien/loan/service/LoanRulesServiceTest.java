package vn.edu.hutech.thuvien.loan.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import vn.edu.hutech.thuvien.common.exception.NotFoundException;
import vn.edu.hutech.thuvien.loan.entity.LoanRules;
import vn.edu.hutech.thuvien.loan.repository.LoanRulesRepository;
import vn.edu.hutech.thuvien.loan.web.LoanRulesRequest;

@ExtendWith(MockitoExtension.class)
class LoanRulesServiceTest {

    @Mock
    LoanRulesRepository repository;

    private LoanRules rules() {
        LoanRules r = new LoanRules();
        r.setId(1);
        r.setLoanDays(14);
        r.setMaxBooksStudent(5);
        r.setMaxBooksLecturer(10);
        r.setFinePerDay(5000);
        r.setDamageFineRate(new BigDecimal("0.50"));
        r.setLostFineRate(new BigDecimal("1.00"));
        r.setHoldDays(3);
        r.setMaxRenewals(1);
        return r;
    }

    @Test
    void currentReturnsRules() {
        when(repository.findById(1)).thenReturn(Optional.of(rules()));
        assertThat(new LoanRulesService(repository).current().getLoanDays()).isEqualTo(14);
    }

    @Test
    void currentThrowsWhenMissing() {
        when(repository.findById(1)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> new LoanRulesService(repository).current()).isInstanceOf(NotFoundException.class);
    }

    @Test
    void updateOverwritesAllFields() {
        when(repository.findById(1)).thenReturn(Optional.of(rules()));
        when(repository.save(any(LoanRules.class))).thenAnswer(inv -> inv.getArgument(0));

        LoanRulesResponse response = new LoanRulesService(repository).update(new LoanRulesRequest(
                21, 6, 12, 2000L, new BigDecimal("0.7"), new BigDecimal("1.5"), 5, 2));

        assertThat(response.loanDays()).isEqualTo(21);
        assertThat(response.maxBooksStudent()).isEqualTo(6);
        assertThat(response.maxBooksLecturer()).isEqualTo(12);
        assertThat(response.finePerDay()).isEqualTo(2000L);
        assertThat(response.damageFineRate()).isEqualByComparingTo("0.70");
        assertThat(response.lostFineRate()).isEqualByComparingTo("1.50");
        assertThat(response.holdDays()).isEqualTo(5);
        assertThat(response.maxRenewals()).isEqualTo(2);
    }
}
