package com.advocate.office.domain.casemgmt;

import com.advocate.office.common.AuthContext;
import com.advocate.office.common.ApiException;
import com.advocate.office.common.CurrentUser;
import com.advocate.office.common.PageResponse;
import com.advocate.office.domain.auth.UserRepository;
import com.advocate.office.domain.client.ClientRepository;
import com.advocate.office.domain.document.DocumentRepository;
import com.advocate.office.domain.reference.ReferenceService;
import com.advocate.office.domain.task.TaskRepository;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/cases")
public class CaseController {

    public record CaseRow(UUID id, String internalRef, String caseNumber, Integer caseYear, String cnrNumber,
                          UUID caseTypeId, String caseTypeName, String title, UUID courtId, String courtName,
                          String courtHall, String judgeName, UUID clientId, String clientName, String clientMobile,
                          String representingParty, String oppositeParty, String oppositeAdvocate,
                          LocalDate filingDate, LocalDate registrationDate, UUID stageId, String stageName,
                          UUID assignedAdvocateId, String assignedAdvocate, String priority, String remarks,
                          String status, LocalDate nextHearingDate, LocalDate previousHearingDate,
                          LocalDate filingDeadline) {}

    public record CreateCaseRequest(String caseNumber, Integer caseYear, String cnrNumber, UUID caseTypeId,
                                    String title, UUID courtId, String courtHall, String judgeName,
                                    UUID clientId, String representingParty, String oppositeParty,
                                    String oppositeAdvocate,
                                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate filingDate,
                                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate registrationDate,
                                    UUID stageId, UUID assignedAdvocateId, String priority, String remarks,
                                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate firstHearingDate,
                                    UUID firstHearingPurposeId) {}

    public record StatusPatchRequest(String status, String remarks) {}

    public record HearingView(UUID id, LocalDate hearingDate, String hearingTime, String purposeName,
                              String courtHall, String causeListNo, String status) {}

    public record ProceedingView(UUID hearingId, String proceedings, String outcome, LocalDate nextHearingDate,
                                 String nextPurposeName, String remarks) {}

    public record TaskView(UUID id, String title, String status, String priority, LocalDate dueDate) {}
    public record DocumentView(UUID id, String fileName, String docType, Long sizeBytes) {}

    public record CaseDetail(CaseRow self, List<HearingView> hearings, ProceedingView latestProceedings,
                             List<TaskView> tasks, List<DocumentView> documents) {}

    public record ScheduleHearingRequest(@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hearingDate,
                                         UUID hearingPurposeId, String hearingTime, String courtHall,
                                         String causeListNo) {}

    public record NoteRequest(String note) {}
    public record NoteView(UUID id, String note, java.time.LocalDateTime createdAt) {}

    private final CaseService caseService;
    private final HearingService hearingService;
    private final HearingProceedingsRepository proceedings;
    private final AuthContext authContext;
    private final ReferenceService reference;
    private final UserRepository users;
    private final ClientRepository clients;
    private final TaskRepository tasks;
    private final DocumentRepository documents;

    public CaseController(CaseService caseService, HearingService hearingService,
                          HearingProceedingsRepository proceedings, AuthContext authContext,
                          ReferenceService reference, UserRepository users, ClientRepository clients,
                          TaskRepository tasks, DocumentRepository documents) {
        this.caseService = caseService;
        this.hearingService = hearingService;
        this.proceedings = proceedings;
        this.authContext = authContext;
        this.reference = reference;
        this.users = users;
        this.clients = clients;
        this.tasks = tasks;
        this.documents = documents;
    }

