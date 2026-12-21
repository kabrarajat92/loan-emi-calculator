package com.loanwise.api.auth;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {
    Optional<RefreshToken> findByTokenHash(String tokenHash);
    void deleteByTokenHash(String tokenHash);
    void deleteByUser_Id(UUID userId);
    void deleteByUser_IdAndExpiresAtBefore(UUID userId, Instant expiresAt);

    @Modifying
    @Query(value = "DELETE FROM refresh_token WHERE id IN (SELECT id FROM refresh_token WHERE expires_at < :cutoff ORDER BY expires_at LIMIT 1000)", nativeQuery = true)
    int deleteExpiredBatch(@Param("cutoff") Instant cutoff);
}
