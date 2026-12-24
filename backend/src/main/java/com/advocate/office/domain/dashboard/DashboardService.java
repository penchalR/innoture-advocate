package com.advocate.office.domain.dashboard;

import com.advocate.office.common.BusinessClock;
import com.advocate.office.domain.auth.User;
import com.advocate.office.domain.auth.UserRepository;
import com.advocate.office.domain.casemgmt.CaseEntity;
import com.advocate.office.domain.casemgmt.CaseRepository;
import com.advocate.office.domain.casemgmt.DiaryService;
import com.advocate.office.domain.casemgmt.Hearing;
import com.advocate.office.domain.casemgmt.HearingProceedingsRepository;
import com.advocate.office.domain.casemgmt.HearingRepository;
import com.advocate.office.domain.reference.ReferenceService;
import com.advocate.office.domain.task.TaskRepository;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class DashboardService {

    private final CaseRepository cases;
    private final HearingRepository hearings;
    private final HearingProceedingsRepository proceedings;
    private final TaskRepository tasks;
    private final UserRepository users;
    private final DiaryService diaryService;
    private final ReferenceService reference;

    public DashboardService(CaseRepository cases, HearingRepository hearings,
                            HearingProceedingsRepository proceedings, TaskRepository tasks,
                            UserRepository users, DiaryService diaryService, ReferenceService reference) {
        this.cases = cases;
        this.hearings = hearings;
        this.proceedings = proceedings;
        this.tasks = tasks;
        this.users = users;
        this.diaryService = diaryService;
        this.reference = reference;
    }

    public record CourtCount(String court, long count) {}
    public record AdvocateWorkload(String advocate, long activeCases, long upcomingHearings) {}
    public record Dashboard(long activeCases, long todaysHearings, long tomorrowsHearings, long weekHearings,
                            long updatedToday, long pendingUpdates, long awaitingNextDate,
                            long upcomingFilingDeadlines, long overdueTasks, long disposedThisMonth,
                            List<CourtCount> courtWiseToday, List<AdvocateWorkload> advocateWorkload) {}

    public Dashboard dashboard(UUID officeId) {
        LocalDate today = BusinessClock.today();
        LocalDate tomorrow = today.plusDays(1);
        LocalDate weekEnd = today.plusDays(6);

        long activeCases = cases.countByOfficeIdAndStatusAndArchivedFalse(officeId, "ACTIVE");
        long todaysHearings = hearings.countByOfficeIdAndHearingDateAndStatusNot(officeId, today, "CANCELLED");
        long tomorrowsHearings = hearings.countByOfficeIdAndHearingDateAndStatus(officeId, tomorrow, "SCHEDULED");
        long weekHearings = hearings.countByOfficeIdAndHearingDateBetweenAndStatus(officeId, today, weekEnd,
                "SCHEDULED");
        long updatedToday = proceedings.findByOfficeIdAndRecordedAtGreaterThanEqualOrderByRecordedAtDesc(
                officeId, today.atStartOfDay()).size();
        long pendingUpdates = diaryService.pendingUpdates(officeId).size();
        long awaitingNextDate = diaryService.awaitingNextDate(officeId).size();
        long upcomingFilingDeadlines = proceedings.countByOfficeIdAndFilingDeadlineBetween(
                officeId, today, today.plusDays(30));
        long overdueTasks = tasks.countByOfficeIdAndStatusInAndDueDateLessThan(
                officeId, List.of("OPEN", "IN_PROGRESS"), today);
        long disposedThisMonth = cases.countByOfficeIdAndStatusAndUpdatedAtGreaterThanEqual(
                officeId, "DISPOSED", YearMonth.now().atDay(1).atStartOfDay());

        List<Hearing> todayHearingsList = hearings.findByOfficeIdAndHearingDateOrderByHearingTimeAsc(officeId, today);
        List<Hearing> upcoming = hearings.findByOfficeIdAndHearingDateGreaterThanEqualAndStatusOrderByHearingDateAsc(
                officeId, today, "SCHEDULED");
        java.util.Set<UUID> allCaseIds = new java.util.HashSet<>();
        for (Hearing h : todayHearingsList) {
            allCaseIds.add(h.getCaseId());
        }
        for (Hearing h : upcoming) {
            allCaseIds.add(h.getCaseId());
        }
        Map<UUID, CaseEntity> caseById = new LinkedHashMap<>();
        if (!allCaseIds.isEmpty()) {
            for (CaseEntity entity : cases.findByOfficeIdAndIdIn(officeId, new ArrayList<>(allCaseIds))) {
                caseById.put(entity.getId(), entity);
            }
        }

        Map<String, Long> courtCounts = new LinkedHashMap<>();
        for (Hearing hearing : todayHearingsList) {
            CaseEntity entity = caseById.get(hearing.getCaseId());
            if (entity != null) {
                String court = entity.getCourtId() == null
                        ? "Unknown court"
                        : reference.courtName(officeId, entity.getCourtId());
                courtCounts.merge(court == null ? "Unknown court" : court, 1L, Long::sum);
            }
        }
        List<CourtCount> courtWiseToday = courtCounts.entrySet().stream()
                .map(e -> new CourtCount(e.getKey(), e.getValue())).toList();

        List<AdvocateWorkload> workload = new ArrayList<>();
        for (User advocate : users.findByOfficeIdAndRoleInAndActiveTrueOrderById(
                officeId, List.of("ADMIN", "ADVOCATE"))) {
            long active = cases.findByOfficeIdAndAssignedAdvocateIdAndArchivedFalse(officeId, advocate.getId())
                    .stream().filter(c -> "ACTIVE".equals(c.getStatus())).count();
            long upcomingHearings = upcoming.stream().filter(h -> {
                CaseEntity entity = caseById.get(h.getCaseId());
                return entity != null && advocate.getId().equals(entity.getAssignedAdvocateId());
            }).count();
            workload.add(new AdvocateWorkload(advocate.getFullName(), active, upcomingHearings));
        }
        return new Dashboard(activeCases, todaysHearings, tomorrowsHearings, weekHearings, updatedToday,
                pendingUpdates, awaitingNextDate, upcomingFilingDeadlines, overdueTasks, disposedThisMonth,
                courtWiseToday, workload);
    }
}
