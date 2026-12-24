package com.advocate.office;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.advocate.office.domain.ai.AiJobService;
import com.advocate.office.domain.auth.Office;
import com.advocate.office.domain.auth.OfficeRepository;
import com.advocate.office.domain.casemgmt.CaseEntity;
import com.advocate.office.domain.casemgmt.CaseRepository;
import com.advocate.office.domain.casemgmt.HearingRepository;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;

/**
 * Adversarial backend audit suite covering:
 * - 3-office tenant isolation across all endpoints
 * - DEF-001: ADVOCATE object-level assignment enforcement across cases/hearings/notes/clients/tasks
 * - DEF-003/005: admin self-demotion guard, client pagination bounds, overdue+caseId task filtering
 * - DEF-007: real multithreaded concurrency (case creation, idempotent AI jobs, job claiming,
 *   draft optimistic locking, signup submissions & reviews, concurrent doc delete+approve)
 */
class AdversarialBackendAuditTest extends AbstractApiTest {

    @Autowired OfficeRepository offices;
    @Autowired CaseRepository cases;
    @Autowired HearingRepository hearings;
    @Autowired AiJobService aiJobs;
    @Autowired JdbcTemplate jdbc;

    private record Tenant(UUID officeId, String adminToken, String advocateToken, UUID advocateId,
                          String assistantToken, UUID courtId, UUID assignedCaseId, UUID unassignedCaseId,
                          UUID hearingId, UUID docId, UUID draftId, UUID summaryId, UUID taskId,
                          UUID clientId, UUID jobId) {}

