package com.advocate.office.domain.ai;

import com.advocate.office.common.ApiException;
import com.advocate.office.common.CurrentUser;
import com.advocate.office.domain.auth.UserRepository;
import com.advocate.office.domain.casemgmt.CaseRepository;
import com.advocate.office.domain.workspace.DraftAndSummaryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Disabled-by-default durable worker executing the real case-to-draft/summary pipeline:
 * 1. Atomic claim with lease_token fencing and strict max_attempts.
 * 2. Re-check persisted account status, role, and ADVOCATE case assignment.
 * 3. Build real case + extracted-evidence context (never fictional fixtures).
 * 4. Call configured AI provider (mock in test/dev, or real provider).
 * 5. Strictly validate structured JSON output and real document citations.
 * 6. Atomically persist draft/summary (idempotent via source_job_id) AND complete job
 *    with the real resource ID inside one DB transaction (rolls back on cancel/supersede).
 */
@Component
@EnableScheduling
@ConditionalOnProperty(name = "app.ai.worker.enabled", havingValue = "true", matchIfMissing = false)
public class AiJobWorker {

    private final AiJobService jobs;
    private final AiGeneration generation;
    private final UserRepository users;
    private final CaseRepository cases;
    private final AiContextBuilder contextBuilder;
    private final AiOutputValidator outputValidator;
    private final DraftAndSummaryService workspace;
    private final TransactionTemplate txTemplate;
    private final ObjectMapper mapper;
    private final String workerId = "worker-" + UUID.randomUUID();

    @Autowired
    public AiJobWorker(AiJobService jobs, AiGeneration generation, UserRepository users,
                       CaseRepository cases, AiContextBuilder contextBuilder,
                       AiOutputValidator outputValidator, DraftAndSummaryService workspace,
                       TransactionTemplate txTemplate, ObjectMapper mapper) {
        this.jobs = jobs;
        this.generation = generation;
        this.users = users;
        this.cases = cases;
        this.contextBuilder = contextBuilder;
        this.outputValidator = outputValidator;
        this.workspace = workspace;
        this.txTemplate = txTemplate;
        this.mapper = mapper;
    }

    @Scheduled(fixedDelayString = "${app.ai.worker.poll-ms:5000}")
    public void pollOnce() {
        processOne(workerId);
    }

