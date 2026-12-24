package com.advocate.office.domain.casemgmt;

import com.advocate.office.common.ApiException;
import com.advocate.office.common.BusinessClock;
import com.advocate.office.domain.audit.AuditService;
import com.advocate.office.domain.auth.UserRepository;
import com.advocate.office.domain.reference.ReferenceService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HearingService {

    private static final Set<String> OUTCOMES = Set.of("ADJOURNED", "EVIDENCE_RECORDED", "ARGUMENTS_HEARD",
            "NOTICE_ISSUED", "COUNTER_TO_BE_FILED", "ORDERS_RESERVED", "JUDGMENT_PRONOUNCED", "DISPOSED",
            "NEXT_DATE_AWAITED", "NOT_CONDUCTED");

    private final CaseRepository cases;
    private final HearingRepository hearings;
    private final HearingProceedingsRepository proceedings;
    private final UserRepository users;
    private final ReferenceService reference;
    private final AuditService audit;

    public HearingService(CaseRepository cases, HearingRepository hearings,
                          HearingProceedingsRepository proceedings, UserRepository users,
                          ReferenceService reference, AuditService audit) {
        this.cases = cases;
        this.hearings = hearings;
        this.proceedings = proceedings;
        this.users = users;
        this.reference = reference;
        this.audit = audit;
    }

    public Hearing get(UUID officeId, UUID hearingId) {
        return hearings.findByOfficeIdAndId(officeId, hearingId)
                .orElseThrow(() -> ApiException.notFound("Hearing not found"));
    }

    public record ScheduleCommand(LocalDate hearingDate, UUID purposeId, String hearingTime, String courtHall,
                                  String causeListNo) {}

    @Transactional
    public Hearing schedule(UUID officeId, String role, UUID caseId, ScheduleCommand command, UUID actorId) {
        CaseEntity entity = cases.findByOfficeIdAndId(officeId, caseId)
                .orElseThrow(() -> ApiException.notFound("Case not found"));
        return scheduleInternal(entity, command.hearingDate(), command.purposeId(), command.hearingTime(),
                command.courtHall(), command.causeListNo(), actorId);
    }

    /** Used by case creation; assumes the caller already validated case-level rules. */
    @Transactional
    public Hearing scheduleInternal(CaseEntity entity, LocalDate date, UUID purposeId, String time,
                                    String courtHall, String causeListNo, UUID actorId) {
        if (date == null) {
            throw ApiException.badRequest("hearingDate is required");
        }
        if (purposeId != null) {
            reference.purpose(entity.getOfficeId(), purposeId);
        }
        if ("DISPOSED".equals(entity.getStatus()) || "CLOSED".equals(entity.getStatus()) || entity.getArchived()) {
            throw ApiException.conflict("Hearings cannot be scheduled for a disposed or closed case");
        }
        if (hearings.existsByCaseIdAndHearingDateAndStatusNot(entity.getId(), date, "CANCELLED")) {
            throw ApiException.conflict("A hearing is already scheduled for this case on " + date);
        }
        Hearing hearing = new Hearing();
        hearing.setId(UUID.randomUUID());
        hearing.setOfficeId(entity.getOfficeId());
        hearing.setCaseId(entity.getId());
        hearing.setHearingDate(date);
        hearing.setHearingTime(time);
        hearing.setHearingPurposeId(purposeId);
        hearing.setCourtHall(courtHall == null ? entity.getCourtHall() : courtHall);
        hearing.setCauseListNo(causeListNo);
        hearing.setStatus("SCHEDULED");
        hearing.setCreatedBy(actorId);
        hearing.setCreatedAt(LocalDateTime.now());
        Hearing saved = hearings.save(hearing);
        refreshNextHearingDate(entity, actorId);
        audit.record(entity.getOfficeId(), "hearing", saved.getId().toString(), "schedule", actorId,
                Map.of("caseId", entity.getId().toString(), "hearingDate", date.toString()));
        return saved;
    }

    @Transactional
    public Hearing reschedule(UUID officeId, String role, UUID hearingId, LocalDate newDate, String reason,
                              UUID actorId) {
        Hearing hearing = get(officeId, hearingId);
        if (!"SCHEDULED".equals(hearing.getStatus())) {
            throw ApiException.conflict("Only scheduled hearings can be rescheduled");
        }
        if (newDate == null) {
            throw ApiException.badRequest("hearingDate is required");
        }
        CaseEntity entity = cases.findByOfficeIdAndId(officeId, hearing.getCaseId())
                .orElseThrow(() -> ApiException.notFound("Case not found"));
        if ("ADVOCATE".equals(role) && !actorId.equals(entity.getAssignedAdvocateId())) {
            throw ApiException.forbidden("Advocates may reschedule hearings only for assigned cases");
        }
        boolean collision = hearings.findByOfficeIdAndCaseIdOrderByHearingDateAsc(officeId, entity.getId())
                .stream()
                .anyMatch(h -> !h.getId().equals(hearing.getId())
                        && newDate.equals(h.getHearingDate())
                        && !"CANCELLED".equals(h.getStatus()));
        if (collision) {
            throw ApiException.conflict("A hearing is already scheduled for this case on " + newDate);
        }
        LocalDate oldDate = hearing.getHearingDate();
        hearing.setHearingDate(newDate);
        hearings.save(hearing);
        refreshNextHearingDate(entity, actorId);
        audit.record(officeId, "hearing", hearing.getId().toString(), "reschedule", actorId,
                Map.of("from", oldDate.toString(), "to", newDate.toString(),
                        "reason", reason == null ? "" : reason));
        return hearing;
    }

    public record ProceedingsCommand(UUID attendedAdvocateId, String proceedings, String courtDirections,
                                     String outcome, UUID stageId, LocalDate nextHearingDate,
                                     UUID nextHearingPurposeId, String documentsRequired,
                                     LocalDate filingDeadline, String followUpActions, String remarks) {}

    /**
     * Single transaction covering every docs/01-mvp-scope.md business rule:
     * append-only proceedings, hearing status transition, case stage/status update,
     * creation of exactly one future hearing for the next date, and
     * cases.previous/next hearing date maintenance.
     */
    @Transactional
    public HearingProceedings recordProceedings(UUID officeId, UUID actorId, UUID hearingId,
                                                ProceedingsCommand command) {
        Hearing hearing = get(officeId, hearingId);
        CaseEntity entity = cases.findByOfficeIdAndId(officeId, hearing.getCaseId())
                .orElseThrow(() -> ApiException.notFound("Case not found"));
        if (proceedings.existsByHearingId(hearing.getId())) {
            throw ApiException.conflict("Proceedings already recorded for this hearing");
        }
        if (command.outcome() == null || !OUTCOMES.contains(command.outcome())) {
            throw ApiException.badRequest("outcome must be a valid hearing outcome");
        }
        if (command.proceedings() == null || command.proceedings().isBlank()) {
            throw ApiException.badRequest("proceedings is required");
        }
        if (command.stageId() != null) {
            reference.stage(officeId, command.stageId());
        }
        if (command.nextHearingPurposeId() != null) {
            reference.purpose(officeId, command.nextHearingPurposeId());
        }
        if (command.attendedAdvocateId() != null) {
            users.findByOfficeIdAndId(officeId, command.attendedAdvocateId())
                    .orElseThrow(() -> ApiException.badRequest("Unknown attended advocate"));
        }

        HearingProceedings record = new HearingProceedings();
        record.setId(UUID.randomUUID());
        record.setHearingId(hearing.getId());
        record.setOfficeId(officeId);
        record.setAttendedAdvocateId(command.attendedAdvocateId());
        record.setProceedings(command.proceedings());
        record.setCourtDirections(command.courtDirections());
        record.setOutcome(command.outcome());
        record.setStageId(command.stageId());
        record.setNextHearingDate(command.nextHearingDate());
        record.setNextPurposeId(command.nextHearingPurposeId());
        record.setDocumentsRequired(command.documentsRequired());
        record.setFilingDeadline(command.filingDeadline());
        record.setFollowUpActions(command.followUpActions());
        record.setRemarks(command.remarks());
        record.setRecordedBy(actorId);
        record.setRecordedAt(LocalDateTime.now());
        HearingProceedings saved = proceedings.save(record);

        hearing.setStatus("NOT_CONDUCTED".equals(command.outcome()) ? "NOT_CONDUCTED" : "COMPLETED");
        hearings.save(hearing);

        entity.setPreviousHearingDate(hearing.getHearingDate());
        if (command.stageId() != null) {
            entity.setStageId(command.stageId());
        }
        if ("DISPOSED".equals(command.outcome()) || "JUDGMENT_PRONOUNCED".equals(command.outcome())) {
            entity.setStatus("DISPOSED");
            entity.setNextHearingDate(null);
        } else if (command.nextHearingDate() != null) {
            if ("DISPOSED".equals(entity.getStatus()) || "CLOSED".equals(entity.getStatus())
                    || Boolean.TRUE.equals(entity.getArchived())) {
                throw ApiException.conflict("Hearings cannot be scheduled for a disposed or closed case");
            }
            boolean alreadyScheduled = hearings.existsByCaseIdAndHearingDateAndStatusNot(
                    entity.getId(), command.nextHearingDate(), "CANCELLED");
            if (!alreadyScheduled) {
                Hearing next = new Hearing();
                next.setId(UUID.randomUUID());
                next.setOfficeId(officeId);
                next.setCaseId(entity.getId());
                next.setHearingDate(command.nextHearingDate());
                next.setHearingPurposeId(command.nextHearingPurposeId());
                next.setCourtHall(hearing.getCourtHall());
                next.setStatus("SCHEDULED");
                next.setCreatedBy(actorId);
                next.setCreatedAt(LocalDateTime.now());
                hearings.save(next);
            }
            refreshNextHearingDate(entity, actorId);
        } else {
            refreshNextHearingDate(entity, actorId);
        }
        entity.setUpdatedBy(actorId);
        entity.setUpdatedAt(LocalDateTime.now());
        cases.save(entity);

        Map<String, Object> details = new HashMap<>();
        details.put("caseId", entity.getId().toString());
        details.put("hearingDate", hearing.getHearingDate().toString());
        details.put("outcome", command.outcome());
        if (command.nextHearingDate() != null) {
            details.put("nextHearingDate", command.nextHearingDate().toString());
        }
        audit.record(officeId, "hearing_proceedings", saved.getId().toString(), "record", actorId, details);
        return saved;
    }

    public void refreshNextHearingDate(CaseEntity entity, UUID actorId) {
        if ("DISPOSED".equals(entity.getStatus()) || "CLOSED".equals(entity.getStatus())
                || Boolean.TRUE.equals(entity.getArchived())) {
            entity.setNextHearingDate(null);
        } else {
            LocalDate today = BusinessClock.today();
            entity.setNextHearingDate(
                    hearings.findFirstByOfficeIdAndCaseIdAndStatusAndHearingDateGreaterThanEqualOrderByHearingDateAsc(
                                    entity.getOfficeId(), entity.getId(), "SCHEDULED", today)
                            .map(Hearing::getHearingDate)
                            .orElse(null));
        }
        entity.setUpdatedBy(actorId);
        entity.setUpdatedAt(LocalDateTime.now());
        cases.save(entity);
    }
}
