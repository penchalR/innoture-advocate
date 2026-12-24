package com.advocate.office.domain.document;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.advocate.office.AbstractApiTest;
import com.advocate.office.common.ApiException;
import com.advocate.office.domain.auth.LoginRateLimiter;
import com.advocate.office.domain.auth.Office;
import com.advocate.office.domain.auth.OfficeRepository;
import com.fasterxml.jackson.databind.JsonNode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;

/**
 * Verifies V8 release-blocker fixes:
 * - DEF-023: explicit transactional purge of extracted documents (segments + extractions removed,
 *   draft versions & audit history preserved, purge audit entry recorded, file bytes deleted)
 * - DEF-022: durable storage_cleanup_queue retry/backoff + concurrent extract/softDelete safety
 * - DEF-021: PostgreSQL-backed distributed LoginRateLimiter across simulated instances & restarts
 */
class ReleaseBlockerResolutionTest extends AbstractApiTest {

    @Autowired OfficeRepository offices;
    @Autowired DocumentService documentService;
    @Autowired JdbcTemplate jdbc;
    @Value("${app.storage.local-dir:./uploads}") String storageDir;

    private Office createOffice(String label) {
        Office o = new Office();
        o.setId(UUID.randomUUID());
        o.setName("RB Office " + label);
        o.setCreatedAt(LocalDateTime.now());
        return offices.save(o);
    }

