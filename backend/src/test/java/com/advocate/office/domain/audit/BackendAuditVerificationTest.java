package com.advocate.office.domain.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.advocate.office.AbstractApiTest;
import com.advocate.office.common.BusinessClock;
import com.advocate.office.domain.auth.Office;
import com.advocate.office.domain.auth.OfficeRepository;
import com.advocate.office.domain.document.DocumentService;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.EntityManagerFactory;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;

/**
 * Targeted audit verification suite covering:
 * - DEF-002 characterization (multi-office duplicate email login ambiguity — no identity model change)
 * - DEF-011 deterministic pagination tie-breakers for cases and clients
 * - DEF-014 bounded O(1) SQL statement count on GET /api/v1/cases across page sizes
 * - Concurrent document DELETE + approve and restore + purgeExpiredTrash races
 * - Full cross-module workflow consistency (office -> user -> client -> case -> hearing -> proceedings
 *   -> document -> approve -> diary/dashboard/audit -> close -> forbidden transition -> reopen)
 */
class BackendAuditVerificationTest extends AbstractApiTest {

    @Autowired OfficeRepository offices;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManagerFactory entityManagerFactory;
    @Autowired DocumentService documentService;

    private Office createOffice(String label) {
        Office o = new Office();
        o.setId(UUID.randomUUID());
        o.setName("Verify Office " + label);
        o.setCreatedAt(LocalDateTime.now());
        return offices.save(o);
    }

    @Test
    void def002DuplicateEmailAcrossOfficesFailsClosedWithoutOfficeId() throws Exception {
        Office officeA = createOffice("DUP-A");
        Office officeB = createOffice("DUP-B");
        String sharedEmail = "shared-" + UUID.randomUUID() + "@audit.test";

        var userA = authService.createUser(officeA.getId(), "User A", sharedEmail, "pass-office-A", "ADMIN");
        // Direct createUser for an existing global email across offices is blocked (must use verified invitation!).
        mockMvc.perform(post("/api/v1/auth/users")
                        .header("Authorization", "Bearer " + login(
                                authService.createUser(officeB.getId(), "Adm B",
                                        "admb-" + UUID.randomUUID() + "@audit.test", "secret123", "ADMIN").getEmail(),
                                "secret123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Spoofed", "email", sharedEmail,
                                "password", "pass-office-B", "role", "ADVOCATE"))))
                .andExpect(status().isConflict());

        // Simulate legacy pre-V12 unmerged conflicting duplicate-email rows with distinct password hashes.
        UUID userBId = UUID.randomUUID();
        String hashB = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode("pass-office-B");
        jdbc.update("""
                INSERT INTO users (id, office_id, full_name, email, password_hash, role, active, is_platform_admin, created_at, updated_at)
                VALUES (?, ?, 'User B', ?, ?, 'ADVOCATE', true, false, now(), now())
                """, userBId, officeB.getId(), sharedEmail.toLowerCase(), hashB);
        jdbc.update("UPDATE user_identities SET legacy_conflict = true WHERE id = ?", userA.getId());
        jdbc.update("""
                INSERT INTO user_identities (id, email, full_name, password_hash, active, is_platform_admin, token_version, legacy_conflict)
                VALUES (?, ?, 'User B', ?, true, false, 0, true)
                """, userBId, sharedEmail.toLowerCase(), hashB);
        jdbc.update("""
                INSERT INTO office_memberships (id, identity_id, office_id, legacy_user_id, role, active, token_version)
                VALUES (?, ?, ?, ?, 'ADVOCATE', true, 0)
                """, userBId, userBId, officeB.getId(), userBId);

