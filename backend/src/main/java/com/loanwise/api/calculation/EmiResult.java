package com.loanwise.api.calculation;

import java.math.BigDecimal;

public record EmiResult(
        BigDecimal principal,
        BigDecimal annualRate,
        int tenureMonths,
        BigDecimal emi,
        BigDecimal totalInterest,
        BigDecimal totalPayment) {
}