    @Test
    void def023PurgeRemovesExtractedSegmentsAndFileBytesWhilePreservingDraftAndAudit() throws Exception {
        Office office = createOffice("PURGE");
        var adm = authService.createUser(office.getId(), "Purge Admin",
                "purge-" + UUID.randomUUID() + "@audit.test", "secret123", "ADMIN");
        String tok = login(adm.getEmail(), "secret123");

        UUID courtId = UUID.fromString(objectMapper.readTree(perform(post("/api/v1/reference/courts"), tok,
                Map.of("name", "Purge Court", "location", "AP")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).get("id").asText());
        UUID caseId = UUID.fromString(objectMapper.readTree(perform(post("/api/v1/cases"), tok,
                Map.of("caseNumber", "PRG-1", "title", "Purge Case", "courtId", courtId.toString()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asText());

        // Upload multilingual document and extract segments.
        byte[] content = "Paragraph one claim Rs. 150000.\n\nతెలుగు రెండవ పేరా.\n\nतीसरा पैराग्राफ।"
                .getBytes(StandardCharsets.UTF_8);
        JsonNode uploaded = objectMapper.readTree(mockMvc.perform(multipart("/api/v1/cases/" + caseId + "/documents")
                        .file(new MockMultipartFile("file", "claim.txt", "text/plain", content))
                        .header("Authorization", "Bearer " + tok))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        UUID docId = UUID.fromString(uploaded.get("id").asText());
        String sha256 = uploaded.get("sha256").asText();

        String storageKey = jdbc.queryForObject("SELECT storage_key FROM documents WHERE id = ?",
                String.class, docId);
        Path filePath = Path.of(storageDir).toAbsolutePath().normalize().resolve(storageKey);
        assertThat(Files.exists(filePath)).isTrue();

        // Extract text segments.
        JsonNode extracted = objectMapper.readTree(authed(post("/api/v1/documents/" + docId + "/extract"), tok)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        UUID extractionId = UUID.fromString(extracted.get("id").asText());
        assertThat(extracted.get("segmentCount").asInt()).isEqualTo(3);

        // Save signed URL prior to deletion.
        String signedUrl = objectMapper.readTree(authed(get("/api/v1/documents/" + docId + "/download-link"), tok)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("url").asText();

        // Create an immutable draft version citing this document.
        UUID draftId = UUID.fromString(objectMapper.readTree(perform(post("/api/v1/drafts"), tok, Map.of(
                "caseId", caseId.toString(), "docType", "LEGAL_NOTICE", "language", "en",
                "title", "Notice citing claim",
                "sections", List.of(Map.of("key", "facts", "heading", "Facts", "content", "See claim")),
                "sourceRefs", List.of(Map.of("documentId", docId.toString(),
                        "locationType", "PARAGRAPH", "locationIndex", 1))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asText());

        // Before deletion: sourceRefStatuses reports ACTIVE.
        String draftActive = getJson("/api/v1/drafts/" + draftId, tok).getResponse().getContentAsString();
        assertThat(objectMapper.readTree(draftActive).get("latest").get("sourceRefStatuses").get(0)
                .get("availability").asText()).isEqualTo("ACTIVE");

        // Soft-delete: signed URL immediately rejected with 401; sourceRefStatuses reports DELETED.
        authed(delete("/api/v1/documents/" + docId), tok).andExpect(status().isOk());
        mockMvc.perform(get(signedUrl)).andExpect(status().isUnauthorized());
        String draftDeleted = getJson("/api/v1/drafts/" + draftId, tok).getResponse().getContentAsString();
        assertThat(objectMapper.readTree(draftDeleted).get("latest").get("sourceRefStatuses").get(0)
                .get("availability").asText()).isEqualTo("DELETED");

        jdbc.update("UPDATE documents SET purge_after = now() - interval '1 minute' WHERE id = ?", docId);
        int purged = documentService.purgeExpiredTrash(office.getId(), LocalDateTime.now().plusSeconds(1));
        assertThat(purged).isEqualTo(1);

        // Idempotent repeat returns 0.
        assertThat(documentService.purgeExpiredTrash(office.getId(), LocalDateTime.now().plusSeconds(1))).isZero();

        // Document, extraction, segments, cleanup queue row, and actual file bytes are all gone.
        assertThat(jdbc.queryForObject("SELECT count(*) FROM documents WHERE id = ?", Integer.class, docId)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM document_extractions WHERE id = ?", Integer.class, extractionId)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM document_segments WHERE extraction_id = ?", Integer.class, extractionId)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM storage_cleanup_queue WHERE office_id = ?", Integer.class, office.getId())).isZero();
        assertThat(Files.exists(filePath)).isFalse();

        // Draft version & audit history preserved; sourceRefStatuses accurately marks PURGED_OR_MISSING.
        assertThat(jdbc.queryForObject("SELECT count(*) FROM ai_draft_versions WHERE draft_id = ?", Integer.class, draftId)).isEqualTo(1);
        String draftPurged = getJson("/api/v1/drafts/" + draftId, tok).getResponse().getContentAsString();
        assertThat(objectMapper.readTree(draftPurged).get("latest").get("sourceRefStatuses").get(0)
                .get("availability").asText()).isEqualTo("PURGED_OR_MISSING");
        String purgeAuditDetails = jdbc.queryForObject(
                "SELECT details FROM audit_log WHERE office_id = ? AND entity = 'document' AND entity_id = ? AND action = 'purge'",
                String.class, office.getId(), docId.toString());
        assertThat(purgeAuditDetails).contains(sha256).contains("\"extractionsRemoved\":1")
                .doesNotContain("తెలుగు").doesNotContain("150000");
        // Signed URL after purge returns 404.
        mockMvc.perform(get(signedUrl)).andExpect(status().isNotFound());
    }

    @Test
    void def022DurableStorageCleanupQueueRetriesFailuresAndHandlesConcurrentExtractDelete() throws Exception {
        Office office = createOffice("CLEANQ");
        var adm = authService.createUser(office.getId(), "CQ Admin",
                "cq-" + UUID.randomUUID() + "@audit.test", "secret123", "ADMIN");
        String tok = login(adm.getEmail(), "secret123");

        // 1. Simulated post-commit crash leaves a file on disk + queued row -> retry deletes file & row.
        String crashedKey = "crashed-" + UUID.randomUUID() + ".txt";
        Path root = Path.of(storageDir).toAbsolutePath().normalize();
        Files.createDirectories(root);
        Path crashedFile = root.resolve(crashedKey);
        Files.writeString(crashedFile, "residual confidential bytes");
        UUID okQueueId = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO storage_cleanup_queue (id, office_id, storage_key, reason, attempts, next_attempt_at)
                VALUES (?, ?, ?, 'TRASH_PURGE', 0, now() - interval '1 second')
                """, okQueueId, office.getId(), crashedKey);

        // 2. Simulated failing deletion (path-traversal rejected by deleteStrict) stays queued with backoff.
        UUID badQueueId = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO storage_cleanup_queue (id, office_id, storage_key, reason, attempts, next_attempt_at)
                VALUES (?, ?, '../outside-escape.txt', 'TRASH_PURGE', 0, now() - interval '1 second')
                """, badQueueId, office.getId());

        int cleaned = documentService.processPendingStorageCleanups(office.getId(), 10);
        assertThat(cleaned).isEqualTo(1);
        assertThat(Files.exists(crashedFile)).isFalse();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM storage_cleanup_queue WHERE id = ?", Integer.class, okQueueId)).isZero();

        Integer attempts = jdbc.queryForObject("SELECT attempts FROM storage_cleanup_queue WHERE id = ?", Integer.class, badQueueId);
        String lastError = jdbc.queryForObject("SELECT last_error FROM storage_cleanup_queue WHERE id = ?", String.class, badQueueId);
        assertThat(attempts).isEqualTo(1);
        assertThat(lastError).contains("Invalid storage key");
        // Backoff prevents immediate retry spam.
        assertThat(documentService.processPendingStorageCleanups(office.getId(), 10)).isZero();

        // Tenant ADMIN is blocked (403) from platform ops endpoint; platform operator gets counts (200).
        authed(get("/api/v1/admin/operations/storage-cleanups"), tok).andExpect(status().isForbidden());
        var plat = authService.createUser(office.getId(), "Plat Ops",
                "platops-" + UUID.randomUUID() + "@audit.test", "secret123", "ADMIN");
        jdbc.update("UPDATE users SET is_platform_admin = TRUE WHERE id = ?", plat.getId());
        String platTok = login(plat.getEmail(), "secret123");
        JsonNode ops = objectMapper.readTree(getJson("/api/v1/admin/operations/storage-cleanups", platTok)
                .getResponse().getContentAsString());
        assertThat(ops.get("pending").asLong()).isGreaterThanOrEqualTo(1);
        assertThat(ops.get("retrying").asLong()).isGreaterThanOrEqualTo(1);

        // Concurrent cleanup workers do not double-claim the same queued item.
        UUID raceFileId = UUID.randomUUID();
        String raceKey = "race-clean-" + UUID.randomUUID() + ".txt";
        Files.writeString(root.resolve(raceKey), "race cleanup bytes");
        jdbc.update("""
                INSERT INTO storage_cleanup_queue (id, office_id, storage_key, reason, attempts, next_attempt_at)
                VALUES (?, ?, ?, 'TRASH_PURGE', 0, now() - interval '1 second')
                """, raceFileId, office.getId(), raceKey);
        ExecutorService cPool = Executors.newFixedThreadPool(4);
        try {
            CountDownLatch cLatch = new CountDownLatch(1);
            List<Future<Integer>> cFutures = new ArrayList<>();
            for (int w = 0; w < 4; w++) {
                cFutures.add(cPool.submit(() -> {
                    cLatch.await(5, TimeUnit.SECONDS);
                    return documentService.processPendingStorageCleanups(office.getId(), 10);
                }));
            }
            cLatch.countDown();
            int totalCleaned = 0;
            for (Future<Integer> f : cFutures) {
                totalCleaned += f.get(10, TimeUnit.SECONDS);
            }
            assertThat(totalCleaned).isEqualTo(1);
            assertThat(Files.exists(root.resolve(raceKey))).isFalse();
        } finally {
            cPool.shutdownNow();
        }

        // UnconfiguredMalwareScanner must fail closed (UNAVAILABLE, never CLEAN).
        var scan = new UnconfiguredMalwareScanner().scan("x.pdf", new java.io.ByteArrayInputStream(new byte[]{1}));
        assertThat(scan.verdict()).isEqualTo(MalwareScanner.ScanVerdict.UNAVAILABLE);

        // 3. Concurrent extract + softDelete never resurrect soft-deleted document or return 500.
        UUID courtId = UUID.fromString(objectMapper.readTree(perform(post("/api/v1/reference/courts"), tok,
                Map.of("name", "CQ Court", "location", "AP")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).get("id").asText());
        UUID caseId = UUID.fromString(objectMapper.readTree(perform(post("/api/v1/cases"), tok,
                Map.of("caseNumber", "CQ-1", "title", "CQ Case", "courtId", courtId.toString()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asText());

        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            for (int i = 0; i < 4; i++) {
                UUID docId = UUID.fromString(objectMapper.readTree(mockMvc.perform(
                                multipart("/api/v1/cases/" + caseId + "/documents")
                                        .file(new MockMultipartFile("file", "ex-" + i + ".txt", "text/plain",
                                                ("Paragraph A.\n\nParagraph B " + i).getBytes(StandardCharsets.UTF_8)))
                                        .header("Authorization", "Bearer " + tok))
                        .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asText());
                CountDownLatch latch = new CountDownLatch(1);
                List<Integer> statuses = Collections.synchronizedList(new ArrayList<>());
                Future<?> fExt = pool.submit(() -> {
                    latch.await(5, TimeUnit.SECONDS);
                    statuses.add(authed(post("/api/v1/documents/" + docId + "/extract"), tok)
                            .andReturn().getResponse().getStatus());
                    return null;
                });
                Future<?> fDel = pool.submit(() -> {
                    latch.await(5, TimeUnit.SECONDS);
                    statuses.add(authed(delete("/api/v1/documents/" + docId), tok)
                            .andReturn().getResponse().getStatus());
                    return null;
                });
                latch.countDown();
                fExt.get(10, TimeUnit.SECONDS);
                fDel.get(10, TimeUnit.SECONDS);
                assertThat(statuses).allMatch(s -> s == 200 || s == 404);
                Integer trashed = jdbc.queryForObject(
                        "SELECT count(*) FROM documents WHERE id = ? AND deleted_at IS NOT NULL",
                        Integer.class, docId);
                assertThat(trashed).isEqualTo(1);
            }
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void def021PostgresLoginRateLimiterCoordinatesAcrossInstancesAndHashesPii() throws Exception {
        LoginRateLimiter instance1 = new LoginRateLimiter(jdbc);
        LoginRateLimiter instance2 = new LoginRateLimiter(jdbc);
        String email = "brute-" + UUID.randomUUID() + "@audit.test";
        String ip = "198.51.100.42";

        // 12 concurrent failures split across 2 simulated backend instances.
        ExecutorService pool = Executors.newFixedThreadPool(6);
        try {
            CountDownLatch latch = new CountDownLatch(1);
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < 12; i++) {
                final LoginRateLimiter limiter = (i % 2 == 0) ? instance1 : instance2;
                futures.add(pool.submit(() -> {
                    latch.await(5, TimeUnit.SECONDS);
                    limiter.recordFailure(email, ip);
                    return null;
                }));
            }
            latch.countDown();
            for (Future<?> f : futures) {
                f.get(10, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }

        // Verify raw email/IP are NOT stored (hashed SHA-256 bucket key only).
        String key = jdbc.queryForObject(
                "SELECT bucket_key FROM login_rate_limits WHERE failure_count = 12", String.class);
        assertThat(key).hasSize(64).doesNotContain(email).doesNotContain(ip);

        // Both instances AND a fresh restarted instance enforce 429 rate_limited.
        LoginRateLimiter restarted = new LoginRateLimiter(jdbc);
        for (LoginRateLimiter limiter : List.of(instance1, instance2, restarted)) {
            assertThatThrownBy(() -> limiter.checkAllowed(email, ip))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).status().value()).isEqualTo(429));
        }

        // Expired window allows login again and purgeExpired cleans stale row.
        jdbc.update("""
                UPDATE login_rate_limits
                   SET window_started_at = now() - interval '16 minutes',
                       locked_until = now() - interval '1 minute'
                 WHERE bucket_key = ?
                """, key);
        restarted.checkAllowed(email, ip);
        assertThat(restarted.purgeExpired()).isGreaterThanOrEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM login_rate_limits WHERE bucket_key = ?",
                Integer.class, key)).isZero();

        // Successful login clear() removes lockout across all instances.
        instance1.recordFailure(email, ip);
        instance2.clear(email, ip);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM login_rate_limits WHERE bucket_key = ?",
                Integer.class, key)).isZero();
    }
}
