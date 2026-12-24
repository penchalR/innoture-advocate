package com.advocate.office;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.advocate.office.domain.auth.Office;
import com.advocate.office.domain.auth.OfficeRepository;
import com.advocate.office.domain.workspace.SourceRefValidator;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;

class WorkspaceDraftAndSummaryTest extends AbstractApiTest {

    @Autowired OfficeRepository offices;

    @Test
    void starterTemplatesAreExplicitlyMarkedUnapprovedAndAmountCheckerFlagsDiscrepancies() throws Exception {
        String json = getJson("/api/v1/templates", adminToken).getResponse().getContentAsString();
        var templates = objectMapper.readTree(json);
        assertThat(templates.size()).isGreaterThanOrEqualTo(2);
        assertThat(json).contains("UNAPPROVED_STARTER").contains("District Courts - Andhra Pradesh")
                .contains("AFFIDAVIT").contains("LEGAL_NOTICE");

        var unmatched = SourceRefValidator.findUnmatchedAmountsOrYears(
                "Paid INR 12,450 on 4 March 2025.",
                "Paid INR 12,450 and also INR 25,000 in 2025 and 2026.");
        assertThat(unmatched).contains("25000", "2026").doesNotContain("12450", "2025");
    }

    @Test
    void draftsAndSummariesEnforceCitationsOptimisticLockingSectionsRolesAndTenantIsolation() throws Exception {
        UUID courtId = createCourt("Workspace Court");
        UUID assignedCase = createCase(adminToken, courtId, null, advocateUserId);
        UUID otherCase = createCase(adminToken, courtId, null, null);

        // Upload & extract a 2-paragraph source document on assignedCase.
        var up = mockMvc.perform(multipart("/api/v1/cases/" + assignedCase + "/documents")
                        .file(new MockMultipartFile("file", "src.txt", "text/plain",
                                "Para one.\n\nPara two.".getBytes(StandardCharsets.UTF_8)))
                        .header("Authorization", "Bearer " + advocateToken))
                .andExpect(status().isOk()).andReturn();
        String docId = objectMapper.readTree(up.getResponse().getContentAsString()).get("id").asText();
        authed(post("/api/v1/documents/" + docId + "/extract"), advocateToken).andExpect(status().isOk());

        // Upload a doc on otherCase for cross-case citation denial.
        var otherUp = mockMvc.perform(multipart("/api/v1/cases/" + otherCase + "/documents")
                        .file(new MockMultipartFile("file", "other.txt", "text/plain",
                                "Other case.".getBytes(StandardCharsets.UTF_8)))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andReturn();
        String otherDocId = objectMapper.readTree(otherUp.getResponse().getContentAsString()).get("id").asText();

        // Unknown source ID, out-of-range paragraph, and cross-case source ID all fail with 400.
        perform(post("/api/v1/drafts"), advocateToken, Map.of(
                "caseId", assignedCase.toString(), "docType", "AFFIDAVIT", "language", "en",
                "title", "Bad ref", "sourceRefs", List.of(Map.of("documentId", UUID.randomUUID().toString()))))
                .andExpect(status().isBadRequest());
        perform(post("/api/v1/drafts"), advocateToken, Map.of(
                "caseId", assignedCase.toString(), "docType", "AFFIDAVIT", "language", "en",
                "title", "Out of range", "sourceRefs", List.of(Map.of(
                        "documentId", docId, "locationType", "PARAGRAPH", "locationIndex", 9))))
                .andExpect(status().isBadRequest());
        perform(post("/api/v1/drafts"), advocateToken, Map.of(
                "caseId", assignedCase.toString(), "docType", "AFFIDAVIT", "language", "en",
                "title", "Cross case ref", "sourceRefs", List.of(Map.of("documentId", otherDocId))))
                .andExpect(status().isBadRequest());

        // Valid draft creation with valid citation.
        var created = perform(post("/api/v1/drafts"), advocateToken, Map.of(
                "caseId", assignedCase.toString(),
                "templateId", "d0000000-0000-0000-0000-000000000001",
                "docType", "AFFIDAVIT", "language", "en", "title", "Starter Affidavit",
                "sections", List.of(
                        Map.of("key", "heading", "heading", "Heading", "content", "Original heading"),
                        Map.of("key", "facts", "heading", "Facts", "content", "Original facts")),
                "sourceRefs", List.of(Map.of("documentId", docId, "locationType", "PARAGRAPH", "locationIndex", 2)),
                "missingInfo", List.of("verificationDate")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.currentVersion").value(1))
                .andExpect(jsonPath("$.versionLock").value(0))
                .andReturn();
        String draftId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asText();

        // Section-only update increments version & lock while preserving heading.
        perform(patch("/api/v1/drafts/" + draftId + "/sections/facts"), assistantToken,
                Map.of("expectedVersionLock", 0, "content", "Edited facts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentVersion").value(2))
                .andExpect(jsonPath("$.versionLock").value(1))
                .andExpect(jsonPath("$.latest.sections[0].content").value("Original heading"))
                .andExpect(jsonPath("$.latest.sections[1].content").value("Edited facts"));

        // Stale edit using old versionLock=0 fails with 409 Conflict.
        perform(patch("/api/v1/drafts/" + draftId + "/sections/facts"), advocateToken,
                Map.of("expectedVersionLock", 0, "content", "Conflicting overwrite"))
                .andExpect(status().isConflict());

        // Version history retains both v2 and v1.
        var versions = objectMapper.readTree(
                getJson("/api/v1/drafts/" + draftId + "/versions", advocateToken)
                        .getResponse().getContentAsString());
        assertThat(versions.size()).isEqualTo(2);

        // ASSISTANT cannot approve; assigned ADVOCATE can approve exact version; stale lock rejected 409;
        // subsequent edit resets to DRAFT and preserves immutable approval history.
        perform(post("/api/v1/drafts/" + draftId + "/approve"), assistantToken,
                Map.of("expectedVersionLock", 1)).andExpect(status().isForbidden());
        perform(post("/api/v1/drafts/" + draftId + "/approve"), advocateToken,
                Map.of("expectedVersionLock", 0)).andExpect(status().isConflict());
        perform(post("/api/v1/drafts/" + draftId + "/approve"), advocateToken,
                Map.of("expectedVersionLock", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.versionLock").value(2));
        // Double-approving already-approved version conflicts.
        perform(post("/api/v1/drafts/" + draftId + "/approve"), advocateToken,
                Map.of("expectedVersionLock", 2)).andExpect(status().isConflict());
        // Approval history records exact approved version & lock.
        var approvals = objectMapper.readTree(
                getJson("/api/v1/drafts/" + draftId + "/approvals", advocateToken)
                        .getResponse().getContentAsString());
        assertThat(approvals.size()).isEqualTo(1);
        assertThat(approvals.get(0).get("approvedVersion").asInt()).isEqualTo(2);
        // Editing approved draft uses new versionLock=2 and resets status to DRAFT.
        perform(put("/api/v1/drafts/" + draftId), advocateToken, Map.of(
                "expectedVersionLock", 2, "sections", List.of(
                        Map.of("key", "facts", "heading", "Facts", "content", "Post-approval edit"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DRAFT"));

        // Altered excerpt quotation is rejected by real evidence validator.
        perform(post("/api/v1/drafts"), advocateToken, Map.of(
                "caseId", assignedCase.toString(), "docType", "AFFIDAVIT", "language", "en",
                "title", "Altered quote", "sourceRefs", List.of(Map.of(
                        "documentId", docId, "locationType", "PARAGRAPH", "locationIndex", 2,
                        "excerpt", "Fabricated text not in para two", "claimType", "VERIFIED_QUOTE"))))
                .andExpect(status().isBadRequest());

        // Summary CRUD + exact-version approval + optimistic lock.
        var sum = perform(post("/api/v1/summaries"), advocateToken, Map.of(
                "caseId", assignedCase.toString(), "summaryType", "BRIEF", "language", "te",
                "title", "సారాంశం", "content", Map.of("overview", "Sample"),
                "sourceRefs", List.of(Map.of("documentId", docId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT")).andReturn();
        String summaryId = objectMapper.readTree(sum.getResponse().getContentAsString()).get("id").asText();
        perform(post("/api/v1/summaries/" + summaryId + "/approve"), assistantToken,
                Map.of("expectedVersionLock", 0)).andExpect(status().isForbidden());
        perform(post("/api/v1/summaries/" + summaryId + "/approve"), advocateToken,
                Map.of("expectedVersionLock", 0)).andExpect(status().isOk());
        perform(put("/api/v1/summaries/" + summaryId), advocateToken,
                Map.of("expectedVersionLock", 99, "content", Map.of("overview", "stale")))
                .andExpect(status().isConflict());

        // Foreign office gets 404 on draft & summary.
        Office foreign = new Office();
        foreign.setId(UUID.randomUUID());
        foreign.setName("Foreign Workspace Office");
        foreign.setCreatedAt(LocalDateTime.now());
        offices.save(foreign);
        var foreignAdmin = authService.createUser(foreign.getId(), "Foreign Admin",
                "fws-" + UUID.randomUUID() + "@example.test", "secret123", "ADMIN");
        String foreignToken = login(foreignAdmin.getEmail(), "secret123");
        authed(get("/api/v1/drafts/" + draftId), foreignToken).andExpect(status().isNotFound());
        authed(get("/api/v1/summaries/" + summaryId), foreignToken).andExpect(status().isNotFound());

        // Soft-deleting the cited document prevents new versions from citing it.
        authed(delete("/api/v1/documents/" + docId), advocateToken).andExpect(status().isOk());
        perform(post("/api/v1/drafts"), advocateToken, Map.of(
                "caseId", assignedCase.toString(), "docType", "LEGAL_NOTICE", "language", "en",
                "title", "Cites deleted", "sourceRefs", List.of(Map.of("documentId", docId))))
                .andExpect(status().isBadRequest());
    }
}