        // Email-only login MUST fail closed with 409 ambiguous_account instead of picking lowest UUID.
        String ambigResp = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", sharedEmail, "password", "pass-office-A"))))
                .andExpect(status().isConflict())
                .andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(ambigResp).get("code").asText()).isEqualTo("ambiguous_account");

        // Explicit officeId authenticates the exact matching account in BOTH offices.
        String respA = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", sharedEmail, "password", "pass-office-A",
                                "officeId", officeA.getId().toString()))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String tokA = objectMapper.readTree(respA).get("token").asText();
        JsonNode meA = objectMapper.readTree(getJson("/api/v1/auth/me", tokA).getResponse().getContentAsString());
        assertThat(UUID.fromString(meA.get("id").asText())).isEqualTo(userA.getId());

        String respB = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", sharedEmail, "password", "pass-office-B",
                                "officeId", officeB.getId().toString()))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String tokB = objectMapper.readTree(respB).get("token").asText();
        JsonNode meB = objectMapper.readTree(getJson("/api/v1/auth/me", tokB).getResponse().getContentAsString());
        assertThat(UUID.fromString(meB.get("id").asText())).isEqualTo(userBId);

        // Cross-office password mismatch with explicit officeId returns 401.
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", sharedEmail, "password", "pass-office-A",
                                "officeId", officeB.getId().toString()))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void def011PaginationTieBreakersAreDeterministicForCasesAndClients() throws Exception {
        Office office = createOffice("TIE");
        var adm = authService.createUser(office.getId(), "Tie Admin",
                "tie-" + UUID.randomUUID() + "@audit.test", "secret123", "ADMIN");
        String tok = login(adm.getEmail(), "secret123");

        String courtResp = perform(post("/api/v1/reference/courts"), tok,
                Map.of("name", "Tie Court", "location", "AP")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        UUID courtId = UUID.fromString(objectMapper.readTree(courtResp).get("id").asText());

        // Create 7 clients with identical fullName and 7 cases with forced identical created_at.
        List<UUID> clientIds = new ArrayList<>();
        List<UUID> caseIds = new ArrayList<>();
        Timestamp tiedTs = Timestamp.valueOf("2026-06-15 10:00:00");
        for (int i = 0; i < 7; i++) {
            String cr = perform(post("/api/v1/clients"), tok,
                    Map.of("fullName", "Same Name", "mobile", "900000000" + i))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            clientIds.add(UUID.fromString(objectMapper.readTree(cr).get("id").asText()));

            String cs = perform(post("/api/v1/cases"), tok, Map.of(
                    "caseNumber", "TIE-" + i, "title", "Tied Case " + i, "courtId", courtId.toString()))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            UUID caseId = UUID.fromString(objectMapper.readTree(cs).get("id").asText());
            caseIds.add(caseId);
            jdbc.update("UPDATE cases SET created_at = ? WHERE id = ?", tiedTs, caseId);
        }

        // Paginate cases size=3 across 3 pages -> exact desc UUID order, zero duplicates, zero gaps.
        List<UUID> pagedCases = new ArrayList<>();
        for (int page = 0; page < 3; page++) {
            JsonNode node = objectMapper.readTree(getJson("/api/v1/cases?page=" + page + "&size=3", tok)
                    .getResponse().getContentAsString());
            assertThat(node.get("totalElements").asLong()).isEqualTo(7);
            for (JsonNode row : node.get("content")) {
                pagedCases.add(UUID.fromString(row.get("id").asText()));
            }
        }
        List<UUID> expectedCaseOrder = caseIds.stream()
                .sorted(Comparator.comparing(UUID::toString).reversed()).toList();
        assertThat(pagedCases).hasSize(7);
        assertThat(new HashSet<>(pagedCases)).isEqualTo(new HashSet<>(caseIds));
        // PostgreSQL orders UUIDs lexicographically (lowercase hex) which matches UUID::toString.
        assertThat(pagedCases).isEqualTo(expectedCaseOrder);

        // Paginate clients size=3 across 3 pages -> exact asc UUID order, zero duplicates, zero gaps.
        // Note: GET /api/v1/clients returns a bare JSON array (List<ClientView>).
        List<UUID> pagedClients = new ArrayList<>();
        for (int page = 0; page < 3; page++) {
            JsonNode node = objectMapper.readTree(getJson("/api/v1/clients?page=" + page + "&size=3", tok)
                    .getResponse().getContentAsString());
            assertThat(node.isArray()).isTrue();
            for (JsonNode row : node) {
                pagedClients.add(UUID.fromString(row.get("id").asText()));
            }
        }
        List<UUID> expectedClientOrder = clientIds.stream()
                .sorted(Comparator.comparing(UUID::toString)).toList();
        assertThat(pagedClients).hasSize(7);
        assertThat(new HashSet<>(pagedClients)).isEqualTo(new HashSet<>(clientIds));
        assertThat(pagedClients).isEqualTo(expectedClientOrder);
    }

    @Test
    void def014CasesListQueryCountIsBoundedAcrossPageSizes() throws Exception {
        Office office = createOffice("PERF");
        var adm = authService.createUser(office.getId(), "Perf Admin",
                "perf-" + UUID.randomUUID() + "@audit.test", "secret123", "ADMIN");
        var adv = authService.createUser(office.getId(), "Perf Adv",
                "perf-adv-" + UUID.randomUUID() + "@audit.test", "secret123", "ADVOCATE");
        String tok = login(adm.getEmail(), "secret123");

        String courtResp = perform(post("/api/v1/reference/courts"), tok,
                Map.of("name", "Perf Court", "location", "AP")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        UUID courtId = UUID.fromString(objectMapper.readTree(courtResp).get("id").asText());

        for (int i = 0; i < 12; i++) {
            String cr = perform(post("/api/v1/clients"), tok,
                    Map.of("fullName", "Client " + i, "mobile", "91000000" + String.format("%02d", i)))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            UUID clientId = UUID.fromString(objectMapper.readTree(cr).get("id").asText());

            String cs = perform(post("/api/v1/cases"), tok, Map.of(
                    "caseNumber", "PERF-" + i, "title", "Perf Case " + i,
                    "courtId", courtId.toString(), "clientId", clientId.toString(),
                    "assignedAdvocateId", adv.getId().toString(),
                    "firstHearingDate", BusinessClock.today().plusDays(i + 1).toString()))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            UUID caseId = UUID.fromString(objectMapper.readTree(cs).get("id").asText());
            UUID hearingId = objectMapper.readTree(getJson("/api/v1/cases/" + caseId, tok)
                    .getResponse().getContentAsString()).get("hearings").get(0).get("id").asText()
                    .transform(UUID::fromString);
            perform(post("/api/v1/hearings/" + hearingId + "/proceedings"), tok, Map.of(
                    "proceedings", "Heard", "outcome", "ADJOURNED",
                    "nextHearingDate", BusinessClock.today().plusDays(i + 10).toString(),
                    "filingDeadline", BusinessClock.today().plusDays(i + 5).toString()))
                    .andExpect(status().isOk());
        }

        Statistics stats = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        stats.setStatisticsEnabled(true);

        // Warmup
        getJson("/api/v1/cases?size=2", tok);

        stats.clear();
        JsonNode smallPage = objectMapper.readTree(getJson("/api/v1/cases?size=2", tok)
                .getResponse().getContentAsString());
        long statementsFor2 = stats.getPrepareStatementCount();

        stats.clear();
        JsonNode largePage = objectMapper.readTree(getJson("/api/v1/cases?size=12", tok)
                .getResponse().getContentAsString());
        long statementsFor12 = stats.getPrepareStatementCount();

        assertThat(smallPage.get("content")).hasSize(2);
        assertThat(largePage.get("content")).hasSize(12);
        // Verify filingDeadline and nextHearingDate populated correctly on batched rows.
        for (JsonNode row : largePage.get("content")) {
            assertThat(row.get("clientName").asText()).startsWith("Client ");
            assertThat(row.get("assignedAdvocate").asText()).isEqualTo("Perf Adv");
            assertThat(row.get("nextHearingDate").isNull()).isFalse();
            assertThat(row.get("filingDeadline").isNull()).isFalse();
        }
        // O(1) query count: 12 rows must execute the exact same number of statements as 2 rows.
        assertThat(statementsFor12).isEqualTo(statementsFor2);
        assertThat(statementsFor12).isLessThanOrEqualTo(15);
    }

    @Test
    void concurrentDocumentDeleteApproveAndRestorePurgeMaintainConsistentState() throws Exception {
        Office office = createOffice("DOCRACE");
        var adm = authService.createUser(office.getId(), "Doc Admin",
                "docrace-" + UUID.randomUUID() + "@audit.test", "secret123", "ADMIN");
        String tok = login(adm.getEmail(), "secret123");

        String courtResp = perform(post("/api/v1/reference/courts"), tok,
                Map.of("name", "Doc Race Court", "location", "AP")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        UUID courtId = UUID.fromString(objectMapper.readTree(courtResp).get("id").asText());
        String cs = perform(post("/api/v1/cases"), tok, Map.of(
                "caseNumber", "DOCRACE-1", "title", "Doc Race Case", "courtId", courtId.toString()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        UUID caseId = UUID.fromString(objectMapper.readTree(cs).get("id").asText());

        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            // 1. Concurrent DELETE + approve across 6 docs: zero 500s; valid outcomes are 200 or 404.
            for (int i = 0; i < 6; i++) {
                String docResp = mockMvc.perform(multipart("/api/v1/cases/" + caseId + "/documents")
                                .file(new MockMultipartFile("file", "race-" + i + ".txt", "text/plain",
                                        ("Doc " + i).getBytes(StandardCharsets.UTF_8)))
                                .header("Authorization", "Bearer " + tok))
                        .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
                UUID docId = UUID.fromString(objectMapper.readTree(docResp).get("id").asText());

                CountDownLatch latch = new CountDownLatch(1);
                List<Integer> statuses = Collections.synchronizedList(new ArrayList<>());
                Future<?> fDel = pool.submit(() -> {
                    latch.await(5, TimeUnit.SECONDS);
                    statuses.add(authed(delete("/api/v1/documents/" + docId), tok)
                            .andReturn().getResponse().getStatus());
                    return null;
                });
                Future<?> fApp = pool.submit(() -> {
                    latch.await(5, TimeUnit.SECONDS);
                    statuses.add(authed(post("/api/v1/documents/" + docId + "/approve"), tok)
                            .andReturn().getResponse().getStatus());
                    return null;
                });
                latch.countDown();
                fDel.get(10, TimeUnit.SECONDS);
                fApp.get(10, TimeUnit.SECONDS);

                assertThat(statuses).allMatch(s -> s == 200 || s == 404);
                // Document is always soft-deleted after DELETE returns 200.
                Integer trashed = jdbc.queryForObject(
                        "SELECT count(*) FROM documents WHERE id = ? AND deleted_at IS NOT NULL",
                        Integer.class, docId);
                assertThat(trashed).isEqualTo(1);
                // Active listing must not expose the deleted document.
                String activeList = getJson("/api/v1/cases/" + caseId + "/documents", tok)
                        .getResponse().getContentAsString();
                assertThat(activeList).doesNotContain(docId.toString());
            }

            // 2. Non-expired trash is untouched by purgeExpiredTrash and can be restored.
            String keptDocResp = mockMvc.perform(multipart("/api/v1/cases/" + caseId + "/documents")
                            .file(new MockMultipartFile("file", "keep.txt", "text/plain",
                                    "Keep".getBytes(StandardCharsets.UTF_8)))
                            .header("Authorization", "Bearer " + tok))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            UUID keptDocId = UUID.fromString(objectMapper.readTree(keptDocResp).get("id").asText());
            authed(delete("/api/v1/documents/" + keptDocId), tok).andExpect(status().isOk());
            assertThat(documentService.purgeExpiredTrash(office.getId(), LocalDateTime.now())).isZero();
            authed(post("/api/v1/documents/" + keptDocId + "/restore"), tok).andExpect(status().isOk());

            // 3. Expired trash: concurrent restore + purgeExpiredTrash never yields 500 and never leaves
            //    an expired document resurrected (restore must reject expired retention with 409).
            String expDocResp = mockMvc.perform(multipart("/api/v1/cases/" + caseId + "/documents")
                            .file(new MockMultipartFile("file", "exp.txt", "text/plain",
                                    "Expired".getBytes(StandardCharsets.UTF_8)))
                            .header("Authorization", "Bearer " + tok))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            UUID expDocId = UUID.fromString(objectMapper.readTree(expDocResp).get("id").asText());
            authed(delete("/api/v1/documents/" + expDocId), tok).andExpect(status().isOk());
            jdbc.update("UPDATE documents SET purge_after = now() - interval '1 minute' WHERE id = ?", expDocId);

            CountDownLatch latch = new CountDownLatch(1);
            Future<Integer> fRestore = pool.submit(() -> {
                latch.await(5, TimeUnit.SECONDS);
                return authed(post("/api/v1/documents/" + expDocId + "/restore"), tok)
                        .andReturn().getResponse().getStatus();
            });
            Future<Integer> fPurge = pool.submit(() -> {
                latch.await(5, TimeUnit.SECONDS);
                return documentService.purgeExpiredTrash(office.getId(), LocalDateTime.now().plusSeconds(1));
            });
            latch.countDown();
            int restoreStatus = fRestore.get(10, TimeUnit.SECONDS);
            int purgedCount = fPurge.get(10, TimeUnit.SECONDS);

            assertThat(restoreStatus).isIn(404, 409);
            assertThat(purgedCount).isEqualTo(1);
            Integer remaining = jdbc.queryForObject("SELECT count(*) FROM documents WHERE id = ?",
                    Integer.class, expDocId);
            assertThat(remaining).isZero();
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void fullCrossModuleWorkflowMaintainsConsistencyAcrossCaseDiaryDashboardDocumentsAndAudit() throws Exception {
        Office office = createOffice("E2E");
        var adm = authService.createUser(office.getId(), "E2E Admin",
                "e2e-adm-" + UUID.randomUUID() + "@audit.test", "secret123", "ADMIN");
        var adv = authService.createUser(office.getId(), "E2E Advocate",
                "e2e-adv-" + UUID.randomUUID() + "@audit.test", "secret123", "ADVOCATE");
        var asst = authService.createUser(office.getId(), "E2E Assistant",
                "e2e-asst-" + UUID.randomUUID() + "@audit.test", "secret123", "ASSISTANT");
        String admTok = login(adm.getEmail(), "secret123");
        String advTok = login(adv.getEmail(), "secret123");
        String asstTok = login(asst.getEmail(), "secret123");

        String courtResp = perform(post("/api/v1/reference/courts"), admTok,
                Map.of("name", "District Court Vijayawada", "location", "AP")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        UUID courtId = UUID.fromString(objectMapper.readTree(courtResp).get("id").asText());

        String clientResp = perform(post("/api/v1/clients"), admTok,
                Map.of("fullName", "Smt. Lakshmi Devi", "mobile", "9876543210")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        UUID clientId = UUID.fromString(objectMapper.readTree(clientResp).get("id").asText());

        LocalDate today = BusinessClock.today();
        LocalDate nextDate = today.plusDays(14);

        // Register case assigned to ADVOCATE with hearing today.
        String caseResp = perform(post("/api/v1/cases"), admTok, Map.of(
                "caseNumber", "OS 42/2026", "title", "Lakshmi vs Rao",
                "courtId", courtId.toString(), "clientId", clientId.toString(),
                "assignedAdvocateId", adv.getId().toString(),
                "firstHearingDate", today.toString()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        UUID caseId = UUID.fromString(objectMapper.readTree(caseResp).get("id").asText());

        // Assistant can view and upload, cannot approve/delete/export.
        authed(get("/api/v1/cases/" + caseId), asstTok).andExpect(status().isOk());
        String docResp = mockMvc.perform(multipart("/api/v1/cases/" + caseId + "/documents")
                        .file(new MockMultipartFile("file", "plaint.txt", "text/plain",
                                "Plaint claim amount Rs. 500000 in Telugu: తెలుగు".getBytes(StandardCharsets.UTF_8)))
                        .header("Authorization", "Bearer " + asstTok))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        UUID docId = UUID.fromString(objectMapper.readTree(docResp).get("id").asText());
        authed(post("/api/v1/documents/" + docId + "/approve"), asstTok).andExpect(status().isForbidden());
        authed(get("/api/v1/documents/" + docId + "/export-link"), asstTok).andExpect(status().isForbidden());
        authed(delete("/api/v1/documents/" + docId), asstTok).andExpect(status().isForbidden());

        // Assigned advocate approves document and records proceedings with next hearing.
        authed(post("/api/v1/documents/" + docId + "/approve"), advTok).andExpect(status().isOk());
        UUID hearingId = UUID.fromString(objectMapper.readTree(getJson("/api/v1/cases/" + caseId, advTok)
                .getResponse().getContentAsString()).get("hearings").get(0).get("id").asText());
        perform(post("/api/v1/hearings/" + hearingId + "/proceedings"), advTok, Map.of(
                "proceedings", "Notice served, adjourned for counter",
                "outcome", "ADJOURNED", "nextHearingDate", nextDate.toString()))
                .andExpect(status().isOk());

        // Verify diary, dashboard, and case agree on the next hearing.
        JsonNode detailOpen = objectMapper.readTree(getJson("/api/v1/cases/" + caseId, admTok)
                .getResponse().getContentAsString());
        assertThat(detailOpen.get("self").get("nextHearingDate").asText()).isEqualTo(nextDate.toString());
        assertThat(detailOpen.get("hearings")).hasSize(2);
        String diaryNext = getJson("/api/v1/diary?date=" + nextDate, admTok).getResponse().getContentAsString();
        assertThat(diaryNext).contains("OS 42/2026");
        JsonNode dashOpen = objectMapper.readTree(getJson("/api/v1/dashboard", admTok)
                .getResponse().getContentAsString());
        assertThat(dashOpen.get("activeCases").asLong()).isEqualTo(1);

        // Close case: nextHearingDate becomes null; dashboard activeCases drops to 0.
        perform(patch("/api/v1/cases/" + caseId + "/status"), admTok,
                Map.of("status", "CLOSED", "remarks", "Settled")).andExpect(status().isOk());
        JsonNode detailClosed = objectMapper.readTree(getJson("/api/v1/cases/" + caseId, admTok)
                .getResponse().getContentAsString());
        assertThat(detailClosed.get("self").get("status").asText()).isEqualTo("CLOSED");
        assertThat(detailClosed.get("self").get("nextHearingDate").isNull()).isTrue();
        JsonNode dashClosed = objectMapper.readTree(getJson("/api/v1/dashboard", admTok)
                .getResponse().getContentAsString());
        assertThat(dashClosed.get("activeCases").asLong()).isEqualTo(0);

        // Forbidden transition CLOSED -> STAYED rejected with 400 and status unchanged.
        perform(patch("/api/v1/cases/" + caseId + "/status"), admTok,
                Map.of("status", "STAYED")).andExpect(status().isBadRequest());
        assertThat(jdbc.queryForObject("SELECT status FROM cases WHERE id = ?", String.class, caseId))
                .isEqualTo("CLOSED");

        // Reopen CLOSED -> ACTIVE: history, approved doc, and future hearing date remain intact.
        perform(patch("/api/v1/cases/" + caseId + "/status"), admTok,
                Map.of("status", "ACTIVE", "remarks", "Review petition")).andExpect(status().isOk());
        JsonNode detailReopened = objectMapper.readTree(getJson("/api/v1/cases/" + caseId, admTok)
                .getResponse().getContentAsString());
        assertThat(detailReopened.get("self").get("status").asText()).isEqualTo("ACTIVE");
        assertThat(detailReopened.get("self").get("nextHearingDate").asText()).isEqualTo(nextDate.toString());
        assertThat(detailReopened.get("hearings")).hasSize(2);
        assertThat(detailReopened.get("documents")).hasSize(1);
        assertThat(detailReopened.get("latestProceedings").get("proceedings").asText())
                .contains("Notice served");

        // Verify audit trail captured case, hearing, and document actions.
        List<String> actions = jdbc.queryForList(
                "SELECT action FROM audit_log WHERE office_id = ?", String.class, office.getId());
        assertThat(Set.copyOf(actions)).contains("create", "upload", "approve", "record", "status_change");
    }
}
