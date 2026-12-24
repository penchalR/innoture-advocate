package com.advocate.office.domain.casemgmt;

import com.advocate.office.common.BusinessClock;
import com.advocate.office.domain.auth.User;
import com.advocate.office.domain.auth.UserRepository;
import com.advocate.office.domain.client.Client;
import com.advocate.office.domain.client.ClientRepository;
import com.advocate.office.domain.reference.ReferenceService;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Derived diary read models (docs/03-data-model.md): diary for a date,
 * pending hearing updates and awaiting-next-date are computed, never stored.
 */
@Service
public class DiaryService {

    private static final Set<String> TERMINAL_OUTCOMES = Set.of("DISPOSED", "JUDGMENT_PRONOUNCED");

    private final HearingRepository hearings;
    private final HearingProceedingsRepository proceedings;
    private final CaseRepository cases;
    private final ClientRepository clients;
    private final UserRepository users;
    private final ReferenceService reference;

    public DiaryService(HearingRepository hearings, HearingProceedingsRepository proceedings,
                        CaseRepository cases, ClientRepository clients, UserRepository users,
                        ReferenceService reference) {
        this.hearings = hearings;
        this.proceedings = proceedings;
        this.cases = cases;
        this.clients = clients;
        this.users = users;
        this.reference = reference;
    }

    public record DiaryItem(UUID hearingId, UUID caseId, String internalRef, String caseNumber, String title,
                            String courtName, String courtHall, String hearingTime, String causeListNo,
                            String clientName, String clientMobile, String stageName, String purposeName,
                            String assignedAdvocate, String previousRemarks, String hearingStatus,
                            boolean updated) {}

    public record DiaryGroup(String key, long count) {}

    public record DiaryDay(LocalDate date, List<DiaryItem> items, List<DiaryGroup> groups) {}

    public DiaryDay diary(UUID officeId, LocalDate date, String groupBy) {
        List<Hearing> dayHearings = hearings.findByOfficeIdAndHearingDateOrderByHearingTimeAsc(officeId, date);
        List<DiaryItem> items = buildItems(officeId, dayHearings);
        List<DiaryGroup> groups = groups(officeId, items, groupBy);
        return new DiaryDay(date, items, groups);
    }

    public List<DiaryItem> pendingUpdates(UUID officeId) {
        LocalDate today = BusinessClock.today();
        List<Hearing> overdue = hearings.findByOfficeIdAndStatusAndHearingDateLessThanEqualOrderByHearingDateAsc(
                officeId, "SCHEDULED", today);
        if (overdue.isEmpty()) {
            return List.of();
        }
        Set<UUID> recordedIds = new HashSet<>();
        for (HearingProceedings record : proceedings.findByOfficeIdAndHearingIdInOrderByRecordedAtDesc(
                officeId, overdue.stream().map(Hearing::getId).toList())) {
            recordedIds.add(record.getHearingId());
        }
        List<Hearing> missing = overdue.stream().filter(h -> !recordedIds.contains(h.getId())).toList();
        return buildItems(officeId, missing);
    }

    public record AwaitingItem(UUID caseId, String internalRef, String caseNumber, String title,
                               String courtName, LocalDate lastHearingDate, String lastOutcome,
                               String stageName, String clientName) {}

    public List<AwaitingItem> awaitingNextDate(UUID officeId) {
        LocalDate today = BusinessClock.today();
        List<AwaitingItem> result = new ArrayList<>();
        for (CaseEntity entity : cases.findByOfficeIdAndStatusAndArchivedFalse(officeId, "ACTIVE")) {
            List<Hearing> history = hearings.findByOfficeIdAndCaseIdOrderByHearingDateDesc(officeId, entity.getId());
            Hearing latest = history.isEmpty() ? null : history.get(0);
            if (latest == null || !"COMPLETED".equals(latest.getStatus())) {
                continue;
            }
            HearingProceedings record = proceedings.findByHearingId(latest.getId()).orElse(null);
            if (record == null || TERMINAL_OUTCOMES.contains(record.getOutcome())
                    || "NEXT_DATE_AWAITED".equals(record.getOutcome())) {
                continue;
            }
            boolean futureScheduled = hearings.countByOfficeIdAndCaseIdAndStatusAndHearingDateGreaterThanEqual(
                    officeId, entity.getId(), "SCHEDULED", today) > 0;
            if (futureScheduled) {
                continue;
            }
            result.add(new AwaitingItem(entity.getId(), entity.getInternalRef(), entity.getCaseNumber(),
                    entity.getTitle(), reference.courtName(officeId, entity.getCourtId()),
                    latest.getHearingDate(), record.getOutcome(),
                    reference.stageName(officeId, entity.getStageId()),
                    clientName(officeId, entity.getClientId())));
        }
        return result;
    }

