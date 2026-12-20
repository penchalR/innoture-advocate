package com.advocate.office.config;

import com.advocate.office.domain.auth.User;
import com.advocate.office.domain.auth.UserRepository;
import com.advocate.office.domain.casemgmt.CaseEntity;
import com.advocate.office.domain.casemgmt.CaseNote;
import com.advocate.office.domain.casemgmt.CaseNoteRepository;
import com.advocate.office.domain.casemgmt.CaseRepository;
import com.advocate.office.domain.casemgmt.Hearing;
import com.advocate.office.domain.casemgmt.HearingProceedings;
import com.advocate.office.domain.casemgmt.HearingProceedingsRepository;
import com.advocate.office.domain.casemgmt.HearingRepository;
import com.advocate.office.domain.client.Client;
import com.advocate.office.domain.client.ClientRepository;
import com.advocate.office.domain.reference.Court;
import com.advocate.office.domain.reference.CaseStageRepository;
import com.advocate.office.domain.reference.CaseTypeRepository;
import com.advocate.office.domain.reference.CourtRepository;
import com.advocate.office.domain.reference.HearingPurposeRepository;
import com.advocate.office.domain.task.Task;
import com.advocate.office.domain.task.TaskRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seeds demo diary data (clients, cases, hearings, proceedings, tasks) for the
 * demo office the first time the service boots, so dashboard/diary/calendar all
 * have content. Runs only when app.seed-demo=true and the office has no cases;
 * disabled in the test profile.
 */
