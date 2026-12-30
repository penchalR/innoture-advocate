package com.advocate.office.domain.ai;

import com.advocate.office.common.ApiException;
import com.advocate.office.common.CurrentUser;
import com.advocate.office.domain.audit.AuditService;
import com.advocate.office.domain.casemgmt.CaseEntity;
import com.advocate.office.domain.casemgmt.CaseRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Durable PostgreSQL-backed AI generation job state machine (spec sections 12 & 19):
 * QUEUED -> RUNNING -> SUCCEEDED, with RETRY_WAIT, FAILED, CANCELLED.
 *
 * Enforces strict max_attempts (including crash recovery), lease fencing tokens (lease_token),
 * lease renewal, uncertain external execution tracking, and atomic completion tied to real
 * persisted draft/summary resource identifiers.
 */
@Service
public class AiJobService {

    private static final Set<String> SUPPORTED_OPERATIONS = Set.of("DRAFT", "SUMMARY");
    private static final RowMapper<AiJobView> ROW = AiJobService::mapRow;

    public record AiJobPayload(
            List<UUID> documentIds,
            String docType,
            String summaryType,
            String language,
            UUID templateId,
            String instructions) {}

    public record AiJobView(
            UUID id, UUID officeId, UUID requestedBy, UUID caseId, String operationType,
            String idempotencyKey, String status, int attemptCount, int maxAttempts,
            String leaseOwner, UUID leaseToken, OffsetDateTime leaseUntil, OffsetDateTime nextRetryAt,
            String promptVersion, String provider, String model,
            String errorCode, String errorMessage,
            String resultType, String resultRef, boolean executionUncertain,
            String requestPayloadJson,
            OffsetDateTime createdAt, OffsetDateTime updatedAt, OffsetDateTime completedAt) {}

    public record SubmitJobCommand(
            UUID caseId, String operationType, String idempotencyKey,
            String promptVersion, String provider, String model, Integer maxAttempts,
            AiJobPayload payload) {

        /** Backward-compatible 7-arg constructor. */
        public SubmitJobCommand(UUID caseId, String operationType, String idempotencyKey,
                                String promptVersion, String provider, String model, Integer maxAttempts) {
            this(caseId, operationType, idempotencyKey, promptVersion, provider, model, maxAttempts, null);
        }
    }

    private final JdbcTemplate jdbc;
    private final CaseRepository cases;
    private final AuditService audit;
    private final AiContextBuilder contextBuilder;
    private final Environment environment;
    private final ObjectMapper mapper = new ObjectMapper();

    @org.springframework.beans.factory.annotation.Autowired
    public AiJobService(JdbcTemplate jdbc, CaseRepository cases, AuditService audit,
                        AiContextBuilder contextBuilder, Environment environment) {
        this.jdbc = jdbc;
        this.cases = cases;
        this.audit = audit;
        this.contextBuilder = contextBuilder;
        this.environment = environment;
    }

    /** Convenience constructor for isolated tests without AiContextBuilder. */
    AiJobService(JdbcTemplate jdbc, CaseRepository cases, AuditService audit) {
        this(jdbc, cases, audit, null, null);
    }

