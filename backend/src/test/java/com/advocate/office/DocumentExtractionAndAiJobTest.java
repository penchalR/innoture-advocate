package com.advocate.office;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.advocate.office.domain.ai.AiJobService;
import com.advocate.office.domain.auth.Office;
import com.advocate.office.domain.auth.OfficeRepository;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;

class DocumentExtractionAndAiJobTest extends AbstractApiTest {

    @Autowired AiJobService aiJobs;
    @Autowired JdbcTemplate jdbc;
    @Autowired OfficeRepository offices;

    @Test
    void extractionPersistsSegmentsCachesByHashAndEnforcesTenantAndRoleAccess() throws Exception {
        UUID courtId = createCourt("Extraction Court");
        UUID assignedCase = createCase(adminToken, courtId, null, advocateUserId);
        String body = "First paragraph.\n\nరెండవ పేరాగ్రాఫ్.";

        var upload = mockMvc.perform(multipart("/api/v1/cases/" + assignedCase + "/documents")
                        .file(new MockMultipartFile("file", "facts.txt", "text/plain",
                                body.getBytes(StandardCharsets.UTF_8)))
                        .header("Authorization", "Bearer " + advocateToken))
                .andExpect(status().isOk()).andReturn();
        String docId = objectMapper.readTree(upload.getResponse().getContentAsString()).get("id").asText();

        var first = authed(post("/api/v1/documents/" + docId + "/extract"), advocateToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EXTRACTED"))
                .andExpect(jsonPath("$.segmentCount").value(2))
                .andExpect(jsonPath("$.segments[1].text").value("రెండవ పేరాగ్రాఫ్."))
                .andReturn();
        String extractionId = objectMapper.readTree(first.getResponse().getContentAsString()).get("id").asText();

        // Repeated call reuses identical extraction record for same SHA-256.
        var second = authed(post("/api/v1/documents/" + docId + "/extract"), advocateToken)
                .andExpect(status().isOk()).andReturn();
        assertThat(objectMapper.readTree(second.getResponse().getContentAsString()).get("id").asText())
                .isEqualTo(extractionId);

        authed(get("/api/v1/documents/" + docId + "/extraction"), advocateToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.segmentCount").value(2));

        // Foreign office cannot extract or read extraction.
        Office foreign = new Office();
        foreign.setId(UUID.randomUUID());
        foreign.setName("Foreign Extraction Office");
        foreign.setCreatedAt(LocalDateTime.now());
        offices.save(foreign);
        var foreignAdmin = authService.createUser(foreign.getId(), "Foreign Admin",
                "fext-" + UUID.randomUUID() + "@example.test", "secret123", "ADMIN");
        String foreignToken = login(foreignAdmin.getEmail(), "secret123");
        authed(post("/api/v1/documents/" + docId + "/extract"), foreignToken).andExpect(status().isNotFound());
        authed(get("/api/v1/documents/" + docId + "/extraction"), foreignToken).andExpect(status().isNotFound());
    }

    @Test
    void aiJobsEnforceIdempotencyPermissionsClaimingLeaseRecoveryAndCancellation() throws Exception {
        jdbc.update("DELETE FROM ai_jobs");
        UUID courtId = createCourt("AI Job Court");
        UUID assignedCase = createCase(adminToken, courtId, null, advocateUserId);
        UUID unassignedCase = createCase(adminToken, courtId, null, null);

        // Upload & extract a real document on assignedCase (DEF-025 submit validation).
        String srcDocId = objectMapper.readTree(mockMvc.perform(multipart("/api/v1/cases/" + assignedCase + "/documents")
                        .file(new MockMultipartFile("file", "job-src.txt", "text/plain",
                                "Claimant seeks INR 50,000.".getBytes(StandardCharsets.UTF_8)))
                        .header("Authorization", "Bearer " + advocateToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("id").asText();
        authed(post("/api/v1/documents/" + srcDocId + "/extract"), advocateToken).andExpect(status().isOk());

        // Role & assignment gates.
        perform(post("/api/v1/ai/jobs"), assistantToken,
                Map.of("caseId", assignedCase.toString(), "operationType", "SUMMARY",
                        "documentIds", java.util.List.of(srcDocId)))
                .andExpect(status().isForbidden());
        perform(post("/api/v1/ai/jobs"), advocateToken,
                Map.of("caseId", unassignedCase.toString(), "operationType", "SUMMARY",
                        "documentIds", java.util.List.of(srcDocId)))
                .andExpect(status().isForbidden());

        // EXTRACTION jobs are explicitly rejected (runs synchronously via /documents/{id}/extract).
        perform(post("/api/v1/ai/jobs"), advocateToken,
                Map.of("caseId", assignedCase.toString(), "operationType", "EXTRACTION"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("unsupported_operation"));

        // Idempotent submission returns same job ID.
        var first = perform(post("/api/v1/ai/jobs").header("Idempotency-Key", "idem-1"), advocateToken,
                Map.of("caseId", assignedCase.toString(), "operationType", "SUMMARY", "maxAttempts", 3,
                        "documentIds", java.util.List.of(srcDocId), "summaryType", "BRIEF", "language", "en"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("QUEUED"))
                .andReturn();
        String jobIdStr = objectMapper.readTree(first.getResponse().getContentAsString()).get("id").asText();
        UUID jobId = UUID.fromString(jobIdStr);

        var dup = perform(post("/api/v1/ai/jobs").header("Idempotency-Key", "idem-1"), advocateToken,
                Map.of("caseId", assignedCase.toString(), "operationType", "SUMMARY", "maxAttempts", 3,
                        "documentIds", java.util.List.of(srcDocId), "summaryType", "BRIEF", "language", "en"))
                .andExpect(status().isAccepted()).andReturn();
        assertThat(objectMapper.readTree(dup.getResponse().getContentAsString()).get("id").asText())
                .isEqualTo(jobIdStr);

        // Atomic claiming prevents double pickup.
        var c1 = aiJobs.claimNext("worker-1", Duration.ofSeconds(30));
        assertThat(c1).isPresent();
        assertThat(c1.get().id()).isEqualTo(jobId);
        assertThat(c1.get().attemptCount()).isEqualTo(1);
        assertThat(c1.get().leaseToken()).isNotNull();
        assertThat(aiJobs.claimNext("worker-2", Duration.ofSeconds(30))).isEmpty();

        // Retryable failure transitions to RETRY_WAIT; due retry can be claimed again.
        assertThat(aiJobs.fail(jobId, "worker-1", c1.get().leaseToken(), true, false,
                "RATE_LIMIT", "try later", Duration.ZERO)).isTrue();
        authed(get("/api/v1/ai/jobs/" + jobId), advocateToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RETRY_WAIT"));

        var c2 = aiJobs.claimNext("worker-2", Duration.ofSeconds(30));
        assertThat(c2).isPresent();
        assertThat(c2.get().attemptCount()).isEqualTo(2);

        // Expired lease allows recovery by worker-3 (attempt 3 == maxAttempts) and rejects stale worker-2.
        jdbc.update("UPDATE ai_jobs SET lease_until = now() - interval '1 second' WHERE id = ?", jobId);
        var c3 = aiJobs.claimNext("worker-3", Duration.ofSeconds(30));
        assertThat(c3).isPresent();
        assertThat(c3.get().attemptCount()).isEqualTo(3);
        assertThat(c3.get().leaseToken()).isNotEqualTo(c2.get().leaseToken());
        assertThat(aiJobs.complete(jobId, "worker-2", c2.get().leaseToken(), "SUMMARY", "stale-ref")).isFalse();

        // Cancellation blocks late completion from worker-3.
        authed(post("/api/v1/ai/jobs/" + jobId + "/cancel"), advocateToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        assertThat(aiJobs.complete(jobId, "worker-3", c3.get().leaseToken(), "SUMMARY", "late-ref")).isFalse();
        authed(get("/api/v1/ai/jobs/" + jobId), advocateToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.resultRef").isEmpty());
        // Cancelling a terminal job conflicts.
        authed(post("/api/v1/ai/jobs/" + jobId + "/cancel"), advocateToken)
                .andExpect(status().isConflict());

        // Strict max_attempts: expired lease at attempt == max_attempts transitions to FAILED (never reclaimed).
        var capped = perform(post("/api/v1/ai/jobs"), advocateToken,
                Map.of("caseId", assignedCase.toString(), "operationType", "DRAFT", "maxAttempts", 1,
                        "documentIds", java.util.List.of(srcDocId), "docType", "AFFIDAVIT", "language", "en"))
                .andExpect(status().isAccepted()).andReturn();
        UUID cappedId = UUID.fromString(objectMapper.readTree(capped.getResponse().getContentAsString()).get("id").asText());
        var capClaim = aiJobs.claimNext("worker-cap", Duration.ofSeconds(30));
        assertThat(capClaim).isPresent();
        assertThat(capClaim.get().id()).isEqualTo(cappedId);
        jdbc.update("UPDATE ai_jobs SET lease_until = now() - interval '1 second' WHERE id = ?", cappedId);
        assertThat(aiJobs.claimNext("worker-cap-2", Duration.ofSeconds(30))).isEmpty();
        authed(get("/api/v1/ai/jobs/" + cappedId), advocateToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.errorCode").value("lease_exhausted"))
                .andExpect(jsonPath("$.attemptCount").value(1));
    }
}
