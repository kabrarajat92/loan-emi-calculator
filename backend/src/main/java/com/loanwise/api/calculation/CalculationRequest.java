package com.loanwise.api.calculation;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record CalculationRequest(
        @NotNull @DecimalMin(value = "0.01") @DecimalMax(value = "1000000000.00")
        @Digits(integer = 10, fraction = 2) BigDecimal principal,
        @NotNull @DecimalMin(value = "0.00") @DecimalMax(value = "100.000")
        @Digits(integer = 3, fraction = 3) BigDecimal annualRate,
        @NotNull @Min(1) @Max(360) Integer tenureMonths) {
}