    @Transactional
    public AiJobView submit(CurrentUser actor, SubmitJobCommand command) {
        if ("ASSISTANT".equals(actor.role())) {
            throw ApiException.forbidden("Assistants are not permitted to start AI jobs");
        }
        String op = command.operationType() == null ? "" : command.operationType().trim().toUpperCase();
        if ("EXTRACTION".equals(op)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "unsupported_operation",
                    "EXTRACTION jobs are not queued; call POST /api/v1/documents/{id}/extract synchronously.");
        }
        if (!SUPPORTED_OPERATIONS.contains(op)) {
            throw ApiException.badRequest("operationType must be DRAFT or SUMMARY");
        }
        if (command.caseId() == null) {
            throw ApiException.badRequest("caseId is required for AI generation jobs");
        }
        requireCaseAccess(actor, command.caseId());
        String idemKey = normalizeIdempotencyKey(command.idempotencyKey());
        if (idemKey != null) {
            Optional<AiJobView> existing = findByIdempotency(actor.officeId(), actor.id(), idemKey);
            if (existing.isPresent()) {
                return existing.get();
            }
        }
        int maxAttempts = command.maxAttempts() == null ? 3 : command.maxAttempts();
        if (maxAttempts < 1 || maxAttempts > 5) {
            throw ApiException.badRequest("maxAttempts must be between 1 and 5");
        }
        // DEF-025: Eagerly verify selected document ownership, case association, and EXTRACTED state.
        if (command.payload() == null || command.payload().documentIds() == null
                || command.payload().documentIds().isEmpty()) {
            throw ApiException.badRequest("Select at least one extracted document for generation");
        }
        if (contextBuilder != null) {
            contextBuilder.build(actor.officeId(), command.caseId(),
                    command.payload().documentIds(), command.payload().templateId(),
                    command.payload().docType(), command.payload().summaryType(),
                    command.payload().language(), command.payload().instructions());
        }
        if (environment != null) {
            AiRoute.ensureJobProcessingAvailable(environment);
        }
        String payloadJson;
        if (command.payload().instructions() != null && command.payload().instructions().length() > 1500) {
            throw ApiException.badRequest("instructions must not exceed 1500 characters");
        }
        try {
            payloadJson = mapper.writeValueAsString(command.payload());
        } catch (Exception ex) {
            throw ApiException.badRequest("Invalid job request payload");
        }
        UUID id = UUID.randomUUID();
        if (idemKey != null) {
            // DEF-012: Avoid aborted PostgreSQL transactions on concurrent duplicate inserts.
            jdbc.update("""
                    INSERT INTO ai_jobs (
                        id, office_id, requested_by, case_id, operation_type, idempotency_key,
                        status, attempt_count, max_attempts, prompt_version, provider, model, request_payload_json
                    ) VALUES (?, ?, ?, ?, ?, ?, 'QUEUED', 0, ?, ?, ?, ?, ?)
                    ON CONFLICT (office_id, requested_by, idempotency_key) WHERE idempotency_key IS NOT NULL
                    DO NOTHING
                    """,
                    id, actor.officeId(), actor.id(), command.caseId(), op,
                    idemKey, maxAttempts, command.promptVersion(), command.provider(), command.model(), payloadJson);
            AiJobView resolved = findByIdempotency(actor.officeId(), actor.id(), idemKey)
                    .orElseThrow(() -> ApiException.conflict("Duplicate job submission conflict"));
            if (resolved.id().equals(id)) {
                audit.record(actor.officeId(), "ai_job", id.toString(), "submit", actor.id(),
                        Map.of("operationType", op));
            }
            return resolved;
        }
        jdbc.update("""
                INSERT INTO ai_jobs (
                    id, office_id, requested_by, case_id, operation_type, idempotency_key,
                    status, attempt_count, max_attempts, prompt_version, provider, model, request_payload_json
                ) VALUES (?, ?, ?, ?, ?, NULL, 'QUEUED', 0, ?, ?, ?, ?, ?)
                """,
                id, actor.officeId(), actor.id(), command.caseId(), op,
                maxAttempts, command.promptVersion(), command.provider(), command.model(), payloadJson);
        audit.record(actor.officeId(), "ai_job", id.toString(), "submit", actor.id(),
                Map.of("operationType", op));
        return findByIdInternal(actor.officeId(), id)
                .orElseThrow(() -> new IllegalStateException("Submitted AI job not found"));
    }

    public AiJobView get(CurrentUser actor, UUID jobId) {
        AiJobView job = findByIdInternal(actor.officeId(), jobId)
                .orElseThrow(() -> ApiException.notFound("AI job not found"));
        enforceJobAccess(actor, job);
        return job;
    }

    public List<AiJobView> list(CurrentUser actor, UUID caseId) {
        if (caseId != null) {
            requireCaseAccess(actor, caseId);
            return jdbc.query("""
                    SELECT * FROM ai_jobs WHERE office_id = ? AND case_id = ?
                    ORDER BY created_at DESC LIMIT 100
                    """, ROW, actor.officeId(), caseId);
        }
        if ("ADMIN".equals(actor.role())) {
            return jdbc.query("""
                    SELECT * FROM ai_jobs WHERE office_id = ?
                    ORDER BY created_at DESC LIMIT 100
                    """, ROW, actor.officeId());
        }
        return jdbc.query("""
                SELECT * FROM ai_jobs WHERE office_id = ? AND requested_by = ?
                ORDER BY created_at DESC LIMIT 100
                """, ROW, actor.officeId(), actor.id());
    }

    @Transactional
    public AiJobView cancel(CurrentUser actor, UUID jobId) {
        AiJobView job = get(actor, jobId);
        int updated = jdbc.update("""
                UPDATE ai_jobs
                   SET status = 'CANCELLED',
                       lease_owner = NULL,
                       lease_token = NULL,
                       lease_until = NULL,
                       completed_at = now(),
                       updated_at = now()
                 WHERE office_id = ? AND id = ?
                   AND status IN ('QUEUED', 'RUNNING', 'RETRY_WAIT')
                """, actor.officeId(), jobId);
        if (updated == 0) {
            throw ApiException.conflict("Job can no longer be cancelled from status " + job.status());
        }
        audit.record(actor.officeId(), "ai_job", jobId.toString(), "cancel", actor.id(),
                Map.of("previousStatus", job.status()));
        return findByIdInternal(actor.officeId(), jobId).orElseThrow();
    }

    /**
     * Atomically claims one claimable job with a fresh fencing token (lease_token).
     * Strictly enforces attempt_count < max_attempts (including expired RUNNING leases),
     * and never reclaims uncertain external executions.
     */
    @Transactional
    public Optional<AiJobView> claimNext(String workerId, Duration leaseDuration) {
        if (workerId == null || workerId.isBlank()) {
            throw new IllegalArgumentException("workerId is required");
        }
        // First transition any expired RUNNING jobs that have exhausted max_attempts to FAILED.
        jdbc.update("""
                UPDATE ai_jobs
                   SET status = 'FAILED',
                       error_code = COALESCE(error_code, 'lease_exhausted'),
                       error_message = COALESCE(error_message, 'Job exceeded maximum attempts after worker lease expiry'),
                       lease_owner = NULL,
                       lease_token = NULL,
                       lease_until = NULL,
                       completed_at = now(),
                       updated_at = now()
                 WHERE status = 'RUNNING'
                   AND lease_until IS NOT NULL
                   AND lease_until < now()
                   AND attempt_count >= max_attempts
                """);

        long leaseSeconds = Math.max(1L, leaseDuration.toSeconds());
        UUID token = UUID.randomUUID();
        List<AiJobView> claimed = jdbc.query("""
                UPDATE ai_jobs
                   SET status = 'RUNNING',
                       attempt_count = attempt_count + 1,
                       lease_owner = ?,
                       lease_token = ?,
                       lease_until = now() + make_interval(secs => ?),
                       updated_at = now()
                 WHERE id = (
                     SELECT id FROM ai_jobs
                      WHERE attempt_count < max_attempts
                        AND execution_uncertain = FALSE
                        AND (
                            status = 'QUEUED'
                            OR (status = 'RETRY_WAIT' AND (next_retry_at IS NULL OR next_retry_at <= now()))
                            OR (status = 'RUNNING' AND lease_until IS NOT NULL AND lease_until < now())
                        )
                      ORDER BY created_at ASC
                      FOR UPDATE SKIP LOCKED
                      LIMIT 1
                 )
                RETURNING *
                """, ROW, workerId, token, leaseSeconds);
        return claimed.isEmpty() ? Optional.empty() : Optional.of(claimed.get(0));
    }

    /** Renews an active lease held by the exact (leaseOwner, leaseToken) pair. */
    @Transactional
    public boolean renewLease(UUID jobId, String leaseOwner, UUID leaseToken, Duration leaseDuration) {
        if (leaseToken == null) {
            return false;
        }
        long leaseSeconds = Math.max(1L, leaseDuration.toSeconds());
        int updated = jdbc.update("""
                UPDATE ai_jobs
                   SET lease_until = now() + make_interval(secs => ?),
                       updated_at = now()
                 WHERE id = ? AND status = 'RUNNING' AND lease_owner = ? AND lease_token = ?
                """, leaseSeconds, jobId, leaseOwner, leaseToken);
        return updated == 1;
    }

    /**
     * Completes a job ONLY when fenced by (leaseOwner, leaseToken) AND paired with a
     * real persisted DRAFT or SUMMARY identifier.
     */
    @Transactional
    public boolean complete(UUID jobId, String leaseOwner, UUID leaseToken, String resultType, String resultRef) {
        return complete(jobId, leaseOwner, leaseToken, resultType, resultRef, null, null);
    }

    @Transactional
    public boolean complete(UUID jobId, String leaseOwner, UUID leaseToken, String resultType, String resultRef,
                            String provider, String model) {
        if (leaseToken == null || resultRef == null || resultRef.isBlank()) {
            throw new IllegalArgumentException("leaseToken and real resultRef are required to complete a job");
        }
        if (!"DRAFT".equals(resultType) && !"SUMMARY".equals(resultType)) {
            throw new IllegalArgumentException("resultType must be DRAFT or SUMMARY");
        }
        int updated = jdbc.update("""
                UPDATE ai_jobs
                   SET status = 'SUCCEEDED',
                       result_type = ?,
                       result_ref = ?,
                       provider = COALESCE(?, provider),
                       model = COALESCE(?, model),
                       error_code = NULL,
                       error_message = NULL,
                       lease_owner = NULL,
                       lease_token = NULL,
                       lease_until = NULL,
                       completed_at = now(),
                       updated_at = now()
                 WHERE id = ? AND status = 'RUNNING' AND lease_owner = ? AND lease_token = ?
                """, resultType, resultRef, provider, model, jobId, leaseOwner, leaseToken);
        return updated == 1;
    }

    /**
     * Transitions an owned RUNNING job to RETRY_WAIT (if retryable, not uncertain, and under cap)
     * or FAILED. DEF-026: Always requires a non-null fencing leaseToken.
     */
    @Transactional
    public boolean fail(UUID jobId, String leaseOwner, UUID leaseToken, boolean retryable,
                        boolean executionUncertain, String errorCode, String errorMessage,
                        Duration retryDelay) {
        if (leaseToken == null) {
            throw new IllegalArgumentException("leaseToken is required to fail a claimed job");
        }
        boolean canRetry = retryable && !executionUncertain;
        long delaySeconds = retryDelay == null ? 0L : Math.max(0L, retryDelay.toSeconds());
        String safeCode = trimLen(errorCode, 60);
        String safeMsg = trimLen(errorMessage, 500);
        int updated = jdbc.update("""
                UPDATE ai_jobs
                   SET status = CASE
                           WHEN ? AND attempt_count < max_attempts THEN 'RETRY_WAIT'
                           ELSE 'FAILED'
                       END,
                       execution_uncertain = execution_uncertain OR ?,
                       next_retry_at = CASE
                           WHEN ? AND attempt_count < max_attempts THEN now() + make_interval(secs => ?)
                           ELSE NULL
                       END,
                       completed_at = CASE
                           WHEN ? AND attempt_count < max_attempts THEN NULL
                           ELSE now()
                       END,
                       error_code = ?,
                       error_message = ?,
                       lease_owner = NULL,
                       lease_token = NULL,
                       lease_until = NULL,
                       updated_at = now()
                 WHERE id = ? AND status = 'RUNNING' AND lease_owner = ? AND lease_token = ?
                """,
                canRetry, executionUncertain, canRetry, delaySeconds, canRetry,
                safeCode, safeMsg, jobId, leaseOwner, leaseToken);
        return updated == 1;
    }

    private void enforceJobAccess(CurrentUser actor, AiJobView job) {
        if ("ADMIN".equals(actor.role())) {
            return;
        }
        if ("ASSISTANT".equals(actor.role())) {
            throw ApiException.forbidden("Assistants are not permitted to access AI jobs");
        }
        if (job.caseId() != null) {
            requireCaseAccess(actor, job.caseId());
            return;
        }
        if (!actor.id().equals(job.requestedBy())) {
            throw ApiException.forbidden("You do not have permission to access this AI job");
        }
    }

    private CaseEntity requireCaseAccess(CurrentUser actor, UUID caseId) {
        CaseEntity entity = cases.findByOfficeIdAndId(actor.officeId(), caseId)
                .orElseThrow(() -> ApiException.notFound("Case not found"));
        if ("ADVOCATE".equals(actor.role()) && !actor.id().equals(entity.getAssignedAdvocateId())) {
            throw ApiException.forbidden("Advocates may access AI jobs only for assigned cases");
        }
        return entity;
    }

    private Optional<AiJobView> findByIdempotency(UUID officeId, UUID userId, String key) {
        List<AiJobView> rows = jdbc.query("""
                SELECT * FROM ai_jobs
                 WHERE office_id = ? AND requested_by = ? AND idempotency_key = ?
                """, ROW, officeId, userId, key);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    private Optional<AiJobView> findByIdInternal(UUID officeId, UUID jobId) {
        List<AiJobView> rows = jdbc.query("""
                SELECT * FROM ai_jobs WHERE office_id = ? AND id = ?
                """, ROW, officeId, jobId);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    private static String normalizeIdempotencyKey(String key) {
        if (key == null || key.isBlank()) {
            return null;
        }
        String trimmed = key.trim();
        if (trimmed.length() > 120) {
            throw ApiException.badRequest("idempotencyKey exceeds 120 characters");
        }
        return trimmed;
    }

    private static String trimLen(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static AiJobView mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new AiJobView(
                rs.getObject("id", UUID.class),
                rs.getObject("office_id", UUID.class),
                rs.getObject("requested_by", UUID.class),
                rs.getObject("case_id", UUID.class),
                rs.getString("operation_type"),
                rs.getString("idempotency_key"),
                rs.getString("status"),
                rs.getInt("attempt_count"),
                rs.getInt("max_attempts"),
                rs.getString("lease_owner"),
                rs.getObject("lease_token", UUID.class),
                rs.getObject("lease_until", OffsetDateTime.class),
                rs.getObject("next_retry_at", OffsetDateTime.class),
                rs.getString("prompt_version"),
                rs.getString("provider"),
                rs.getString("model"),
                rs.getString("error_code"),
                rs.getString("error_message"),
                rs.getString("result_type"),
                rs.getString("result_ref"),
                rs.getBoolean("execution_uncertain"),
                rs.getString("request_payload_json"),
                rs.getObject("created_at", OffsetDateTime.class),
                rs.getObject("updated_at", OffsetDateTime.class),
                rs.getObject("completed_at", OffsetDateTime.class));
    }
}
