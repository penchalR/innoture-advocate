package com.advocate.office;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

class OfficeSignupRequestTest extends AbstractApiTest {

    @Autowired JdbcTemplate jdbc;

    @Test
    void publicSignupQueuesPendingRequestForPlatformAdminReviewOnly() throws Exception {
        // Health probes work anonymously and stay decoupled from optional AI config.
        mockMvc.perform(get("/api/v1/health/live"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        mockMvc.perform(get("/api/v1/health/ready"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("READY"))
                .andExpect(jsonPath("$.database").value("UP"));

        String email = "newfirm-" + UUID.randomUUID() + "@example.test";
        Map<String, Object> body = Map.of(
                "officeName", "Fictional Chambers",
                "contactName", "A. Rao",
                "contactEmail", email,
                "phone", "9800000000",
                "state", "Andhra Pradesh",
                "notes", "District court pilot");

        // Anonymous submission queues a PENDING request.
        String resp = mockMvc.perform(post("/api/v1/public/signup-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        String id = objectMapper.readTree(resp).get("id").asText();

        // Duplicate PENDING request for same email (case-insensitive) conflicts.
        mockMvc.perform(post("/api/v1/public/signup-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "officeName", "Duplicate Chambers",
                                "contactName", "A. Rao",
                                "contactEmail", email.toUpperCase()))))
                .andExpect(status().isConflict());

        // Non-admins and regular office ADMIN (without is_platform_admin) cannot list or review.
        mockMvc.perform(get("/api/v1/admin/signup-requests")).andExpect(status().isUnauthorized());
        authed(get("/api/v1/admin/signup-requests"), advocateToken).andExpect(status().isForbidden());
        authed(get("/api/v1/admin/signup-requests"), assistantToken).andExpect(status().isForbidden());
        authed(get("/api/v1/admin/signup-requests"), adminToken).andExpect(status().isForbidden());
        perform(post("/api/v1/admin/signup-requests/" + id + "/review"), adminToken,
                Map.of("decision", "APPROVE")).andExpect(status().isForbidden());

        // Dedicated platform operator account can list and review.
        var platformOp = authService.createUser(OFFICE_ID, "Platform Operator",
                "plat-" + UUID.randomUUID() + "@example.test", "secret123", "ADMIN");
        jdbc.update("UPDATE users SET is_platform_admin = TRUE WHERE id = ?", platformOp.getId());
        String platformToken = login(platformOp.getEmail(), "secret123");

        String list = getJson("/api/v1/admin/signup-requests?status=PENDING", platformToken)
                .getResponse().getContentAsString();
        assertThat(list).contains(id);

        perform(post("/api/v1/admin/signup-requests/" + id + "/review"), platformToken,
                Map.of("decision", "MAYBE")).andExpect(status().isBadRequest());

        perform(post("/api/v1/admin/signup-requests/" + id + "/review"), platformToken,
                Map.of("decision", "REJECT", "reason", "Incomplete details"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.rejectionReason").value("Incomplete details"));

        // Reviewing again conflicts.
        perform(post("/api/v1/admin/signup-requests/" + id + "/review"), platformToken,
                Map.of("decision", "APPROVE")).andExpect(status().isConflict());

        // After rejection, a fresh request for the same email is allowed and can be approved.
        String secondResp = mockMvc.perform(post("/api/v1/public/signup-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        String secondId = objectMapper.readTree(secondResp).get("id").asText();
        perform(post("/api/v1/admin/signup-requests/" + secondId + "/review"), platformToken,
                Map.of("decision", "APPROVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }
}
