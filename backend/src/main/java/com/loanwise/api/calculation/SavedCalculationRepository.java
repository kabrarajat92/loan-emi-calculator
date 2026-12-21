package com.loanwise.api.calculation;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SavedCalculationRepository extends JpaRepository<SavedCalculation, UUID> {
    Page<SavedCalculation> findByUser_IdOrderByCreatedAtDescIdDesc(UUID userId, Pageable pageable);
    Optional<SavedCalculation> findByIdAndUser_Id(UUID id, UUID userId);
}
