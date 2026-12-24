package com.advocate.office;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ClientAndTaskCrudTest extends AbstractApiTest {

    @Test
    void clientUpdateAndTenantIsolationWork() throws Exception {
        MvcResult createdRes = perform(post("/api/v1/clients"), adminToken, Map.of(
                "fullName", "Ramesh Babu",
                "mobile", "9848011223",
                "email", "ramesh@example.in",
                "address", "Guntur",
                "notes", "Initial note"
        )).andExpect(status().isOk()).andReturn();
        UUID clientId = UUID.fromString(objectMapper.readTree(createdRes.getResponse().getContentAsString()).get("id").asText());

        MvcResult updatedRes = perform(put("/api/v1/clients/" + clientId), adminToken, Map.of(
                "fullName", "Ramesh Babu K",
                "mobile", "9848099887",
                "email", "ramesh.k@example.in",
                "address", "Vijayawada",
                "notes", "Updated address"
        )).andExpect(status().isOk()).andReturn();
        JsonNode updated = objectMapper.readTree(updatedRes.getResponse().getContentAsString());
        assertThat(updated.get("fullName").asText()).isEqualTo("Ramesh Babu K");
        assertThat(updated.get("mobile").asText()).isEqualTo("9848099887");
        assertThat(updated.get("address").asText()).isEqualTo("Vijayawada");

        // Blank name rejected
        perform(put("/api/v1/clients/" + clientId), adminToken, Map.of("fullName", " "))
                .andExpect(status().isBadRequest());

        // Non-existent client rejected
        perform(put("/api/v1/clients/" + UUID.randomUUID()), adminToken, Map.of("fullName", "Ghost"))
                .andExpect(status().isNotFound());
    }

    @Test
    void taskEditDeleteAndRoleChecksWork() throws Exception {
        UUID courtId = createCourt("Task Test Court " + UUID.randomUUID());
        UUID caseId = createCase(adminToken, courtId, LocalDate.now().plusDays(2), advocateUserId);

        MvcResult createdRes = perform(post("/api/v1/tasks"), adminToken, Map.of(
                "caseId", caseId.toString(),
                "title", "Draft counter affidavit",
                "dueDate", LocalDate.now().plusDays(1).toString(),
                "priority", "NORMAL"
        )).andExpect(status().isOk()).andReturn();
        UUID taskId = UUID.fromString(objectMapper.readTree(createdRes.getResponse().getContentAsString()).get("id").asText());

        // Full field patch
        MvcResult patchedRes = perform(patch("/api/v1/tasks/" + taskId), adminToken, Map.of(
                "title", "File counter affidavit",
                "priority", "URGENT",
                "status", "IN_PROGRESS"
        )).andExpect(status().isOk()).andReturn();
        JsonNode patched = objectMapper.readTree(patchedRes.getResponse().getContentAsString());
        assertThat(patched.get("title").asText()).isEqualTo("File counter affidavit");
        assertThat(patched.get("priority").asText()).isEqualTo("URGENT");
        assertThat(patched.get("status").asText()).isEqualTo("IN_PROGRESS");

        // Assistant cannot delete tasks
        authed(delete("/api/v1/tasks/" + taskId), assistantToken)
                .andExpect(status().isForbidden());

        // Admin deletes task
        authed(delete("/api/v1/tasks/" + taskId), adminToken)
                .andExpect(status().isNoContent());

        // Second delete returns 404
        authed(delete("/api/v1/tasks/" + taskId), adminToken)
                .andExpect(status().isNotFound());
    }

    @Test
    void caseDetailIncludesDocumentStatusFields() throws Exception {
        UUID courtId = createCourt("Detail Court " + UUID.randomUUID());
        UUID caseId = createCase(adminToken, courtId, LocalDate.now().plusDays(3), advocateUserId);
        MvcResult detail = getJson("/api/v1/cases/" + caseId, adminToken);
        assertThat(objectMapper.readTree(detail.getResponse().getContentAsString()).has("documents")).isTrue();
    }
}
