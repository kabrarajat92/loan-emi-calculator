package com.loanwise.api.calculation;

import com.loanwise.api.common.ApiException;
import com.loanwise.api.user.AppUser;
import com.loanwise.api.user.AppUserRepository;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CalculationService {
    private final SavedCalculationRepository calculationRepository;
    private final AppUserRepository userRepository;
    private final EmiCalculator calculator;

    public CalculationService(
            SavedCalculationRepository calculationRepository,
            AppUserRepository userRepository,
            EmiCalculator calculator) {
        this.calculationRepository = calculationRepository;
        this.userRepository = userRepository;
        this.calculator = calculator;
    }

    @Transactional
    public HistoryItem save(UUID userId, CalculationRequest request) {
        AppUser user = getUser(userId);
        return HistoryItem.from(calculationRepository.save(
                new SavedCalculation(user, calculator.calculate(request))));
    }

    @Transactional(readOnly = true)
    public HistoryPage history(UUID userId, int page, int size) {
        Page<SavedCalculation> results = calculationRepository.findByUser_IdOrderByCreatedAtDescIdDesc(
                userId, PageRequest.of(page, size));
        return new HistoryPage(results.map(HistoryItem::from).getContent(), page, size,
                results.getTotalPages(), results.getTotalElements());
    }

    @Transactional
    public void delete(UUID userId, UUID calculationId) {
        SavedCalculation calculation = calculationRepository.findByIdAndUser_Id(calculationId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Saved calculation not found."));
        calculationRepository.delete(calculation);
    }

    private AppUser getUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Account no longer exists."));
    }
}