    @GetMapping
    public PageResponse<CaseRow> list(@RequestParam(required = false) String q,
                                      @RequestParam(required = false) String status,
                                      @RequestParam(required = false) UUID courtId,
                                      @RequestParam(required = false) UUID caseTypeId,
                                      @RequestParam(required = false) UUID advocateId,
                                      @RequestParam(required = false) UUID stageId,
                                      @RequestParam(required = false) String priority,
                                      @RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "20") int size) {
        CurrentUser cu = authContext.currentUser();
        PageResponse<CaseEntity> result = caseService.search(cu.officeId(),
                new CaseService.CaseFilters(q, status, courtId, caseTypeId, advocateId, stageId, priority, page, size));
        return new PageResponse<>(result.content().stream().map(c -> row(cu.officeId(), c)).toList(),
                result.page(), result.size(), result.totalElements());
    }

    @PostMapping
    public CaseRow create(@Valid @RequestBody CreateCaseRequest request) {
        CurrentUser cu = authContext.currentUser();
        return row(cu.officeId(), caseService.create(cu.officeId(), cu, command(request)));
    }

    @GetMapping("/{id}")
    public CaseDetail detail(@PathVariable UUID id) {
        CurrentUser cu = authContext.currentUser();
        UUID officeId = cu.officeId();
        CaseEntity entity = caseService.get(officeId, id);
        List<Hearing> hearings = caseService.caseHearings(officeId, id);

        List<HearingView> hearingViews = new ArrayList<>();
        Hearing latestWithRecord = null;
        for (Hearing hearing : hearings) {
            hearingViews.add(new HearingView(hearing.getId(), hearing.getHearingDate(), hearing.getHearingTime(),
                    reference.purposeName(officeId, hearing.getHearingPurposeId()), hearing.getCourtHall(),
                    hearing.getCauseListNo(), hearing.getStatus()));
            if (proceedings.existsByHearingId(hearing.getId())) {
                latestWithRecord = hearing;
            }
        }
        ProceedingView latestProceedings = null;
        if (latestWithRecord != null) {
            HearingProceedings record = proceedings.findByHearingId(latestWithRecord.getId()).orElse(null);
            if (record != null) {
                latestProceedings = new ProceedingView(record.getHearingId(), record.getProceedings(),
                        record.getOutcome(), record.getNextHearingDate(),
                        reference.purposeName(officeId, record.getNextPurposeId()), record.getRemarks());
            }
        }
        List<TaskView> taskViews = tasks.findByOfficeIdAndCaseIdOrderByDueDateAsc(officeId, id).stream()
                .map(t -> new TaskView(t.getId(), t.getTitle(), t.getStatus(), t.getPriority(), t.getDueDate()))
                .toList();
        List<DocumentView> docViews = documents.findByOfficeIdAndCaseIdOrderByUploadedAtDesc(officeId, id).stream()
                .map(d -> new DocumentView(d.getId(), d.getFileName(), d.getDocType(), d.getSizeBytes()))
                .toList();
        return new CaseDetail(row(officeId, entity), hearingViews, latestProceedings, taskViews, docViews);
    }

    @PutMapping("/{id}")
    public CaseRow update(@PathVariable UUID id, @Valid @RequestBody CreateCaseRequest request) {
        CurrentUser cu = authContext.currentUser();
        return row(cu.officeId(), caseService.update(cu.officeId(), cu, id, command(request)));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public CaseRow patchStatus(@PathVariable UUID id, @RequestBody StatusPatchRequest request) {
        CurrentUser cu = authContext.currentUser();
        return row(cu.officeId(), caseService.changeStatus(cu.officeId(), cu, id, request.status(),
                request.remarks()));
    }

    @GetMapping("/{id}/history")
    public List<CaseService.HistoryRow> history(@PathVariable UUID id) {
        return caseService.history(authContext.currentUser().officeId(), id);
    }

    @PostMapping("/{id}/hearings")
    public HearingView schedule(@PathVariable UUID id, @Valid @RequestBody ScheduleHearingRequest request) {
        CurrentUser cu = authContext.currentUser();
        if (!"ADMIN".equals(cu.role()) && !"ADVOCATE".equals(cu.role())) {
            throw ApiException.forbidden("Only administrators and advocates may schedule hearings");
        }
        Hearing hearing = hearingService.schedule(cu.officeId(), cu.role(), id,
                new HearingService.ScheduleCommand(request.hearingDate(), request.hearingPurposeId(),
                        request.hearingTime(), request.courtHall(), request.causeListNo()), cu.id());
        return new HearingView(hearing.getId(), hearing.getHearingDate(), hearing.getHearingTime(),
                reference.purposeName(cu.officeId(), hearing.getHearingPurposeId()), hearing.getCourtHall(),
                hearing.getCauseListNo(), hearing.getStatus());
    }

    @GetMapping("/{id}/notes")
    public List<NoteView> notes(@PathVariable UUID id) {
        return caseService.notes(authContext.currentUser().officeId(), id).stream()
                .map(n -> new NoteView(n.getId(), n.getNote(), n.getCreatedAt())).toList();
    }

    @PostMapping("/{id}/notes")
    public NoteView addNote(@PathVariable UUID id, @Valid @RequestBody NoteRequest request) {
        CurrentUser cu = authContext.currentUser();
        CaseNote note = caseService.addNote(cu.officeId(), cu, id, request.note());
        return new NoteView(note.getId(), note.getNote(), note.getCreatedAt());
    }

    private CaseService.CreateCaseCommand command(CreateCaseRequest r) {
        return new CaseService.CreateCaseCommand(r.caseNumber(), r.caseYear(), r.cnrNumber(), r.caseTypeId(),
                r.title(), r.courtId(), r.courtHall(), r.judgeName(), r.clientId(), r.representingParty(),
                r.oppositeParty(), r.oppositeAdvocate(), r.filingDate(), r.registrationDate(), r.stageId(),
                r.assignedAdvocateId(), r.priority(), r.remarks(), r.firstHearingDate(),
                r.firstHearingPurposeId());
    }

    private CaseRow row(UUID officeId, CaseEntity c) {
        return new CaseRow(c.getId(), c.getInternalRef(), c.getCaseNumber(), c.getCaseYear(), c.getCnrNo(),
                c.getCaseTypeId(), reference.caseTypeName(officeId, c.getCaseTypeId()), c.getTitle(),
                c.getCourtId(), reference.courtName(officeId, c.getCourtId()), c.getCourtHall(), c.getJudgeName(),
                c.getClientId(), clientName(officeId, c.getClientId()), clientMobile(officeId, c.getClientId()),
                c.getRepresentingParty(), c.getOppositeParty(), c.getOppositeAdvocate(),
                c.getFilingDate(), c.getRegistrationDate(), c.getStageId(),
                reference.stageName(officeId, c.getStageId()), c.getAssignedAdvocateId(),
                advocateName(officeId, c.getAssignedAdvocateId()), c.getPriority(), c.getRemarks(),
                c.getStatus(), c.getNextHearingDate(), c.getPreviousHearingDate(),
                filingDeadline(officeId, c.getId()));
    }
    private String clientMobile(UUID officeId, UUID clientId) {
        if (clientId == null) {
            return null;
        }
        return clients.findByOfficeIdAndId(officeId, clientId).map(c -> c.getMobile()).orElse(null);
    }
    /** Most recent filing deadline recorded on any hearing proceedings for the case. */
    private LocalDate filingDeadline(UUID officeId, UUID caseId) {
        List<Hearing> hearings = caseService.caseHearings(officeId, caseId);
        for (int i = hearings.size() - 1; i >= 0; i--) {
            HearingProceedings record = proceedings.findByHearingId(hearings.get(i).getId()).orElse(null);
            if (record != null && record.getFilingDeadline() != null) {
                return record.getFilingDeadline();
            }
        }
        return null;
    }

    private String clientName(UUID officeId, UUID clientId) {
        if (clientId == null) {
            return null;
        }
        return clients.findByOfficeIdAndId(officeId, clientId).map(c -> c.getFullName()).orElse(null);
    }

    private String advocateName(UUID officeId, UUID userId) {
        if (userId == null) {
            return null;
        }
        return users.findByOfficeIdAndId(officeId, userId).map(u -> u.getFullName()).orElse(null);
    }
}
