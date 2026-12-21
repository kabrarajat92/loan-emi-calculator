package com.loanwise.api.calculation;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record HistoryItem(
        UUID id,
        BigDecimal principal,
        BigDecimal annualRate,
        int tenureMonths,
        BigDecimal emi,
        BigDecimal totalInterest,
        BigDecimal totalPayment,
        Instant createdAt) {
    public static HistoryItem from(SavedCalculation calculation) {
        return new HistoryItem(
                calculation.getId(),
                calculation.getPrincipal(),
                calculation.getAnnualRate(),
                calculation.getTenureMonths(),
                calculation.getEmi(),
                calculation.getTotalInterest(),
                calculation.getTotalPayment(),
                calculation.getCreatedAt());
    }
}
