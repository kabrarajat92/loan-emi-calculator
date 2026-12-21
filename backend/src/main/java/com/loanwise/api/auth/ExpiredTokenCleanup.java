package com.loanwise.api.auth;

import java.time.Instant;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ExpiredTokenCleanup {
    private static final int BATCH_SIZE = 1000;
    private static final int MAX_BATCHES_PER_RUN = 20;
    private final ActionTokenRepository actionTokenRepository;
    private final RefreshTokenRepository refreshTokenRepository;

    public ExpiredTokenCleanup(
            ActionTokenRepository actionTokenRepository,
            RefreshTokenRepository refreshTokenRepository) {
        this.actionTokenRepository = actionTokenRepository;
        this.refreshTokenRepository = refreshTokenRepository;
    }

    @Scheduled(fixedDelayString = "${app.cleanup.interval-ms:21600000}", initialDelayString = "60000")
    @Transactional
    public void deleteExpiredTokens() {
        for (int batch = 0; batch < MAX_BATCHES_PER_RUN; batch++) {
            Instant cutoff = Instant.now();
            int actionTokens = actionTokenRepository.deleteExpiredBatch(cutoff);
            int refreshTokens = refreshTokenRepository.deleteExpiredBatch(cutoff);
            if (actionTokens < BATCH_SIZE && refreshTokens < BATCH_SIZE) {
                return;
            }
        }
    }
}