    public DaySummary daySummary(UUID officeId, LocalDate date) {
        DiaryDay day = diary(officeId, date, null);
        Map<UUID, HearingProceedings> byHearing = new HashMap<>();
        Map<UUID, Hearing> hearingById = new HashMap<>();
        Set<UUID> caseIds = new HashSet<>();
        for (DiaryItem item : day.items()) {
            caseIds.add(item.caseId());
        }
        Map<UUID, CaseEntity> caseById = new LinkedHashMap<>();
        for (UUID caseId : caseIds) {
            cases.findByOfficeIdAndId(officeId, caseId).ifPresent(c -> caseById.put(c.getId(), c));
        }
        for (Hearing hearing : hearings.findByOfficeIdAndHearingDateOrderByHearingTimeAsc(officeId, date)) {
            hearingById.put(hearing.getId(), hearing);
        }
        for (HearingProceedings record : proceedings.findByHearingIdIn(hearingById.keySet())) {
            byHearing.put(record.getHearingId(), record);
        }
        long scheduled = day.items().stream().filter(i -> "SCHEDULED".equals(i.hearingStatus())).count();
        long completed = day.items().stream().filter(i -> "COMPLETED".equals(i.hearingStatus())).count();
        long notConducted = day.items().stream().filter(i -> "NOT_CONDUCTED".equals(i.hearingStatus())).count();
        long adjourned = byHearing.values().stream().filter(p -> "ADJOURNED".equals(p.getOutcome())).count();
        long disposed = byHearing.values().stream().filter(p -> "DISPOSED".equals(p.getOutcome())).count();
        long nextDates = byHearing.values().stream().filter(p -> p.getNextHearingDate() != null).count();

        List<DaySummaryRow> rows = new ArrayList<>();
        for (DiaryItem item : day.items()) {
            Hearing hearing = hearingById.get(item.hearingId());
            HearingProceedings record = hearing == null ? null : byHearing.get(hearing.getId());
            CaseEntity entity = caseById.get(item.caseId());
            rows.add(new DaySummaryRow(item.caseNumber(), item.courtName(), item.clientName(),
                    record == null ? null : record.getOutcome(),
                    record == null ? null : record.getNextHearingDate(),
                    record == null ? null : reference.purposeName(officeId, record.getNextPurposeId()),
                    record == null ? null : record.getRemarks(),
                    entity == null ? null : entity.getStatus()));
        }
        return new DaySummary(new DayTotals(scheduled, completed, notConducted, byHearing.size(), adjourned,
                disposed, nextDates, awaitingNextDate(officeId).size(), pendingUpdates(officeId).size()), rows);
    }

    public record DayTotals(long scheduled, long attended, long notConducted, long updated, long adjourned,
                            long disposed, long nextDatesAssigned, long awaitingNextDate, long pendingUpdates) {}

    public record DaySummaryRow(String caseNumber, String court, String client, String outcome,
                                LocalDate nextHearingDate, String nextPurpose, String remarks, String caseStatus) {}

    public record DaySummary(DayTotals totals, List<DaySummaryRow> rows) {}