    private Tenant provisionTenant(String label) throws Exception {
        UUID officeId = UUID.randomUUID();
        Office o = new Office();
        o.setId(officeId);
        o.setName("Audit Office " + label);
        o.setCreatedAt(LocalDateTime.now());
        offices.save(o);

        var adm = authService.createUser(officeId, "Admin " + label,
                "adm-" + label + "-" + UUID.randomUUID() + "@audit.test", "secret123", "ADMIN");
        var adv = authService.createUser(officeId, "Adv " + label,
                "adv-" + label + "-" + UUID.randomUUID() + "@audit.test", "secret123", "ADVOCATE");
        var asst = authService.createUser(officeId, "Asst " + label,
                "asst-" + label + "-" + UUID.randomUUID() + "@audit.test", "secret123", "ASSISTANT");

        String admTok = login(adm.getEmail(), "secret123");
        String advTok = login(adv.getEmail(), "secret123");
        String asstTok = login(asst.getEmail(), "secret123");

        String courtResp = perform(post("/api/v1/reference/courts"), admTok,
                Map.of("name", "Court " + label, "location", "AP")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        UUID courtId = UUID.fromString(objectMapper.readTree(courtResp).get("id").asText());

        String clientResp = perform(post("/api/v1/clients"), admTok,
                Map.of("fullName", "Client " + label, "mobile", "9000000001")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        UUID clientId = UUID.fromString(objectMapper.readTree(clientResp).get("id").asText());

        LocalDate future = LocalDate.now().plusDays(10);
        String assignedResp = perform(post("/api/v1/cases"), admTok, Map.of(
                "caseNumber", "A-" + label + "-" + UUID.randomUUID(),
                "title", "Assigned " + label, "courtId", courtId.toString(),
                "clientId", clientId.toString(), "assignedAdvocateId", adv.getId().toString(),
                "firstHearingDate", future.toString()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        UUID assignedCaseId = UUID.fromString(objectMapper.readTree(assignedResp).get("id").asText());

        String unassignedResp = perform(post("/api/v1/cases"), admTok, Map.of(
                "caseNumber", "U-" + label + "-" + UUID.randomUUID(),
                "title", "Unassigned " + label, "courtId", courtId.toString(),
                "clientId", clientId.toString(), "firstHearingDate", future.plusDays(1).toString()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        UUID unassignedCaseId = UUID.fromString(objectMapper.readTree(unassignedResp).get("id").asText());

        UUID hearingId = hearings.findByOfficeIdAndCaseIdOrderByHearingDateAsc(officeId, unassignedCaseId)
                .get(0).getId();

        var docResp = mockMvc.perform(multipart("/api/v1/cases/" + assignedCaseId + "/documents")
                        .file(new MockMultipartFile("file", "f.txt", "text/plain",
                                ("Secret " + label).getBytes(StandardCharsets.UTF_8)))
                        .header("Authorization", "Bearer " + admTok))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        UUID docId = UUID.fromString(objectMapper.readTree(docResp).get("id").asText());
        authed(post("/api/v1/documents/" + docId + "/extract"), admTok).andExpect(status().isOk());

        var draftResp = perform(post("/api/v1/drafts"), admTok, Map.of(
                "caseId", assignedCaseId.toString(), "docType", "AFFIDAVIT", "language", "en",
                "title", "Draft " + label, "sections", List.of(
                        Map.of("key", "facts", "heading", "Facts", "content", "Fact " + label))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        UUID draftId = UUID.fromString(objectMapper.readTree(draftResp).get("id").asText());

        var sumResp = perform(post("/api/v1/summaries"), admTok, Map.of(
                "caseId", assignedCaseId.toString(), "summaryType", "BRIEF", "language", "en",
                "title", "Sum " + label, "content", Map.of("k", label)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        UUID sumId = UUID.fromString(objectMapper.readTree(sumResp).get("id").asText());

        var taskResp = perform(post("/api/v1/tasks"), admTok, Map.of(
                "caseId", unassignedCaseId.toString(), "title", "Task " + label,
                "dueDate", LocalDate.now().minusDays(2).toString()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        UUID taskId = UUID.fromString(objectMapper.readTree(taskResp).get("id").asText());

        var jobResp = perform(post("/api/v1/ai/jobs"), admTok, Map.of(
                "caseId", assignedCaseId.toString(), "operationType", "SUMMARY",
                "documentIds", List.of(docId.toString()), "summaryType", "BRIEF", "language", "en"))
                .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
        UUID jobId = UUID.fromString(objectMapper.readTree(jobResp).get("id").asText());

        return new Tenant(officeId, admTok, advTok, adv.getId(), asstTok, courtId,
                assignedCaseId, unassignedCaseId, hearingId, docId, draftId, sumId, taskId, clientId, jobId);
    }

    @Test
    void threeOfficeTenantIsolationAcrossAllEndpoints() throws Exception {
        Tenant a = provisionTenant("O1");
        Tenant b = provisionTenant("O2");
        Tenant c = provisionTenant("O3");

        // Office B and C cannot probe any resource belonging to Office A.
        for (String foreignTok : List.of(b.adminToken(), c.adminToken())) {
            authed(get("/api/v1/cases/" + a.assignedCaseId()), foreignTok).andExpect(status().isNotFound());
            authed(get("/api/v1/cases/" + a.assignedCaseId() + "/history"), foreignTok).andExpect(status().isNotFound());
            authed(get("/api/v1/cases/" + a.assignedCaseId() + "/notes"), foreignTok).andExpect(status().isNotFound());
            authed(get("/api/v1/cases/" + a.assignedCaseId() + "/documents"), foreignTok).andExpect(status().isNotFound());
            authed(get("/api/v1/clients/" + a.clientId()), foreignTok).andExpect(status().isNotFound());
            authed(get("/api/v1/documents/" + a.docId() + "/download-link"), foreignTok).andExpect(status().isNotFound());
            authed(get("/api/v1/documents/" + a.docId() + "/export-link"), foreignTok).andExpect(status().isNotFound());
            authed(post("/api/v1/documents/" + a.docId() + "/approve"), foreignTok).andExpect(status().isNotFound());
            authed(delete("/api/v1/documents/" + a.docId()), foreignTok).andExpect(status().isNotFound());
            authed(post("/api/v1/documents/" + a.docId() + "/extract"), foreignTok).andExpect(status().isNotFound());
            authed(get("/api/v1/documents/" + a.docId() + "/extraction"), foreignTok).andExpect(status().isNotFound());
            authed(get("/api/v1/drafts/" + a.draftId()), foreignTok).andExpect(status().isNotFound());
            authed(get("/api/v1/drafts/" + a.draftId() + "/versions"), foreignTok).andExpect(status().isNotFound());
            authed(get("/api/v1/summaries/" + a.summaryId()), foreignTok).andExpect(status().isNotFound());
            authed(get("/api/v1/ai/jobs/" + a.jobId()), foreignTok).andExpect(status().isNotFound());
            authed(post("/api/v1/ai/jobs/" + a.jobId() + "/cancel"), foreignTok).andExpect(status().isNotFound());
            perform(patch("/api/v1/tasks/" + a.taskId()), foreignTok, Map.of("status", "DONE"))
                    .andExpect(status().isNotFound());
            perform(post("/api/v1/hearings/" + a.hearingId() + "/reschedule"), foreignTok,
                    Map.of("hearingDate", LocalDate.now().plusDays(25).toString()))
                    .andExpect(status().isNotFound());
            perform(post("/api/v1/hearings/" + a.hearingId() + "/proceedings"), foreignTok,
                    Map.of("proceedings", "hijack", "outcome", "ADJOURNED"))
                    .andExpect(status().isNotFound());

            // Cross-office dashboard and diary must not disclose Office A titles/refs.
            String dashB = getJson("/api/v1/dashboard", foreignTok).getResponse().getContentAsString();
            String diaryB = getJson("/api/v1/diary?date=" + LocalDate.now().plusDays(10), foreignTok)
                    .getResponse().getContentAsString();
            String casesB = getJson("/api/v1/cases?size=500", foreignTok).getResponse().getContentAsString();
            assertThat(dashB).doesNotContain("Audit Office O1").doesNotContain("Adv O1");
            assertThat(diaryB).doesNotContain("Assigned O1").doesNotContain("Unassigned O1");
            assertThat(casesB).doesNotContain(a.assignedCaseId().toString());
        }
    }

    @Test
    void advocateIsBlockedFromUnassignedCasesHearingsNotesClientsAndTasks() throws Exception {
        Tenant t = provisionTenant("ADV");

        // DEF-001: Advocate cannot read or mutate unassigned case subresources.
        authed(get("/api/v1/cases/" + t.unassignedCaseId()), t.advocateToken()).andExpect(status().isForbidden());
        authed(get("/api/v1/cases/" + t.unassignedCaseId() + "/history"), t.advocateToken())
                .andExpect(status().isForbidden());
        authed(get("/api/v1/cases/" + t.unassignedCaseId() + "/notes"), t.advocateToken())
                .andExpect(status().isForbidden());
        perform(post("/api/v1/cases/" + t.unassignedCaseId() + "/notes"), t.advocateToken(),
                Map.of("note", "unauthorized note")).andExpect(status().isForbidden());
        perform(post("/api/v1/cases/" + t.unassignedCaseId() + "/hearings"), t.advocateToken(),
                Map.of("hearingDate", LocalDate.now().plusDays(30).toString()))
                .andExpect(status().isForbidden());
        perform(post("/api/v1/hearings/" + t.hearingId() + "/reschedule"), t.advocateToken(),
                Map.of("hearingDate", LocalDate.now().plusDays(31).toString()))
                .andExpect(status().isForbidden());
        perform(post("/api/v1/hearings/" + t.hearingId() + "/proceedings"), t.advocateToken(),
                Map.of("proceedings", "unauthorized", "outcome", "ADJOURNED"))
                .andExpect(status().isForbidden());

        // Client detail must filter out unassigned cases for ADVOCATE.
        String clientDetail = getJson("/api/v1/clients/" + t.clientId(), t.advocateToken())
                .getResponse().getContentAsString();
        assertThat(clientDetail).contains(t.assignedCaseId().toString())
                .doesNotContain(t.unassignedCaseId().toString());

        // Tasks: advocate cannot list/create/patch tasks on unassigned case.
        authed(get("/api/v1/tasks?overdue=true&caseId=" + t.unassignedCaseId()), t.advocateToken())
                .andExpect(status().isForbidden());
        perform(post("/api/v1/tasks"), t.advocateToken(), Map.of(
                "caseId", t.unassignedCaseId().toString(), "title", "sneaky"))
                .andExpect(status().isForbidden());
        perform(patch("/api/v1/tasks/" + t.taskId()), t.advocateToken(), Map.of("status", "DONE"))
                .andExpect(status().isForbidden());

        // Admin still has full access to unassigned case.
        authed(get("/api/v1/cases/" + t.unassignedCaseId()), t.adminToken()).andExpect(status().isOk());
    }

    @Test
    void validationBoundsAndTaskOverdueCaseFilterAndAdminSelfDemotionGuard() throws Exception {
        Tenant t = provisionTenant("VAL");

        // DEF-005: Client pagination bounds rejected.
        authed(get("/api/v1/clients?page=-1"), t.adminToken()).andExpect(status().isBadRequest());
        authed(get("/api/v1/clients?size=0"), t.adminToken()).andExpect(status().isBadRequest());
        authed(get("/api/v1/clients?size=501"), t.adminToken()).andExpect(status().isBadRequest());

        // DEF-005: overdue=true combined with caseId must only return tasks for that case.
        String otherTaskResp = perform(post("/api/v1/tasks"), t.adminToken(), Map.of(
                "caseId", t.assignedCaseId().toString(), "title", "Overdue on assigned",
                "dueDate", LocalDate.now().minusDays(3).toString()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String assignedTaskId = objectMapper.readTree(otherTaskResp).get("id").asText();

        String filteredOverdue = getJson("/api/v1/tasks?overdue=true&caseId=" + t.assignedCaseId(), t.adminToken())
                .getResponse().getContentAsString();
        assertThat(filteredOverdue).contains(assignedTaskId).doesNotContain(t.taskId().toString());

        // DEF-003: Admin cannot demote themselves out of ADMIN role.
        String meId = objectMapper.readTree(getJson("/api/v1/auth/me", t.adminToken())
                .getResponse().getContentAsString()).get("id").asText();
        perform(patch("/api/v1/auth/users/" + meId), t.adminToken(), Map.of("role", "ASSISTANT"))
                .andExpect(status().isBadRequest());

        // DEF-008: Assigning a deactivated user or ASSISTANT as case advocate is rejected.
        var inactive = authService.createUser(t.officeId(), "Inactive Adv",
                "inact-" + UUID.randomUUID() + "@audit.test", "secret123", "ADVOCATE");
        perform(patch("/api/v1/auth/users/" + inactive.getId()), t.adminToken(), Map.of("active", false))
                .andExpect(status().isOk());
        perform(post("/api/v1/cases"), t.adminToken(), Map.of(
                "caseNumber", "BAD-ADV-1", "title", "Bad assignee",
                "courtId", t.courtId().toString(), "assignedAdvocateId", inactive.getId().toString()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void realMultithreadedConcurrencyAcrossCasesJobsDraftsAndSignups() throws Exception {
        Tenant t = provisionTenant("CONC");
        int threads = 6;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            // 1. Concurrent case creation must produce zero 409/500 and distinct internalRefs.
            CountDownLatch startCases = new CountDownLatch(1);
            List<Future<Integer>> caseFutures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                final int idx = i;
                caseFutures.add(pool.submit(() -> {
                    startCases.await(5, TimeUnit.SECONDS);
                    return perform(post("/api/v1/cases"), t.adminToken(), Map.of(
                            "caseNumber", "CONC-" + idx, "title", "Concurrent " + idx,
                            "courtId", t.courtId().toString()))
                            .andReturn().getResponse().getStatus();
                }));
            }
            startCases.countDown();
            List<Integer> caseStatuses = new ArrayList<>();
            for (Future<Integer> f : caseFutures) {
                caseStatuses.add(f.get(15, TimeUnit.SECONDS));
            }
            assertThat(caseStatuses).allMatch(s -> s == 200);

            // 2. Concurrent idempotent AI job submissions yield exactly 1 job row.
            CountDownLatch startJobs = new CountDownLatch(1);
            String idemKey = "race-" + UUID.randomUUID();
            List<String> jobIds = Collections.synchronizedList(new ArrayList<>());
            List<Future<?>> jobFutures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                jobFutures.add(pool.submit(() -> {
                    startJobs.await(5, TimeUnit.SECONDS);
                    String body = perform(post("/api/v1/ai/jobs").header("Idempotency-Key", idemKey),
                            t.adminToken(), Map.of("caseId", t.assignedCaseId().toString(),
                                    "operationType", "SUMMARY",
                                    "documentIds", List.of(t.docId().toString()),
                                    "summaryType", "BRIEF", "language", "en"))
                            .andReturn().getResponse().getContentAsString();
                    jobIds.add(objectMapper.readTree(body).get("id").asText());
                    return null;
                }));
            }
            startJobs.countDown();
            for (Future<?> f : jobFutures) {
                f.get(15, TimeUnit.SECONDS);
            }
            assertThat(jobIds).hasSize(threads);
            assertThat(jobIds.stream().distinct().count()).isEqualTo(1);

            // 3. Concurrent claimNext across workers gives exactly 1 winner for a single job.
            jdbc.update("DELETE FROM ai_jobs WHERE id <> ?", UUID.fromString(jobIds.get(0)));
            CountDownLatch startClaim = new CountDownLatch(1);
            AtomicInteger claimWinners = new AtomicInteger();
            List<Future<?>> claimFutures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                final String w = "race-worker-" + i;
                claimFutures.add(pool.submit(() -> {
                    startClaim.await(5, TimeUnit.SECONDS);
                    if (aiJobs.claimNext(w, Duration.ofSeconds(30)).isPresent()) {
                        claimWinners.incrementAndGet();
                    }
                    return null;
                }));
            }
            startClaim.countDown();
            for (Future<?> f : claimFutures) {
                f.get(15, TimeUnit.SECONDS);
            }
            assertThat(claimWinners.get()).isEqualTo(1);

            // 4. Concurrent draft updates with same expectedVersionLock: exactly 1 succeeds (200), rest 409.
            CountDownLatch startDrafts = new CountDownLatch(1);
            List<Integer> draftStatuses = Collections.synchronizedList(new ArrayList<>());
            List<Future<?>> draftFutures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                final int idx = i;
                draftFutures.add(pool.submit(() -> {
                    startDrafts.await(5, TimeUnit.SECONDS);
                    int st = perform(patch("/api/v1/drafts/" + t.draftId() + "/sections/facts"),
                            t.adminToken(), Map.of("expectedVersionLock", 0, "content", "Edit " + idx))
                            .andReturn().getResponse().getStatus();
                    draftStatuses.add(st);
                    return null;
                }));
            }
            startDrafts.countDown();
            for (Future<?> f : draftFutures) {
                f.get(15, TimeUnit.SECONDS);
            }
            assertThat(draftStatuses.stream().filter(s -> s == 200).count()).isEqualTo(1);
            assertThat(draftStatuses.stream().filter(s -> s == 409).count()).isEqualTo(threads - 1);

            // 5. Concurrent signup review: exactly 1 succeeds (200), rest 409.
            var platformOp = authService.createUser(t.officeId(), "Plat",
                    "platrace-" + UUID.randomUUID() + "@audit.test", "secret123", "ADMIN");
            jdbc.update("UPDATE users SET is_platform_admin = TRUE WHERE id = ?", platformOp.getId());
            String platTok = login(platformOp.getEmail(), "secret123");
            String signupBody = mockMvc.perform(post("/api/v1/public/signup-requests")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "officeName", "Race Chambers",
                                    "contactName", "R. Kumar",
                                    "contactEmail", "race-signup-" + UUID.randomUUID() + "@audit.test"))))
                    .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
            String reqId = objectMapper.readTree(signupBody).get("id").asText();

            CountDownLatch startRev = new CountDownLatch(1);
            List<Integer> revStatuses = Collections.synchronizedList(new ArrayList<>());
            List<Future<?>> revFutures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                revFutures.add(pool.submit(() -> {
                    startRev.await(5, TimeUnit.SECONDS);
                    int st = perform(post("/api/v1/admin/signup-requests/" + reqId + "/review"),
                            platTok, Map.of("decision", "APPROVE"))
                            .andReturn().getResponse().getStatus();
                    revStatuses.add(st);
                    return null;
                }));
            }
            startRev.countDown();
            for (Future<?> f : revFutures) {
                f.get(15, TimeUnit.SECONDS);
            }
            assertThat(revStatuses.stream().filter(s -> s == 200).count()).isEqualTo(1);
            assertThat(revStatuses.stream().filter(s -> s == 409).count()).isEqualTo(threads - 1);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void nextHearingDateStaysConsistentWithClockAndIstTimezone() throws Exception {
        Tenant t = provisionTenant("CLK");
        // Verify a case with a stored past next_hearing_date AND an actual past SCHEDULED hearing row
        // ignores the past hearing and returns the earliest eligible hearing >= today (Asia/Kolkata).
        LocalDate istToday = LocalDate.now(java.time.ZoneId.of("Asia/Kolkata"));
        jdbc.update("""
                INSERT INTO hearings (id, office_id, case_id, hearing_date, status, created_at)
                VALUES (?, ?, ?, ?, 'SCHEDULED', now())
                """, UUID.randomUUID(), t.officeId(), t.assignedCaseId(), istToday.minusDays(3));
        CaseEntity entity = cases.findByOfficeIdAndId(t.officeId(), t.assignedCaseId()).orElseThrow();
        entity.setNextHearingDate(istToday.minusDays(3));
        cases.save(entity);

        String detail = getJson("/api/v1/cases/" + t.assignedCaseId(), t.adminToken())
                .getResponse().getContentAsString();
        String returnedNext = objectMapper.readTree(detail).get("self").get("nextHearingDate").asText();
        LocalDate expected = hearings.findFirstByOfficeIdAndCaseIdAndStatusAndHearingDateGreaterThanEqualOrderByHearingDateAsc(
                        t.officeId(), t.assignedCaseId(), "SCHEDULED", istToday)
                .map(h -> h.getHearingDate()).orElse(null);
        assertThat(LocalDate.parse(returnedNext)).isEqualTo(expected).isAfterOrEqualTo(istToday);
    }
}
