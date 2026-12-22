package com.slick.social_spark.service;

import com.slick.social_spark.repository.RefreshTokenRepository;
import java.time.Instant;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class RefreshTokenCleanupJob {
    private final RefreshTokenRepository refreshTokens;

    public RefreshTokenCleanupJob(RefreshTokenRepository refreshTokens) { this.refreshTokens = refreshTokens; }

    @Scheduled(cron = "0 20 3 * * *", zone = "UTC")
    @Transactional
    public void deleteExpiredFamilies() {
        refreshTokens.deleteExpiredFamilies(Instant.now());
    }
}
