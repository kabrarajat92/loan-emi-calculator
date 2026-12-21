package com.loanwise.api.auth;

import java.util.Optional;
import java.util.UUID;
import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ActionTokenRepository extends JpaRepository<ActionToken, UUID> {
    Optional<ActionToken> findByTokenHashAndPurpose(String tokenHash, String purpose);
    void deleteByUser_IdAndPurpose(UUID userId, String purpose);
    void deleteByUser_Id(UUID userId);

    @Modifying
    @Query(value = "DELETE FROM action_token WHERE id IN (SELECT id FROM action_token WHERE expires_at < :cutoff ORDER BY expires_at LIMIT 1000)", nativeQuery = true)
    int deleteExpiredBatch(@Param("cutoff") Instant cutoff);
}