    private List<DiaryItem> buildItems(UUID officeId, List<Hearing> sourceHearings) {
        if (sourceHearings.isEmpty()) {
            return List.of();
        }
        List<UUID> caseIds = sourceHearings.stream().map(Hearing::getCaseId).distinct().toList();
        Map<UUID, CaseEntity> caseById = new HashMap<>();
        for (CaseEntity entity : cases.findByOfficeIdAndIdIn(officeId, caseIds)) {
            caseById.put(entity.getId(), entity);
        }
        List<UUID> clientIds = caseById.values().stream()
                .map(CaseEntity::getClientId).filter(java.util.Objects::nonNull).distinct().toList();
        Map<UUID, Client> clientById = new HashMap<>();
        if (!clientIds.isEmpty()) {
            for (Client client : clients.findByOfficeIdAndIdIn(officeId, clientIds)) {
                clientById.put(client.getId(), client);
            }
        }
        List<UUID> advocateIds = caseById.values().stream()
                .map(CaseEntity::getAssignedAdvocateId).filter(java.util.Objects::nonNull).distinct().toList();
        Map<UUID, User> advocateById = new HashMap<>();
        if (!advocateIds.isEmpty()) {
            for (User advocate : users.findByOfficeIdAndIdIn(officeId, advocateIds)) {
                advocateById.put(advocate.getId(), advocate);
            }
        }
        Set<UUID> recordedIds = new HashSet<>();
        for (HearingProceedings record : proceedings.findByOfficeIdAndHearingIdInOrderByRecordedAtDesc(
                officeId, sourceHearings.stream().map(Hearing::getId).toList())) {
            recordedIds.add(record.getHearingId());
        }

        List<DiaryItem> items = new ArrayList<>(sourceHearings.size());
        for (Hearing hearing : sourceHearings) {
            CaseEntity entity = caseById.get(hearing.getCaseId());
            User advocate = entity == null || entity.getAssignedAdvocateId() == null
                    ? null : advocateById.get(entity.getAssignedAdvocateId());
            Client client = entity == null || entity.getClientId() == null
                    ? null : clientById.get(entity.getClientId());
            String previousRemarks = null;
            Hearing previous = hearings.findFirstByOfficeIdAndCaseIdAndHearingDateLessThanOrderByHearingDateDesc(
                    officeId, hearing.getCaseId(), hearing.getHearingDate()).orElse(null);
            if (previous != null) {
                HearingProceedings record = proceedings.findByHearingId(previous.getId()).orElse(null);
                if (record != null) {
                    previousRemarks = record.getRemarks() != null ? record.getRemarks() : record.getProceedings();
                }
            }
            items.add(new DiaryItem(
                    hearing.getId(),
                    hearing.getCaseId(),
                    entity == null ? null : entity.getInternalRef(),
                    entity == null ? null : entity.getCaseNumber(),
                    entity == null ? null : entity.getTitle(),
                    entity == null || entity.getCourtId() == null ? null : reference.courtName(officeId, entity.getCourtId()),
                    hearing.getCourtHall(),
                    hearing.getHearingTime(),
                    hearing.getCauseListNo(),
                    client == null ? null : client.getFullName(),
                    client == null ? null : client.getMobile(),
                    entity == null ? null : reference.stageName(officeId, entity.getStageId()),
                    reference.purposeName(officeId, hearing.getHearingPurposeId()),
                    advocate == null ? null : advocate.getFullName(),
                    previousRemarks,
                    hearing.getStatus(),
                    recordedIds.contains(hearing.getId())));
        }
        return items;
    }

    private List<DiaryGroup> groups(UUID officeId, List<DiaryItem> items, String groupBy) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (DiaryItem item : items) {
            String key;
            switch (groupBy == null ? "" : groupBy) {
                case "advocate" -> key = item.assignedAdvocate() == null ? "Unassigned" : item.assignedAdvocate();
                case "status" -> key = item.hearingStatus();
                case "court" -> key = item.courtName() == null ? "Unknown court" : item.courtName();
                default -> key = item.courtName() == null ? "Unknown court" : item.courtName();
            }
            counts.merge(key, 1L, Long::sum);
        }
        return counts.entrySet().stream().map(e -> new DiaryGroup(e.getKey(), e.getValue())).toList();
    }

    private String clientName(UUID officeId, UUID clientId) {
        if (clientId == null) {
            return null;
        }
        return clients.findByOfficeIdAndId(officeId, clientId).map(Client::getFullName).orElse(null);
    }
}
