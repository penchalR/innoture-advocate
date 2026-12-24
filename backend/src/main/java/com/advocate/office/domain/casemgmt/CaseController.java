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
                          LocalDate filingDeadline, Integer versionLock) {}

    public record CreateCaseRequest(String caseNumber, Integer caseYear, String cnrNumber, UUID caseTypeId,
                                    String title, UUID courtId, String courtHall, String judgeName,
                                    UUID clientId, String representingParty, String oppositeParty,
                                    String oppositeAdvocate,
                                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate filingDate,
                                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate registrationDate,
                                    UUID stageId, UUID assignedAdvocateId, String priority, String remarks,
                                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate firstHearingDate,
                                    UUID firstHearingPurposeId, Integer expectedVersionLock) {}

    public record StatusPatchRequest(String status, String remarks) {}

    public record HearingView(UUID id, LocalDate hearingDate, String hearingTime, String purposeName,
                              String courtHall, String causeListNo, String status) {}

    public record ProceedingView(UUID hearingId, String proceedings, String outcome, LocalDate nextHearingDate,
                                 String nextPurposeName, String remarks) {}

    public record TaskView(UUID id, String title, String status, String priority, LocalDate dueDate) {}
    public record DocumentView(UUID id, String fileName, String docType, Long sizeBytes,
                               String extractionStatus, String scanStatus, Integer versionNumber,
                               java.time.LocalDateTime archivedAt, UUID supersededByDocumentId) {}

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
    private final HearingRepository hearings;
    private final AuthContext authContext;
    private final ReferenceService reference;
    private final UserRepository users;
    private final ClientRepository clients;
    private final TaskRepository tasks;
    private final DocumentRepository documents;

    public CaseController(CaseService caseService, HearingService hearingService,
                          HearingProceedingsRepository proceedings, HearingRepository hearings,
                          AuthContext authContext, ReferenceService reference, UserRepository users,
                          ClientRepository clients, TaskRepository tasks, DocumentRepository documents) {
        this.caseService = caseService;
        this.hearingService = hearingService;
        this.proceedings = proceedings;
        this.hearings = hearings;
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
        return new PageResponse<>(rows(cu.officeId(), result.content()),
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
        CaseEntity entity = caseService.getAccessible(cu, id);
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
        List<DocumentView> docViews = documents.findByOfficeIdAndCaseIdAndDeletedAtIsNullOrderByUploadedAtDesc(officeId, id).stream()
                .map(d -> new DocumentView(d.getId(), d.getFileName(), d.getDocType(), d.getSizeBytes(),
                        d.getExtractionStatus(), d.getScanStatus(), d.getVersionNumber(),
                        d.getArchivedAt(), d.getSupersededByDocumentId()))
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
        CurrentUser cu = authContext.currentUser();
        caseService.getAccessible(cu, id);
        return caseService.history(cu.officeId(), id);
    }

    @PostMapping("/{id}/hearings")
    public HearingView schedule(@PathVariable UUID id, @Valid @RequestBody ScheduleHearingRequest request) {
        CurrentUser cu = authContext.currentUser();
        if (!"ADMIN".equals(cu.role()) && !"ADVOCATE".equals(cu.role())) {
            throw ApiException.forbidden("Only administrators and advocates may schedule hearings");
        }
        caseService.getAccessible(cu, id);
        Hearing hearing = hearingService.schedule(cu.officeId(), cu.role(), id,
                new HearingService.ScheduleCommand(request.hearingDate(), request.hearingPurposeId(),
                        request.hearingTime(), request.courtHall(), request.causeListNo()), cu.id());
        return new HearingView(hearing.getId(), hearing.getHearingDate(), hearing.getHearingTime(),
                reference.purposeName(cu.officeId(), hearing.getHearingPurposeId()), hearing.getCourtHall(),
                hearing.getCauseListNo(), hearing.getStatus());
    }

    @GetMapping("/{id}/notes")
    public List<NoteView> notes(@PathVariable UUID id) {
        CurrentUser cu = authContext.currentUser();
        caseService.getAccessible(cu, id);
        return caseService.notes(cu.officeId(), id).stream()
                .map(n -> new NoteView(n.getId(), n.getNote(), n.getCreatedAt())).toList();
    }

    @PostMapping("/{id}/notes")
    public NoteView addNote(@PathVariable UUID id, @Valid @RequestBody NoteRequest request) {
        CurrentUser cu = authContext.currentUser();
        caseService.getAccessible(cu, id);
        CaseNote note = caseService.addNote(cu.officeId(), cu, id, request.note());
        return new NoteView(note.getId(), note.getNote(), note.getCreatedAt());
    }

    private CaseService.CreateCaseCommand command(CreateCaseRequest r) {
        return new CaseService.CreateCaseCommand(r.caseNumber(), r.caseYear(), r.cnrNumber(), r.caseTypeId(),
                r.title(), r.courtId(), r.courtHall(), r.judgeName(), r.clientId(), r.representingParty(),
                r.oppositeParty(), r.oppositeAdvocate(), r.filingDate(), r.registrationDate(), r.stageId(),
                r.assignedAdvocateId(), r.priority(), r.remarks(), r.firstHearingDate(),
                r.firstHearingPurposeId(), r.expectedVersionLock());
    }

    private List<CaseRow> rows(UUID officeId, List<CaseEntity> list) {
        if (list.isEmpty()) {
            return List.of();
        }
        List<UUID> caseIds = list.stream().map(CaseEntity::getId).toList();
        List<UUID> clientIds = list.stream().map(CaseEntity::getClientId)
                .filter(java.util.Objects::nonNull).distinct().toList();
        java.util.Map<UUID, com.advocate.office.domain.client.Client> clientById = new java.util.HashMap<>();
        if (!clientIds.isEmpty()) {
            for (var cl : clients.findByOfficeIdAndIdIn(officeId, clientIds)) {
                clientById.put(cl.getId(), cl);
            }
        }
        List<UUID> advocateIds = list.stream().map(CaseEntity::getAssignedAdvocateId)
                .filter(java.util.Objects::nonNull).distinct().toList();
        java.util.Map<UUID, com.advocate.office.domain.auth.User> advocateById = new java.util.HashMap<>();
        if (!advocateIds.isEmpty()) {
            for (var u : users.findByOfficeIdAndIdIn(officeId, advocateIds)) {
                advocateById.put(u.getId(), u);
            }
        }
        // DEF-014: Batch-load hearings & proceedings for the entire page (2 queries instead of O(N)).
        java.util.Map<UUID, List<Hearing>> hearingsByCase = new java.util.HashMap<>();
        List<Hearing> pageHearings = hearings.findByOfficeIdAndCaseIdInOrderByHearingDateAsc(officeId, caseIds);
        for (Hearing h : pageHearings) {
            hearingsByCase.computeIfAbsent(h.getCaseId(), k -> new ArrayList<>()).add(h);
        }
        java.util.Map<UUID, HearingProceedings> procByHearing = new java.util.HashMap<>();
        if (!pageHearings.isEmpty()) {
            List<UUID> hIds = pageHearings.stream().map(Hearing::getId).toList();
            for (HearingProceedings p : proceedings.findByOfficeIdAndHearingIdInOrderByRecordedAtDesc(officeId, hIds)) {
                procByHearing.put(p.getHearingId(), p);
            }
        }
        // Per-request reference name caches (4 bounded queries instead of 3*N).
        ReferenceService.ReferenceBundle bundle = reference.bundle(officeId);
        java.util.Map<UUID, String> caseTypeNames = new java.util.HashMap<>();
        for (var t : bundle.caseTypes()) { caseTypeNames.put(t.getId(), t.getName()); }
        java.util.Map<UUID, String> courtNames = new java.util.HashMap<>();
        for (var co : bundle.courts()) { courtNames.put(co.getId(), co.getName()); }
        java.util.Map<UUID, String> stageNames = new java.util.HashMap<>();
        for (var st : bundle.stages()) { stageNames.put(st.getId(), st.getName()); }

        LocalDate today = com.advocate.office.common.BusinessClock.today();
        return list.stream().map(c -> {
            var cl = c.getClientId() == null ? null : clientById.get(c.getClientId());
            var adv = c.getAssignedAdvocateId() == null ? null : advocateById.get(c.getAssignedAdvocateId());
            List<Hearing> caseH = hearingsByCase.getOrDefault(c.getId(), List.of());
            LocalDate nextDate = null;
            if (!"DISPOSED".equals(c.getStatus()) && !"CLOSED".equals(c.getStatus())
                    && !Boolean.TRUE.equals(c.getArchived())) {
                for (Hearing h : caseH) {
                    if ("SCHEDULED".equals(h.getStatus()) && !h.getHearingDate().isBefore(today)) {
                        nextDate = h.getHearingDate();
                        break;
                    }
                }
            }
            LocalDate deadline = null;
            for (int i = caseH.size() - 1; i >= 0; i--) {
                HearingProceedings rec = procByHearing.get(caseH.get(i).getId());
                if (rec != null && rec.getFilingDeadline() != null) {
                    deadline = rec.getFilingDeadline();
                    break;
                }
            }
            return new CaseRow(c.getId(), c.getInternalRef(), c.getCaseNumber(), c.getCaseYear(), c.getCnrNo(),
                    c.getCaseTypeId(), c.getCaseTypeId() == null ? null : caseTypeNames.get(c.getCaseTypeId()),
                    c.getTitle(), c.getCourtId(), c.getCourtId() == null ? null : courtNames.get(c.getCourtId()),
                    c.getCourtHall(), c.getJudgeName(),
                    c.getClientId(), cl == null ? null : cl.getFullName(), cl == null ? null : cl.getMobile(),
                    c.getRepresentingParty(), c.getOppositeParty(), c.getOppositeAdvocate(),
                    c.getFilingDate(), c.getRegistrationDate(), c.getStageId(),
                    c.getStageId() == null ? null : stageNames.get(c.getStageId()), c.getAssignedAdvocateId(),
                    adv == null ? null : adv.getFullName(), c.getPriority(), c.getRemarks(),
                    c.getStatus(), nextDate, c.getPreviousHearingDate(),
                    deadline, c.getVersionLock());
        }).toList();
    }

    private CaseRow row(UUID officeId, CaseEntity c) {
        return rows(officeId, List.of(c)).get(0);
    }
}
