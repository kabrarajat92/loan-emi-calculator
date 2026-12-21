package com.loanwise.api.calculation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class EmiCalculatorTest {
    private final EmiCalculator calculator = new EmiCalculator();

    @Test
    void calculatesReducingBalanceEmiAndTotals() {
        EmiResult result = calculator.calculate(new CalculationRequest(
                new BigDecimal("1000000.00"),
                new BigDecimal("9.00"),
                60));

        assertEquals(new BigDecimal("20758.36"), result.emi());
        assertEquals(new BigDecimal("245501.31"), result.totalInterest());
        assertEquals(new BigDecimal("1245501.31"), result.totalPayment());
    }

    @Test
    void zeroRateDoesNotProduceNegativeInterestWhenEmiRoundsDown() {
        EmiResult result = calculator.calculate(new CalculationRequest(
                new BigDecimal("100000.00"),
                new BigDecimal("0.000"),
                12));

        assertEquals(new BigDecimal("8333.33"), result.emi());
        assertEquals(new BigDecimal("0.00"), result.totalInterest());
        assertEquals(new BigDecimal("100000.00"), result.totalPayment());
    }
}
