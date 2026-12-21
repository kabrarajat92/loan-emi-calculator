package com.loanwise.api.calculation;

import com.loanwise.api.user.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "saved_calculation")
public class SavedCalculation {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @Column(nullable = false, precision = 13, scale = 2)
    private BigDecimal principal;

    @Column(name = "annual_rate", nullable = false, precision = 6, scale = 3)
    private BigDecimal annualRate;

    @Column(name = "tenure_months", nullable = false)
    private int tenureMonths;

    @Column(nullable = false, precision = 13, scale = 2)
    private BigDecimal emi;

    @Column(name = "total_interest", nullable = false, precision = 13, scale = 2)
    private BigDecimal totalInterest;

    @Column(name = "total_payment", nullable = false, precision = 13, scale = 2)
    private BigDecimal totalPayment;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected SavedCalculation() {
    }

    public SavedCalculation(AppUser user, EmiResult result) {
        this.id = UUID.randomUUID();
        this.user = user;
        this.principal = result.principal();
        this.annualRate = result.annualRate();
        this.tenureMonths = result.tenureMonths();
        this.emi = result.emi();
        this.totalInterest = result.totalInterest();
        this.totalPayment = result.totalPayment();
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public BigDecimal getPrincipal() {
        return principal;
    }

    public BigDecimal getAnnualRate() {
        return annualRate;
    }

    public int getTenureMonths() {
        return tenureMonths;
    }

    public BigDecimal getEmi() {
        return emi;
    }

    public BigDecimal getTotalInterest() {
        return totalInterest;
    }

    public BigDecimal getTotalPayment() {
        return totalPayment;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
