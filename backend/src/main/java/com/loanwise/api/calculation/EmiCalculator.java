package com.loanwise.api.calculation;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import org.springframework.stereotype.Service;

@Service
public class EmiCalculator {
    private static final BigDecimal TWELVE_HUNDRED = new BigDecimal("1200");
    private static final int CURRENCY_SCALE = 2;
    private static final MathContext CALCULATION_CONTEXT = MathContext.DECIMAL128;

    public EmiResult calculate(CalculationRequest request) {
        BigDecimal principal = request.principal().setScale(CURRENCY_SCALE, RoundingMode.HALF_UP);
        BigDecimal monthlyRate = request.annualRate().divide(TWELVE_HUNDRED, CALCULATION_CONTEXT);
        BigDecimal rawEmi;
        if (monthlyRate.signum() == 0) {
            rawEmi = principal.divide(BigDecimal.valueOf(request.tenureMonths()), CALCULATION_CONTEXT);
        } else {
            BigDecimal factor = BigDecimal.ONE.add(monthlyRate)
                    .pow(request.tenureMonths(), CALCULATION_CONTEXT);
            rawEmi = principal.multiply(monthlyRate, CALCULATION_CONTEXT)
                    .multiply(factor, CALCULATION_CONTEXT)
                    .divide(factor.subtract(BigDecimal.ONE), CALCULATION_CONTEXT);
        }

        BigDecimal emi = rawEmi.setScale(CURRENCY_SCALE, RoundingMode.HALF_UP);
        BigDecimal totalPayment = rawEmi.multiply(BigDecimal.valueOf(request.tenureMonths()), CALCULATION_CONTEXT)
                .setScale(CURRENCY_SCALE, RoundingMode.HALF_UP);
        BigDecimal totalInterest = totalPayment.subtract(principal).setScale(CURRENCY_SCALE, RoundingMode.HALF_UP);
        return new EmiResult(principal, request.annualRate(), request.tenureMonths(), emi, totalInterest, totalPayment);
    }
}
