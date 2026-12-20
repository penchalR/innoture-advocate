package com.advocate.office.domain.casemgmt;

import com.advocate.office.common.ApiException;
import com.advocate.office.common.AuthContext;
import com.advocate.office.common.CurrentUser;
import com.advocate.office.common.PageResponse;
import com.advocate.office.domain.audit.AuditService;
import com.advocate.office.domain.auth.UserRepository;
import com.advocate.office.domain.client.ClientRepository;
import com.advocate.office.domain.client.Client;
import com.advocate.office.domain.reference.ReferenceService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CaseService {

    private static final Set<String> STATUSES = Set.of("ACTIVE", "STAYED", "RESERVED", "DISPOSED", "CLOSED");
    private static final Set<String> PRIORITIES = Set.of("NORMAL", "HIGH", "URGENT");

    private final CaseRepository cases;
    private final HearingRepository hearings;
    private final HearingProceedingsRepository proceedings;
    private final CaseNoteRepository notes;
    private final ClientRepository clients;
    private final UserRepository users;
    private final ReferenceService reference;
    private final AuditService audit;
    private final HearingService hearingService;
    private final AuthContext authContext;

    public CaseService(CaseRepository cases, HearingRepository hearings,
                       HearingProceedingsRepository proceedings, CaseNoteRepository notes,
                       ClientRepository clients, UserRepository users, ReferenceService reference,
                       AuditService audit, HearingService hearingService, AuthContext authContext) {
        this.cases = cases;
        this.hearings = hearings;
        this.proceedings = proceedings;
        this.notes = notes;
        this.clients = clients;
        this.users = users;
        this.reference = reference;
        this.audit = audit;
        this.hearingService = hearingService;
        this.authContext = authContext;
    }

    public record CaseFilters(String q, String status, UUID courtId, UUID caseTypeId, UUID advocateId,
                              UUID stageId, String priority, int page, int size) {}

    public PageResponse<CaseEntity> search(UUID officeId, CaseFilters filters) {
        CurrentUser cu = authContext.currentUser();
        List<UUID> clientIds = List.of(new UUID(0L, 0L));
        String pattern = null;
        if (filters.q() != null && !filters.q().isBlank()) {
            String needle = filters.q().trim().toLowerCase();
            pattern = "%" + needle + "%";
            List<UUID> matched = clients.search(officeId, pattern, PageRequest.of(0, 100)).getContent()
                    .stream().map(Client::getId).toList();
            List<UUID> ids = new ArrayList<>(matched);
            ids.add(new UUID(0L, 0L));
            clientIds = ids;
        }
        UUID advocateId = filters.advocateId();
        if ("ADVOCATE".equals(cu.role())) {
            // Advocates see only cases assigned to them (docs/02-architecture.md role matrix).
            advocateId = cu.id();
        }
        Page<CaseEntity> page = cases.search(officeId, pattern, clientIds,
                blank(filters.status()), filters.courtId(), filters.caseTypeId(), advocateId,
                filters.stageId(), blank(filters.priority()),
                PageRequest.of(filters.page(), filters.size()));
        return PageResponse.of(page);
    }

    public CaseEntity get(UUID officeId, UUID caseId) {
        return cases.findByOfficeIdAndId(officeId, caseId)
                .orElseThrow(() -> ApiException.notFound("Case not found"));
    }

    public record CreateCaseCommand(String caseNumber, Integer caseYear, String cnrNo, UUID caseTypeId,
                                    String title, UUID courtId, String courtHall, String judgeName,
                                    UUID clientId, String representingParty, String oppositeParty,
                                    String oppositeAdvocate, LocalDate filingDate, LocalDate registrationDate,
                                    UUID stageId, UUID assignedAdvocateId, String priority, String remarks,
                                    LocalDate firstHearingDate, UUID firstHearingPurposeId) {}

    @Transactional
    public CaseEntity create(UUID officeId, CurrentUser actor, CreateCaseCommand command) {
        if (command.caseNumber() == null || command.caseNumber().isBlank()
                || command.title() == null || command.title().isBlank()) {
            throw ApiException.badRequest("caseNumber and title are required");
        }
        if (command.priority() != null && !PRIORITIES.contains(command.priority())) {
            throw ApiException.badRequest("priority must be NORMAL, HIGH or URGENT");
        }
        if (command.caseTypeId() != null) {
            reference.caseType(officeId, command.caseTypeId());
        }
        if (command.courtId() != null) {
            reference.court(officeId, command.courtId());
        }
        if (command.stageId() != null) {
            reference.stage(officeId, command.stageId());
        }
        if (command.clientId() != null) {
            clients.findByOfficeIdAndId(officeId, command.clientId())
                    .orElseThrow(() -> ApiException.badRequest("Unknown client"));
        }
        if (command.assignedAdvocateId() != null) {
            users.findByOfficeIdAndId(officeId, command.assignedAdvocateId())
                    .orElseThrow(() -> ApiException.badRequest("Unknown advocate"));
        }
        CaseEntity entity = new CaseEntity();
        entity.setId(UUID.randomUUID());
        entity.setOfficeId(officeId);
        entity.setInternalRef(nextInternalRef(officeId, command.caseYear()));
        entity.setCaseNumber(command.caseNumber().trim());
        entity.setCaseYear(command.caseYear());
        entity.setCnrNo(command.cnrNo());
        entity.setCaseTypeId(command.caseTypeId());
        entity.setTitle(command.title().trim());
        entity.setCourtId(command.courtId());
        entity.setCourtHall(command.courtHall());
        entity.setJudgeName(command.judgeName());
        entity.setClientId(command.clientId());
        entity.setRepresentingParty(command.representingParty());
        entity.setOppositeParty(command.oppositeParty());
        entity.setOppositeAdvocate(command.oppositeAdvocate());
        entity.setFilingDate(command.filingDate());
        entity.setRegistrationDate(command.registrationDate());
        entity.setStageId(command.stageId());
        entity.setAssignedAdvocateId(command.assignedAdvocateId());
        entity.setPriority(command.priority() == null ? "NORMAL" : command.priority());
        entity.setRemarks(command.remarks());
        entity.setStatus("ACTIVE");
        entity.setArchived(false);
        entity.setCreatedBy(actor.id());
        entity.setUpdatedBy(actor.id());
        LocalDateTime now = LocalDateTime.now();
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        CaseEntity saved = cases.save(entity);
        if (command.firstHearingDate() != null) {
            hearingService.scheduleInternal(saved, command.firstHearingDate(), command.firstHearingPurposeId(),
                    null, null, null, actor.id());
            saved.setNextHearingDate(command.firstHearingDate());
            saved = cases.save(saved);
        }
        audit.record(officeId, "case", saved.getId().toString(), "create", actor.id(),
                java.util.Map.of("internalRef", saved.getInternalRef(),
                        "caseNumber", saved.getCaseNumber()));
        return saved;
    }

    @Transactional
    public CaseEntity update(UUID officeId, CurrentUser actor, UUID caseId, CreateCaseCommand patch) {
        CaseEntity entity = get(officeId, caseId);
        if ("ADVOCATE".equals(actor.role()) && !actor.id().equals(entity.getAssignedAdvocateId())) {
            throw ApiException.forbidden("Advocates may edit only cases assigned to them");
        }
        boolean assistantOnly = "ASSISTANT".equals(actor.role());
        applyPatch(entity, officeId, patch, assistantOnly);
        entity.setUpdatedBy(actor.id());
        entity.setUpdatedAt(LocalDateTime.now());
        CaseEntity saved = cases.save(entity);
        audit.record(officeId, "case", saved.getId().toString(), "update", actor.id(),
                java.util.Map.of("internalRef", saved.getInternalRef()));
        return saved;
    }

    private void applyPatch(CaseEntity entity, UUID officeId, CreateCaseCommand patch, boolean assistantOnly) {
        if (!assistantOnly) {
            if (patch.caseNumber() != null && !patch.caseNumber().isBlank()) {
                entity.setCaseNumber(patch.caseNumber().trim());
            }
            if (patch.caseYear() != null) {
                entity.setCaseYear(patch.caseYear());
            }
            if (patch.cnrNo() != null) {
                entity.setCnrNo(patch.cnrNo());
            }
            if (patch.caseTypeId() != null) {
                reference.caseType(officeId, patch.caseTypeId());
                entity.setCaseTypeId(patch.caseTypeId());
            }
            if (patch.title() != null && !patch.title().isBlank()) {
                entity.setTitle(patch.title().trim());
            }
            if (patch.courtId() != null) {
                reference.court(officeId, patch.courtId());
                entity.setCourtId(patch.courtId());
            }
            if (patch.clientId() != null) {
                clients.findByOfficeIdAndId(officeId, patch.clientId())
                        .orElseThrow(() -> ApiException.badRequest("Unknown client"));
                entity.setClientId(patch.clientId());
            }
            if (patch.stageId() != null) {
                reference.stage(officeId, patch.stageId());
                entity.setStageId(patch.stageId());
            }
            if (patch.assignedAdvocateId() != null) {
                users.findByOfficeIdAndId(officeId, patch.assignedAdvocateId())
                        .orElseThrow(() -> ApiException.badRequest("Unknown advocate"));
                entity.setAssignedAdvocateId(patch.assignedAdvocateId());
            }
        }
        // Assistant-permitted fields and common editable fields.
        if (patch.courtHall() != null) {
            entity.setCourtHall(patch.courtHall());
        }
        if (patch.judgeName() != null) {
            entity.setJudgeName(patch.judgeName());
        }
        if (patch.representingParty() != null) {
            entity.setRepresentingParty(patch.representingParty());
        }
        if (patch.oppositeParty() != null) {
            entity.setOppositeParty(patch.oppositeParty());
        }
        if (patch.oppositeAdvocate() != null) {
            entity.setOppositeAdvocate(patch.oppositeAdvocate());
        }
        if (patch.filingDate() != null) {
            entity.setFilingDate(patch.filingDate());
        }
        if (patch.registrationDate() != null) {
            entity.setRegistrationDate(patch.registrationDate());
        }
        if (patch.priority() != null) {
            if (!PRIORITIES.contains(patch.priority())) {
                throw ApiException.badRequest("priority must be NORMAL, HIGH or URGENT");
            }
            entity.setPriority(patch.priority());
        }
        if (patch.remarks() != null) {
            entity.setRemarks(patch.remarks());
        }
    }

    @Transactional
    public CaseEntity changeStatus(UUID officeId, CurrentUser actor, UUID caseId, String status, String remarks) {
        if (!STATUSES.contains(status)) {
            throw ApiException.badRequest("status must be one of ACTIVE, STAYED, RESERVED, DISPOSED, CLOSED");
        }
        CaseEntity entity = get(officeId, caseId);
        boolean reopen = "DISPOSED".equals(entity.getStatus()) || "CLOSED".equals(entity.getStatus());
        if (reopen && !"ACTIVE".equals(status)) {
            throw ApiException.badRequest("A disposed/closed case may only be reopened as ACTIVE");
        }
        if (!reopen && "ACTIVE".equals(status) && "DISPOSED".equals(status)) {
            throw ApiException.conflict("Case is not disposed");
        }
        entity.setStatus(status);
        entity.setArchived("CLOSED".equals(status));
        if ("DISPOSED".equals(status) || "CLOSED".equals(status)) {
            entity.setNextHearingDate(null);
        }
        entity.setRemarks(remarks == null ? entity.getRemarks() : remarks);
        entity.setUpdatedBy(actor.id());
        entity.setUpdatedAt(LocalDateTime.now());
        CaseEntity saved = cases.save(entity);
        audit.record(officeId, "case", saved.getId().toString(), "status_change", actor.id(),
                java.util.Map.of("status", status));
        return saved;
    }

    public List<Hearing> caseHearings(UUID officeId, UUID caseId) {
        get(officeId, caseId);
        return hearings.findByOfficeIdAndCaseIdOrderByHearingDateAsc(officeId, caseId);
    }

    public List<HistoryRow> history(UUID officeId, UUID caseId) {
        get(officeId, caseId);
        List<Hearing> chronological = hearings.findByOfficeIdAndCaseIdOrderByHearingDateAsc(officeId, caseId);
        List<HistoryRow> rows = new ArrayList<>();
        for (Hearing hearing : chronological) {
            HearingProceedings record = proceedings.findByHearingId(hearing.getId()).orElse(null);
            if (record == null) {
                continue;
            }
            rows.add(new HistoryRow(hearing.getHearingDate(), hearing.getId(), record.getOutcome(),
                    reference.stageName(officeId, record.getStageId()), record.getProceedings(),
                    record.getNextHearingDate(), reference.purposeName(officeId, record.getNextPurposeId()),
                    record.getRemarks(), record.getRecordedAt()));
        }
        return rows;
    }

    public record HistoryRow(LocalDate hearingDate, UUID hearingId, String outcome, String stageName,
                              String proceedings, LocalDate nextHearingDate, String nextPurposeName,
                              String remarks, LocalDateTime recordedAt) {}

    @Transactional
    public CaseNote addNote(UUID officeId, CurrentUser actor, UUID caseId, String note) {
        if (note == null || note.isBlank()) {
            throw ApiException.badRequest("note is required");
        }
        get(officeId, caseId);
        CaseNote entity = new CaseNote();
        entity.setId(UUID.randomUUID());
        entity.setOfficeId(officeId);
        entity.setCaseId(caseId);
        entity.setNote(note.trim());
        entity.setAuthorId(actor.id());
        entity.setCreatedAt(LocalDateTime.now());
        CaseNote saved = notes.save(entity);
        audit.record(officeId, "case_note", caseId.toString(), "create", actor.id(),
                java.util.Map.of("noteLength", note.length()));
        return saved;
    }

    public List<CaseNote> notes(UUID officeId, UUID caseId) {
        get(officeId, caseId);
        return notes.findByOfficeIdAndCaseIdOrderByCreatedAtAsc(officeId, caseId);
    }

    private String nextInternalRef(UUID officeId, Integer caseYear) {
        int year = caseYear == null ? LocalDate.now().getYear() : caseYear;
        String prefix = "CAS-" + year + "-";
        int attempt = 0;
        int seq = nextSeq(officeId, prefix);
        while (attempt++ < 5) {
            String candidate = prefix + seq;
            try {
                boolean exists = cases.findByOfficeIdAndInternalRefStartingWithOrderByInternalRefDesc(
                        officeId, candidate).stream().anyMatch(c -> candidate.equals(c.getInternalRef()));
                if (exists) {
                    seq++;
                    continue;
                }
                return candidate;
            } catch (DataIntegrityViolationException ex) {
                seq++;
            }
        }
        throw ApiException.conflict("Could not allocate an internal reference");
    }

    private int nextSeq(UUID officeId, String prefix) {
        return cases.findByOfficeIdAndInternalRefStartingWithOrderByInternalRefDesc(officeId, prefix).stream()
                .map(c -> c.getInternalRef())
                .filter(ref -> ref != null && ref.startsWith(prefix))
                .map(ref -> ref.substring(prefix.length()))
                .filter(tail -> tail.chars().allMatch(Character::isDigit))
                .mapToInt(Integer::parseInt)
                .max().orElse(0) + 1;
    }

    private static String blank(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
