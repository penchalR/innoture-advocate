package com.advocate.office.domain.ai;

import com.advocate.office.common.AuthContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ai/jobs")
public class AiJobController {

    public record SubmitRequest(
            UUID caseId,
            @NotBlank String operationType,
            @Size(max = 120) String idempotencyKey,
            @Size(max = 40) String promptVersion,
            Integer maxAttempts,
            List<UUID> documentIds,
            String docType,
            String summaryType,
            String language,
            UUID templateId,
            @Size(max = 1500) String instructions) {}

    /**
     * Sanitized public API view (DEF-024): omits internal worker fencing fields
     * (leaseToken, leaseOwner) and raw prompt/instruction payloads.
     */
    public record AiJobPublicView(
            UUID id, UUID caseId, String operationType, String status,
            int attemptCount, int maxAttempts,
            String provider, String model,
            String errorCode, String errorMessage,
            String resultType, String resultRef,
            boolean executionUncertain,
            OffsetDateTime nextRetryAt,
            OffsetDateTime createdAt, OffsetDateTime updatedAt, OffsetDateTime completedAt) {

        static AiJobPublicView from(AiJobService.AiJobView v) {
            return new AiJobPublicView(
                    v.id(), v.caseId(), v.operationType(), v.status(),
                    v.attemptCount(), v.maxAttempts(),
                    v.provider(), v.model(),
                    v.errorCode(), v.errorMessage(),
                    v.resultType(), v.resultRef(),
                    v.executionUncertain(),
                    v.nextRetryAt(),
                    v.createdAt(), v.updatedAt(), v.completedAt());
        }
    }

    private final AiJobService service;
    private final AuthContext authContext;

    public AiJobController(AiJobService service, AuthContext authContext) {
        this.service = service;
        this.authContext = authContext;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    @PreAuthorize("hasAnyRole('ADMIN', 'ADVOCATE')")
    public AiJobPublicView submit(
            @Valid @RequestBody SubmitRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String headerKey) {
        String key = (request.idempotencyKey() != null && !request.idempotencyKey().isBlank())
                ? request.idempotencyKey()
                : headerKey;
        AiJobService.AiJobPayload payload = new AiJobService.AiJobPayload(
                request.documentIds(), request.docType(), request.summaryType(),
                request.language(), request.templateId(), request.instructions());
        return AiJobPublicView.from(service.submit(authContext.currentUser(),
                new AiJobService.SubmitJobCommand(
                        request.caseId(), request.operationType(), key, request.promptVersion(),
                        null, null, request.maxAttempts(), payload)));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ADVOCATE')")
    public List<AiJobPublicView> list(@RequestParam(required = false) UUID caseId) {
        return service.list(authContext.currentUser(), caseId).stream()
                .map(AiJobPublicView::from).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ADVOCATE')")
    public AiJobPublicView get(@PathVariable UUID id) {
        return AiJobPublicView.from(service.get(authContext.currentUser(), id));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN', 'ADVOCATE')")
    public AiJobPublicView cancel(@PathVariable UUID id) {
        return AiJobPublicView.from(service.cancel(authContext.currentUser(), id));
    }
}