    /** Executes at most one claimable job. Exposed for deterministic testing. */
    public boolean processOne(String owner) {
        Optional<AiJobService.AiJobView> claimedOpt = jobs.claimNext(owner, Duration.ofMinutes(2));
        if (claimedOpt.isEmpty()) {
            return false;
        }
        AiJobService.AiJobView job = claimedOpt.get();
        UUID token = job.leaseToken();

        var accountOpt = users.findByOfficeIdAndId(job.officeId(), job.requestedBy());
        if (accountOpt.isEmpty() || !Boolean.TRUE.equals(accountOpt.get().getActive())
                || !(accountOpt.get().getRole().equals("ADMIN") || accountOpt.get().getRole().equals("ADVOCATE"))) {
            jobs.fail(job.id(), owner, token, false, false, "account_revoked",
                    "Requesting account is inactive or no longer authorized", Duration.ZERO);
            return true;
        }
        var account = accountOpt.get();
        CurrentUser actor = new CurrentUser(account.getId(), account.getOfficeId(),
                account.getEmail(), account.getRole());

        try {
            if (job.caseId() == null) {
                throw ApiException.badRequest("Generation job requires a caseId");
            }
            if ("ADVOCATE".equals(actor.role())) {
                var c = cases.findByOfficeIdAndId(actor.officeId(), job.caseId())
                        .orElseThrow(() -> ApiException.notFound("Case not found"));
                if (!actor.id().equals(c.getAssignedAdvocateId())) {
                    throw ApiException.forbidden("Advocate is no longer assigned to this case");
                }
            }
            if (job.requestPayloadJson() == null || job.requestPayloadJson().isBlank()) {
                throw ApiException.badRequest("Generation job is missing required document context payload");
            }
            AiJobService.AiJobPayload payload = mapper.readValue(
                    job.requestPayloadJson(), AiJobService.AiJobPayload.class);

            AiContextBuilder.BuiltContext ctx = contextBuilder.build(
                    actor.officeId(), job.caseId(), payload.documentIds(),
                    payload.templateId(), payload.docType(), payload.summaryType(),
                    payload.language(), payload.instructions());

            AiGeneration.Task task = switch (job.operationType()) {
                case "DRAFT" -> AiGeneration.Task.DRAFT;
                case "SUMMARY" -> AiGeneration.Task.SUMMARY;
                default -> throw ApiException.badRequest("Unsupported worker operation: " + job.operationType());
            };

            // DEF-026: Active lease heartbeat during slow provider calls so lease does not expire mid-flight.
            java.util.concurrent.atomic.AtomicBoolean leaseLost = new java.util.concurrent.atomic.AtomicBoolean(false);
            java.util.concurrent.ScheduledExecutorService heartbeat = java.util.concurrent.Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "ai-lease-heartbeat");
                t.setDaemon(true);
                return t;
            });
            heartbeat.scheduleAtFixedRate(() -> {
                try {
                    if (!jobs.renewLease(job.id(), owner, token, Duration.ofMinutes(2))) {
                        leaseLost.set(true);
                    }
                } catch (RuntimeException ignored) {
                    // Best-effort heartbeat; final fenced check decides commit vs rollback.
                }
            }, 30, 30, java.util.concurrent.TimeUnit.SECONDS);

            AiGeneration.StructuredResult genResult;
            try {
                genResult = generation.generateStructured(
                        actor, task, job.operationType(), ctx.promptSource());
            } finally {
                heartbeat.shutdownNow();
            }

            if (leaseLost.get() || !jobs.renewLease(job.id(), owner, token, Duration.ofMinutes(2))) {
                return true; // Cancelled or reclaimed while provider was running.
            }

            if ("DRAFT".equals(job.operationType())) {
                AiOutputValidator.ValidatedDraft validated = outputValidator.validateDraft(
                        actor.officeId(), job.caseId(), ctx.documentIds(),
                        ctx.sourceTextForDiscrepancyCheck(), genResult.text());
                txTemplate.executeWithoutResult(status -> {
                    var draft = workspace.createDraft(
                            actor, job.caseId(), payload.templateId(), job.id(),
                            validated.docType(), validated.language(), validated.title(),
                            validated.sections(), validated.sourceRefs(), validated.missingInfo(),
                            String.join("; ", validated.uncertaintyNotes()));
                    boolean completed = jobs.complete(
                            job.id(), owner, token, "DRAFT", draft.id().toString(), genResult.provider(), genResult.model());
                    if (!completed) {
                        status.setRollbackOnly();
                    }
                });
            } else {
                AiOutputValidator.ValidatedSummary validated = outputValidator.validateSummary(
                        actor.officeId(), job.caseId(), ctx.documentIds(),
                        ctx.sourceTextForDiscrepancyCheck(), genResult.text());
                txTemplate.executeWithoutResult(status -> {
                    var summary = workspace.createSummary(
                            actor, job.caseId(), job.id(),
                            validated.summaryType(), validated.language(), validated.title(),
                            validated.content(), validated.sourceRefs(),
                            validated.coverage(), validated.warnings());
                    boolean completed = jobs.complete(
                            job.id(), owner, token, "SUMMARY", summary.id().toString(), genResult.provider(), genResult.model());
                    if (!completed) {
                        status.setRollbackOnly();
                    }
                });
            }
        } catch (ApiException ex) {
            int status = ex.status().value();
            boolean uncertain = "ai_execution_unknown".equals(ex.code());
            boolean retryable = !uncertain && (status == 429 || status == 503 || status == 504);
            long backoffSec = Math.min(60L, 5L * (1L << Math.min(3, Math.max(0, job.attemptCount() - 1))));
            jobs.fail(job.id(), owner, token, retryable, uncertain, ex.code(),
                    ex.getMessage(), Duration.ofSeconds(backoffSec));
        } catch (Exception ex) {
            jobs.fail(job.id(), owner, token, false, false, "internal_error",
                    "Job execution failed", Duration.ZERO);
        }
        return true;
    }
}
