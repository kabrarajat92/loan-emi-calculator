package com.loanwise.api.calculation;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/emi")
public class EmiController {
    private final EmiCalculator calculator;

    public EmiController(EmiCalculator calculator) {
        this.calculator = calculator;
    }

    @PostMapping("/calculate")
    public EmiResult calculate(@Valid @RequestBody CalculationRequest request) {
        return calculator.calculate(request);
    }
}
