package com.advocate.office.domain.casemgmt;

import com.advocate.office.common.ApiException;
import com.advocate.office.common.AuthContext;
import com.advocate.office.common.CurrentUser;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/hearings")
public class HearingController {

    public record RescheduleRequest(@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hearingDate,
                                    String reason) {}

    public record ProceedingsRequest(UUID attendedAdvocateId, String proceedings, String courtDirections,
                                     String outcome, UUID stageId,
                                     @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate nextHearingDate,
                                     UUID nextHearingPurposeId, String documentsRequired,
                                     @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate filingDeadline,
                                     String followUpActions, String remarks) {}

    public record ProceedingsResponse(UUID id, UUID hearingId, String outcome, LocalDate nextHearingDate) {}

    private final HearingService hearingService;
    private final CaseService caseService;
    private final AuthContext authContext;

    public HearingController(HearingService hearingService, CaseService caseService, AuthContext authContext) {
        this.hearingService = hearingService;
        this.caseService = caseService;
        this.authContext = authContext;
    }

    @PostMapping("/{id}/reschedule")
    public ProceedingsResponse reschedule(@PathVariable UUID id, @Valid @RequestBody RescheduleRequest request) {
        CurrentUser cu = authContext.currentUser();
        if (!"ADMIN".equals(cu.role()) && !"ADVOCATE".equals(cu.role())) {
            throw ApiException.forbidden("Only administrators and advocates may reschedule hearings");
        }
        Hearing hearing = hearingService.reschedule(cu.officeId(), cu.role(), id, request.hearingDate(),
                request.reason(), cu.id());
        return new ProceedingsResponse(hearing.getId(), hearing.getId(), hearing.getStatus(),
                hearing.getHearingDate());
    }

    @PostMapping("/{id}/proceedings")
    public ProceedingsResponse proceedings(@PathVariable UUID id,
                                          @Valid @RequestBody ProceedingsRequest request) {
        CurrentUser cu = authContext.currentUser();
        Hearing existing = hearingService.get(cu.officeId(), id);
        caseService.getAccessible(cu, existing.getCaseId());
        HearingProceedings record = hearingService.recordProceedings(cu.officeId(), cu.id(), id,
                new HearingService.ProceedingsCommand(request.attendedAdvocateId(), request.proceedings(),
                        request.courtDirections(), request.outcome(), request.stageId(),
                        request.nextHearingDate(), request.nextHearingPurposeId(), request.documentsRequired(),
                        request.filingDeadline(), request.followUpActions(), request.remarks()));
        return new ProceedingsResponse(record.getId(), record.getHearingId(), record.getOutcome(),
                record.getNextHearingDate());
    }
}
