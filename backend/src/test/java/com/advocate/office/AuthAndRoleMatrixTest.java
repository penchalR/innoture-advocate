package com.advocate.office;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** Login behaviour and spot-checks of the docs/02-architecture.md role matrix. */
class AuthAndRoleMatrixTest extends AbstractApiTest {

    @Test
    void loginRejectsWrongPasswordAndAnonymousAccessIsDenied() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", "admin@demo.in", "password", "wrong"))))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/cases"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void assistantCannotManageUsersOrReferenceData() throws Exception {
        Map<String, Object> user = Map.of("fullName", "Someone", "email",
                "someone-" + UUID.randomUUID() + "@demo.in", "password", "secret123", "role", "ADVOCATE");
        perform(post("/api/v1/auth/users"), assistantToken, user).andExpect(status().isForbidden());
        perform(post("/api/v1/reference/courts"), assistantToken, Map.of("name", "Nope Court"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanCreateUsersAndDuplicateEmailConflicts() throws Exception {
        String email = "newadv-" + UUID.randomUUID() + "@demo.in";
        Map<String, Object> user = Map.of("fullName", "New Advocate", "email", email,
                "password", "secret123", "role", "ADVOCATE");
        perform(post("/api/v1/auth/users"), adminToken, user).andExpect(status().isOk());
        perform(post("/api/v1/auth/users"), adminToken, user).andExpect(status().isConflict());
    }

    @Test
    void assistantCannotScheduleOrRescheduleHearings() throws Exception {
        UUID courtId = createCourt("Assistant Role Court");
        UUID caseId = createCase(adminToken, courtId, LocalDate.now().plusDays(10), null);
        Map<String, Object> schedule = new HashMap<>();
        schedule.put("hearingDate", LocalDate.now().plusDays(11).toString());
        schedule.put("hearingPurposeId", PURPOSE_APPEARANCE.toString());
        perform(post("/api/v1/cases/" + caseId + "/hearings"), assistantToken, schedule)
                .andExpect(status().isForbidden());

        Map<String, Object> reschedule = Map.of("hearingDate", LocalDate.now().plusDays(12).toString(),
                "reason", "court holiday");
        // Hearing id must exist; use the hearing created with the case via the diary endpoint.
        String diary = getJson("/api/v1/diary?date=" + LocalDate.now().plusDays(10), adminToken)
                .getResponse().getContentAsString();
        String hearingId = objectMapper.readTree(diary).get("items").get(0).get("hearingId").asText();
        perform(post("/api/v1/hearings/" + hearingId + "/reschedule"), assistantToken, reschedule)
                .andExpect(status().isForbidden());
    }

    @Test
    void onlyAdminChangesCaseStatusAndAdvocateEdsitsOnlyAssignedCases() throws Exception {
        UUID courtId = createCourt("Role Matrix Court");
        UUID assignedId = createCase(adminToken, courtId, null, advocateUserId);
        UUID unassignedId = createCase(adminToken, courtId, null, null);

        // ADVOCATE cannot reopen/dispose and cannot edit a case that is not assigned.
        perform(patch("/api/v1/cases/" + assignedId + "/status"), advocateToken,
                        Map.of("status", "DISPOSED", "remarks", "admin only"))
                .andExpect(status().isForbidden());
        Map<String, Object> edit = Map.of("remarks", "advocate attempt");
        perform(put("/api/v1/cases/" + unassignedId), advocateToken, edit).andExpect(status().isForbidden());
        perform(put("/api/v1/cases/" + assignedId), advocateToken, edit).andExpect(status().isOk());

        // ASSISTANT may edit only permitted fields: remarks is permitted, case number is ignored.
        Map<String, Object> assistantEdit = Map.of("remarks", "clerk update", "caseNumber", "HACKED-1");
        perform(put("/api/v1/cases/" + unassignedId), assistantToken, assistantEdit).andExpect(status().isOk());
        String detail = getJson("/api/v1/cases/" + unassignedId, adminToken).getResponse().getContentAsString();
        assertThat(objectMapper.readTree(detail).get("self").get("caseNumber").asText())
                .doesNotStartWith("HACKED");

        perform(patch("/api/v1/cases/" + unassignedId + "/status"), adminToken,
                        Map.of("status", "DISPOSED", "remarks", "disposed by admin"))
                .andExpect(status().isOk());
    }

    @Test
    void advocateCaseListOnlyContainsAssignedCases() throws Exception {
        UUID courtId = createCourt("Advocate Visibility Court");
        UUID assignedId = createCase(adminToken, courtId, null, advocateUserId);
        UUID otherId = createCase(adminToken, courtId, null, null);

        String list = getJson("/api/v1/cases?size=200", advocateToken).getResponse().getContentAsString();
        String assignedRef = objectMapper.readTree(getJson("/api/v1/cases/" + assignedId, adminToken)
                .getResponse().getContentAsString()).get("self").get("internalRef").asText();
        String otherRef = objectMapper.readTree(getJson("/api/v1/cases/" + otherId, adminToken)
                .getResponse().getContentAsString()).get("self").get("internalRef").asText();
        assertThat(list).contains(assignedRef);
        assertThat(list).doesNotContain(otherRef);

        // Admin and assistant see both.
        String adminList = getJson("/api/v1/cases?size=200", adminToken).getResponse().getContentAsString();
        assertThat(adminList).contains(assignedRef).contains(otherRef);
    }

    @Test
    void accessSyncIsAdminOnlyAndDeactivationInvalidatesTokens() throws Exception {
        var staff = authService.createUser(OFFICE_ID, "Access test", UUID.randomUUID() + "@innoture.co.in",
                "test-only", "ASSISTANT");
        String token = login(staff.getEmail(), "test-only");
        String uri = "/api/v1/auth/users/" + staff.getId();
        perform(post(uri + "/web-access"), token, Map.of()).andExpect(status().isForbidden());
        perform(post(uri + "/web-access"), adminToken, Map.of()).andExpect(status().isOk());
        perform(patch(uri), adminToken, Map.of("active", false)).andExpect(status().isOk());
        perform(post(uri + "/web-access"), token, Map.of()).andExpect(status().isUnauthorized());
    }

    @Test
    void roleChangeInvalidatesExistingJwtAndProtectedResponsesDisableCaching() throws Exception {
        var staff = authService.createUser(OFFICE_ID, "Role change test",
                "rolechange-" + UUID.randomUUID() + "@demo.in", "secret123", "ADVOCATE");
        String oldToken = login(staff.getEmail(), "secret123");
        String meBefore = getJson("/api/v1/auth/me", oldToken).getResponse().getHeader("Cache-Control");
        assertThat(meBefore).contains("no-store");

        // Demote ADVOCATE to ASSISTANT; the previously issued JWT must immediately stop working.
        perform(patch("/api/v1/auth/users/" + staff.getId()), adminToken, Map.of("role", "ASSISTANT"))
                .andExpect(status().isOk());
        authed(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/auth/me"), oldToken)
                .andExpect(status().isUnauthorized());

        // Fresh login issues a token carrying the updated role.
        String newToken = login(staff.getEmail(), "secret123");
        String meAfter = getJson("/api/v1/auth/me", newToken).getResponse().getContentAsString();
        assertThat(objectMapper.readTree(meAfter).get("role").asText()).isEqualTo("ASSISTANT");
    }

    @Test
    void malformedJsonAndInvalidUuidDoNotLeakInternalClassNames() throws Exception {
        String malformed = mockMvc.perform(post("/api/v1/cases")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not-json"))
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString();
        assertThat(malformed).contains("validation_error").doesNotContain("com.advocate").doesNotContain("jackson");

        String badUuid = mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/api/v1/cases/not-a-uuid")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString();
        assertThat(badUuid).contains("validation_error").doesNotContain("java.util.UUID");
    }

    @Test
    void invalidTaskAndHearingFieldsReturnSafeActionableErrors() throws Exception {
        UUID caseId = createCase(adminToken, createCourt("Date validation court"), null, null);
        String endpoint = "/api/v1/cases/" + caseId + "/hearings";
        perform(post("/api/v1/tasks"), adminToken, Map.of("title", "Fictional task", "dueDate", "31/01/2027"))
                .andExpect(status().isBadRequest())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.message")
                        .value("dueDate: Enter a valid calendar date (YYYY-MM-DD)"));
        perform(post(endpoint), adminToken, Map.of("hearingDate", "2027-13-01"))
                .andExpect(status().isBadRequest())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.message")
                        .value("hearingDate: Enter a valid calendar date (YYYY-MM-DD)"));
        perform(post("/api/v1/tasks"), adminToken, Map.of("title", "Fictional task", "assignedToId", "bad-id"))
                .andExpect(status().isBadRequest())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.message")
                        .value("assignedToId: Choose a valid option"));

        String date = LocalDate.now().plusDays(18).toString();
        perform(post("/api/v1/tasks"), adminToken, Map.of("title", "Fictional valid task", "caseId", caseId, "dueDate", date))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.dueDate").value(date));
        perform(post(endpoint), adminToken, Map.of("hearingDate", date))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.hearingDate").value(date));
    }

    @Test
    void repeatedFailedLoginsTriggerRateLimitAndCaseUpdateEnforcesOptimisticLock() throws Exception {
        String email = "bruteforce-" + UUID.randomUUID() + "@example.test";
        for (int i = 0; i < 10; i++) {
            mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("email", email, "password", "wrong"))))
                    .andExpect(status().isUnauthorized());
        }
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", "wrong"))))
                .andExpect(status().isTooManyRequests())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .jsonPath("$.code").value("rate_limited"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .jsonPath("$.retryable").value(true));

        UUID courtId = createCourt("Lock Court");
        UUID caseId = createCase(adminToken, courtId, null, null);
        String ok = perform(put("/api/v1/cases/" + caseId), adminToken,
                Map.of("remarks", "v1", "expectedVersionLock", 0))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(ok).get("versionLock").asInt()).isEqualTo(1);

        // Stale update with old versionLock=0 fails with 409 Conflict.
        perform(put("/api/v1/cases/" + caseId), adminToken,
                Map.of("remarks", "stale overwrite", "expectedVersionLock", 0))
                .andExpect(status().isConflict());
    }
}
