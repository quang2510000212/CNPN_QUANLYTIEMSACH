package vn.edu.hutech.thuvien.loan.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Quy định mượn (bảng chỉ có một dòng, id = 1). */
@Entity
@Table(name = "loan_rules")
public class LoanRules {

    @Id
    private Integer id;

    @Column(name = "loan_days")
    private int loanDays;

    @Column(name = "max_books_student")
    private int maxBooksStudent;

    @Column(name = "max_books_lecturer")
    private int maxBooksLecturer;

    @Column(name = "fine_per_day")
    private long finePerDay;

    @Column(name = "damage_fine_rate")
    private BigDecimal damageFineRate;

    @Column(name = "lost_fine_rate")
    private BigDecimal lostFineRate;

    @Column(name = "hold_days")
    private int holdDays;

    @Column(name = "max_renewals")
    private int maxRenewals;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public int getLoanDays() {
        return loanDays;
    }

    public void setLoanDays(int loanDays) {
        this.loanDays = loanDays;
    }

    public int getMaxBooksStudent() {
        return maxBooksStudent;
    }

    public void setMaxBooksStudent(int maxBooksStudent) {
        this.maxBooksStudent = maxBooksStudent;
    }

    public int getMaxBooksLecturer() {
        return maxBooksLecturer;
    }

    public void setMaxBooksLecturer(int maxBooksLecturer) {
        this.maxBooksLecturer = maxBooksLecturer;
    }

    public long getFinePerDay() {
        return finePerDay;
    }

    public void setFinePerDay(long finePerDay) {
        this.finePerDay = finePerDay;
    }

    public BigDecimal getDamageFineRate() {
        return damageFineRate;
    }

    public void setDamageFineRate(BigDecimal damageFineRate) {
        this.damageFineRate = damageFineRate;
    }

    public BigDecimal getLostFineRate() {
        return lostFineRate;
    }

    public void setLostFineRate(BigDecimal lostFineRate) {
        this.lostFineRate = lostFineRate;
    }

    public int getHoldDays() {
        return holdDays;
    }

    public void setHoldDays(int holdDays) {
        this.holdDays = holdDays;
    }

    public int getMaxRenewals() {
        return maxRenewals;
    }

    public void setMaxRenewals(int maxRenewals) {
        this.maxRenewals = maxRenewals;
    }
}