@Component
@org.springframework.context.annotation.Profile("test")
@Order(10)
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final ClientRepository clients;
    private final CaseRepository cases;
    private final HearingRepository hearings;
    private final HearingProceedingsRepository proceedings;
    private final CaseNoteRepository notes;
    private final TaskRepository tasks;
    private final CaseTypeRepository caseTypes;
    private final CourtRepository courtRepo;
    private final CaseStageRepository stages;
    private final HearingPurposeRepository purposes;
    private final boolean seedDemo;

    public DemoDataSeeder(UserRepository users, PasswordEncoder encoder, ClientRepository clients,
                          CaseRepository cases, HearingRepository hearings,
                          HearingProceedingsRepository proceedings, CaseNoteRepository notes,
                          TaskRepository tasks, CaseTypeRepository caseTypes,
                          CourtRepository courtRepo, CaseStageRepository stages,
                          HearingPurposeRepository purposes,
                          @Value("${app.seed-demo:false}") boolean seedDemo) {
        this.users = users;
        this.encoder = encoder;
        this.clients = clients;
        this.cases = cases;
        this.hearings = hearings;
        this.proceedings = proceedings;
        this.notes = notes;
        this.tasks = tasks;
        this.caseTypes = caseTypes;
        this.courtRepo = courtRepo;
        this.stages = stages;
        this.purposes = purposes;
        this.seedDemo = seedDemo;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!seedDemo) {
            return;
        }
        UUID officeId = AdminBootstrapper.OFFICE_ID;
        if (cases.countByOfficeId(officeId) > 0) {
            return;
        }
        LocalDate today = LocalDate.now();
        LocalDate yesterday = today.minusDays(1);
        LocalDate tomorrow = today.plusDays(1);
        LocalDate ahead3 = today.plusDays(3);
        LocalDateTime now = LocalDateTime.now();
        UUID adminId = AdminBootstrapper.ADMIN_ID;

        Court courtA = court("District Court, Salem", "Salem");
        Court courtB = court("High Court Bench, Madurai", "Madurai");

        User advocate = user("Meera Advocate", "advocate@demo.in", "advocate123", "ADVOCATE");
        User assistant = user("Ravi Clerk", "assistant@demo.in", "assistant123", "ASSISTANT");

        Client ramesh = client("Ramesh Kumar", "9876500001", "ramesh@example.in", "12 Gandhipuram, Salem");
        Client sujatha = client("Sujatha Devi", "9876500002", "sujatha@example.in", "4 Ammapet, Salem");
        Client nathan = client("Nathan Trust", "9876500003", "trust@example.in", "90 Court Road, Madurai");
        Client lakshmi = client("Lakshmi Textiles", "9876500004", "lakshmi@example.in", "5 Bazaar St, Salem");

        List<com.advocate.office.domain.reference.CaseType> types =
                caseTypes.findByOfficeIdOrderByName(officeId);
        List<com.advocate.office.domain.reference.CaseStage> stageList =
                stages.findByOfficeIdOrderBySortOrder(officeId);
        List<com.advocate.office.domain.reference.HearingPurpose> purposeList =
                purposes.findByOfficeIdOrderByName(officeId);

        // Case 1: yesterday completed WITHOUT next date -> surfaces in awaiting-next-date.
        CaseEntity c1 = demoCase("1", types.get(1), stageList.get(2), courtA, ramesh.getId(), advocate.getId(),
                "ACTIVE", "HIGH", yesterday, null, "State vs Ramesh", "CC 45/2024");
        completedHearing(c1, yesterday, purposeList.get(0), adminId, "ADJOURNED", null, null,
                "Matter adjourned at the request of the defence", null);

        // Case 2: today's hearing already recorded with next date tomorrow.
        CaseEntity c2 = demoCase("2", types.get(0), stageList.get(3), courtB, sujatha.getId(), advocate.getId(),
                "ACTIVE", "NORMAL", yesterday, tomorrow, "Sujatha v Sundar", "OS 112/2023");
        completedHearing(c2, today, purposeList.get(1), advocate.getId(), "EVIDENCE_RECORDED",
                tomorrow, purposeList.get(2), "Two witnesses examined; further evidence listed", today.plusDays(7));

        // Cases 3 and 4: today scheduled, not yet recorded -> pending hearing updates.
        CaseEntity c3 = demoCase("3", types.get(2), stageList.get(1), courtA, nathan.getId(), adminId,
                "ACTIVE", "URGENT", today, ahead3, "Nathan Trust v Officer", "WP 78/2024");
        scheduled(c3, today, purposeList.get(0), "10:30", adminId);
        scheduled(c3, ahead3, purposeList.get(3), "10:30", adminId);

        CaseEntity c4 = demoCase("4", types.get(3), stageList.get(0), courtB, lakshmi.getId(), advocate.getId(),
                "ACTIVE", "NORMAL", today, null, "Lakshmi Textiles v Apex Bank", "CD 9/2024");
        scheduled(c4, today, purposeList.get(5), "15:00", adminId);

        // Case 5: hearing tomorrow.
        CaseEntity c5 = demoCase("5", types.get(0), stageList.get(4), courtA, ramesh.getId(), advocate.getId(),
                "ACTIVE", "NORMAL", null, tomorrow, "Ramesh v Lessor", "RC 3/2024");
        scheduled(c5, tomorrow, purposeList.get(2), "11:00", adminId);

        // Case 6: stayed case with hearing three days ahead.
        CaseEntity c6 = demoCase("6", types.get(5), stageList.get(1), courtB, null, null,
                "STAYED", "NORMAL", ahead3, ahead3, "Writ v State", "WP 5/2024");
        scheduled(c6, ahead3, purposeList.get(4), "09:30", adminId);

        // Case 7: disposed earlier this month (dashboard disposedThisMonth).
        CaseEntity c7 = demoCase("7", types.get(1), stageList.get(5), courtA, sujatha.getId(), advocate.getId(),
                "DISPOSED", "NORMAL", today.minusDays(10), null, "State v Velu", "SC 61/2022");
        completedHearing(c7, today.minusDays(10), purposeList.get(4), advocate.getId(), "DISPOSED", null, null,
                "Fine paid; case disposed", null);

        // Case 8: closed/archived historical case.
        CaseEntity c8 = demoCase("8", types.get(4), stageList.get(5), courtB, lakshmi.getId(), adminId,
                "CLOSED", "NORMAL", null, null, "Lakshmi Textiles v Tenant", "RC 88/2021");
        c8.setArchived(true);
        cases.save(c8);

        note(c1, adminId, "Certified copies pending with the clerk.");
        note(c1, advocate.getId(), "Client briefed about yesterday's adjournment.");

        task(c1, assistant.getId(), "Collect certified copies", today.minusDays(1), "HIGH", "OPEN", adminId);
        task(c2, advocate.getId(), "Prepare evidence list for tomorrow", today.plusDays(1), "NORMAL", "OPEN",
                adminId);
        task(null, assistant.getId(), "File weekly cause-list compilation", today.plusDays(5), "NORMAL",
                "DONE", adminId);

        log.info("Demo data seeded for office {}: 2 courts, 4 clients, 8 cases, hearings and tasks", officeId);
    }

    private Court court(String name, String location) {
        Court court = new Court();
        court.setId(UUID.randomUUID());
        court.setOfficeId(AdminBootstrapper.OFFICE_ID);
        court.setName(name);
        court.setLocation(location);
        return courtRepo.save(court);
    }

    private User user(String fullName, String email, String password, String role) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setOfficeId(AdminBootstrapper.OFFICE_ID);
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPasswordHash(encoder.encode(password));
        user.setRole(role);
        user.setActive(true);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        return users.save(user);
    }

    private Client client(String name, String mobile, String email, String address) {
        Client client = new Client();
        client.setId(UUID.randomUUID());
        client.setOfficeId(AdminBootstrapper.OFFICE_ID);
        client.setFullName(name);
        client.setMobile(mobile);
        client.setEmail(email);
        client.setAddress(address);
        client.setCreatedAt(LocalDateTime.now());
        client.setUpdatedAt(LocalDateTime.now());
        return clients.save(client);
    }

    private CaseEntity demoCase(String seq, com.advocate.office.domain.reference.CaseType type,
                               com.advocate.office.domain.reference.CaseStage stage, Court court,
                               UUID clientId, UUID advocateId, String status, String priority,
                               LocalDate previousHearing, LocalDate nextHearing, String title,
                               String caseNumber) {
        CaseEntity entity = new CaseEntity();
        entity.setId(UUID.randomUUID());
        entity.setOfficeId(AdminBootstrapper.OFFICE_ID);
        entity.setInternalRef("CAS-" + LocalDate.now().getYear() + "-" + seq);
        entity.setCaseNumber(caseNumber);
        entity.setCaseYear(LocalDate.now().getYear());
        entity.setCnrNo(String.format("CNR-%04d", Integer.parseInt(seq)));
        entity.setCaseTypeId(type.getId());
        entity.setTitle(title);
        entity.setCourtId(court.getId());
        entity.setCourtHall("Hall " + seq);
        entity.setJudgeName("Judge " + seq);
        entity.setClientId(clientId);
        entity.setRepresentingParty("Petitioner");
        entity.setOppositeParty("Respondent State");
        entity.setOppositeAdvocate("Opposite Counsel");
        entity.setFilingDate(LocalDate.now().minusMonths(2 + seq.length()));
        entity.setRegistrationDate(LocalDate.now().minusMonths(2));
        entity.setStageId(stage.getId());
        entity.setAssignedAdvocateId(advocateId);
        entity.setPreviousHearingDate(previousHearing);
        entity.setNextHearingDate(nextHearing);
        entity.setStatus(status);
        entity.setPriority(priority);
        entity.setRemarks("Demo case for diary and dashboards");
        entity.setArchived(false);
        entity.setCreatedBy(AdminBootstrapper.ADMIN_ID);
        entity.setUpdatedBy(AdminBootstrapper.ADMIN_ID);
        entity.setCreatedAt(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());
        return cases.save(entity);
    }

    private void scheduled(CaseEntity entity, LocalDate date,
                           com.advocate.office.domain.reference.HearingPurpose purpose, String time,
                           UUID createdBy) {
        Hearing hearing = new Hearing();
        hearing.setId(UUID.randomUUID());
        hearing.setOfficeId(entity.getOfficeId());
        hearing.setCaseId(entity.getId());
        hearing.setHearingDate(date);
        hearing.setHearingTime(time);
        hearing.setHearingPurposeId(purpose.getId());
        hearing.setCourtHall(entity.getCourtHall());
        hearing.setCauseListNo("CL-" + date.getDayOfMonth());
        hearing.setStatus("SCHEDULED");
        hearing.setCreatedBy(createdBy);
        hearing.setCreatedAt(LocalDateTime.now());
        hearings.save(hearing);
    }

    private void completedHearing(CaseEntity entity, LocalDate date,
                                 com.advocate.office.domain.reference.HearingPurpose purpose,
                                 UUID attendedAdvocate, String outcome, LocalDate nextDate,
                                 com.advocate.office.domain.reference.HearingPurpose nextPurpose,
                                 String proceedingsText, LocalDate filingDeadline) {
        Hearing hearing = new Hearing();
        hearing.setId(UUID.randomUUID());
        hearing.setOfficeId(entity.getOfficeId());
        hearing.setCaseId(entity.getId());
        hearing.setHearingDate(date);
        hearing.setHearingTime("10:00");
        hearing.setHearingPurposeId(purpose.getId());
        hearing.setCourtHall(entity.getCourtHall());
        hearing.setCauseListNo("CL-" + date.getDayOfMonth());
        hearing.setStatus("COMPLETED");
        hearing.setCreatedBy(AdminBootstrapper.ADMIN_ID);
        hearing.setCreatedAt(LocalDateTime.now());
        Hearing saved = hearings.save(hearing);

        HearingProceedings record = new HearingProceedings();
        record.setId(UUID.randomUUID());
        record.setHearingId(saved.getId());
        record.setOfficeId(entity.getOfficeId());
        record.setAttendedAdvocateId(attendedAdvocate);
        record.setProceedings(proceedingsText);
        record.setCourtDirections("Directions recorded in the order sheet");
        record.setOutcome(outcome);
        record.setStageId(entity.getStageId());
        record.setNextHearingDate(nextDate);
        record.setNextPurposeId(nextPurpose == null ? null : nextPurpose.getId());
        record.setDocumentsRequired("Certified copies of earlier orders");
        record.setFilingDeadline(filingDeadline);
        record.setFollowUpActions("Brief the client");
        record.setRemarks("Recorded during demo seeding");
        record.setRecordedBy(attendedAdvocate == null ? AdminBootstrapper.ADMIN_ID : attendedAdvocate);
        record.setRecordedAt(LocalDateTime.now());
        proceedings.save(record);

        if (nextDate != null) {
            scheduled(entity, nextDate, nextPurpose, "10:00", AdminBootstrapper.ADMIN_ID);
        }
    }

    private void note(CaseEntity entity, UUID authorId, String text) {
        CaseNote note = new CaseNote();
        note.setId(UUID.randomUUID());
        note.setOfficeId(entity.getOfficeId());
        note.setCaseId(entity.getId());
        note.setNote(text);
        note.setAuthorId(authorId);
        note.setCreatedAt(LocalDateTime.now());
        notes.save(note);
    }

    private void task(CaseEntity entity, UUID assignedTo, String title, LocalDate due, String priority,
                      String status, UUID createdBy) {
        Task task = new Task();
        task.setId(UUID.randomUUID());
        task.setOfficeId(AdminBootstrapper.OFFICE_ID);
        task.setCaseId(entity == null ? null : entity.getId());
        task.setTitle(title);
        task.setAssignedToId(assignedTo);
        task.setDueDate(due);
        task.setPriority(priority);
        task.setStatus(status);
        task.setCompletionRemarks("DONE".equals(status) ? "Completed during demo seeding" : null);
        task.setCreatedBy(createdBy);
        task.setCreatedAt(LocalDateTime.now());
        task.setUpdatedAt(LocalDateTime.now());
        tasks.save(task);
    }
}
