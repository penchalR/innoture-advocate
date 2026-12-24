package com.advocate.office.domain.document;

import com.advocate.office.domain.auth.Office;
import com.advocate.office.domain.auth.OfficeRepository;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Disabled-by-default scheduled cleanup for documents past their 1-month soft-delete
 * retention window (REQ-04-013). Logs counts only; never logs filenames or content.
 */
@Component
@EnableScheduling
@ConditionalOnProperty(name = "app.trash.purge-enabled", havingValue = "true", matchIfMissing = false)
public class TrashPurgeJob {

    private static final Logger log = LoggerFactory.getLogger(TrashPurgeJob.class);

    private final OfficeRepository offices;
    private final DocumentService documents;
    private final com.advocate.office.domain.auth.LoginRateLimiter rateLimiter;

    public TrashPurgeJob(OfficeRepository offices, DocumentService documents,
                         com.advocate.office.domain.auth.LoginRateLimiter rateLimiter) {
        this.offices = offices;
        this.documents = documents;
        this.rateLimiter = rateLimiter;
    }

    @Scheduled(cron = "${app.trash.purge-cron:0 0 3 * * *}")
    public void purgeExpired() {
        LocalDateTime now = LocalDateTime.now();
        int total = 0;
        for (Office office : offices.findAll()) {
            total += documents.purgeExpiredTrash(office.getId(), now);
        }
        int cleaned = documents.processAllPendingStorageCleanups(100);
        int rateLimitsPurged = rateLimiter.purgeExpired();
        if (total > 0 || cleaned > 0 || rateLimitsPurged > 0) {
            log.info("Purged {} expired documents, cleaned {} queued storage objects, pruned {} expired rate limits",
                    total, cleaned, rateLimitsPurged);
        }
    }
}
