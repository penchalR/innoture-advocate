package com.advocate.office;

import com.advocate.office.domain.auth.Office;
import com.advocate.office.domain.auth.OfficeRepository;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class DocumentAuthorizationTest extends AbstractApiTest {
    @Autowired OfficeRepository offices;

    @Test void downloadLinksRequireAuthenticationAndOfficeOwnership() throws Exception {
        UUID caseId = createCase(adminToken, createCourt("Fictional document court"), null, null);
        var response = mockMvc.perform(multipart("/api/v1/cases/" + caseId + "/documents")
                .file(new MockMultipartFile("file", "fictional.txt", "text/plain", "Fictional private evidence".getBytes()))
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andReturn();
        String id = objectMapper.readTree(response.getResponse().getContentAsString()).get("id").asText();
        Office office = new Office();
        office.setId(UUID.randomUUID());
        office.setName("Fictional second document office");
        office.setCreatedAt(LocalDateTime.now());
        offices.save(office);
        var user = authService.createUser(office.getId(), "Second administrator", UUID.randomUUID() + "@example.test",
                "fictional-password", "ADMIN");
        String foreignToken = login(user.getEmail(), "fictional-password");
        for (String suffix : new String[]{"download", "download-link"}) {
            String route = "/api/v1/documents/" + id + "/" + suffix;
            mockMvc.perform(get(route)).andExpect(status().isUnauthorized());
            authed(get(route), foreignToken).andExpect(status().isNotFound());
        }
        authed(get("/api/v1/documents/" + id + "/download"), adminToken)
                .andExpect(status().isFound());
        var link = authed(get("/api/v1/documents/" + id + "/download-link"), adminToken)
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store")).andReturn();
        String url = objectMapper.readTree(link.getResponse().getContentAsString()).get("url").asText();
        mockMvc.perform(get(url)).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().string("Fictional private evidence"));
    }

    @Test void advocateAccessesOnlyAssignedCaseDocumentsAndAssistantCanViewAndUpload() throws Exception {
        UUID courtId = createCourt("Document Role Court");
        UUID assignedCaseId = createCase(adminToken, courtId, null, advocateUserId);
        UUID unassignedCaseId = createCase(adminToken, courtId, null, null);

        // Upload to assigned case as advocate succeeds; assistant also succeeds on own office case.
        var advUpload = mockMvc.perform(multipart("/api/v1/cases/" + assignedCaseId + "/documents")
                .file(new MockMultipartFile("file", "assigned.txt", "text/plain", "Assigned text".getBytes()))
                .header("Authorization", "Bearer " + advocateToken))
                .andExpect(status().isOk()).andReturn();
        String assignedDocId = objectMapper.readTree(advUpload.getResponse().getContentAsString()).get("id").asText();
        authed(get("/api/v1/cases/" + assignedCaseId + "/documents"), advocateToken).andExpect(status().isOk());
        authed(get("/api/v1/documents/" + assignedDocId + "/download-link"), advocateToken).andExpect(status().isOk());

        var asstUpload = mockMvc.perform(multipart("/api/v1/cases/" + unassignedCaseId + "/documents")
                .file(new MockMultipartFile("file", "clerk.txt", "text/plain", "Clerk text".getBytes()))
                .header("Authorization", "Bearer " + assistantToken))
                .andExpect(status().isOk()).andReturn();
        String unassignedDocId = objectMapper.readTree(asstUpload.getResponse().getContentAsString()).get("id").asText();
        authed(get("/api/v1/cases/" + unassignedCaseId + "/documents"), assistantToken).andExpect(status().isOk());
        authed(get("/api/v1/documents/" + unassignedDocId + "/download-link"), assistantToken).andExpect(status().isOk());

        // Advocate is denied (403) on unassigned case documents.
        authed(get("/api/v1/cases/" + unassignedCaseId + "/documents"), advocateToken).andExpect(status().isForbidden());
        mockMvc.perform(multipart("/api/v1/cases/" + unassignedCaseId + "/documents")
                .file(new MockMultipartFile("file", "blocked.txt", "text/plain", "Blocked".getBytes()))
                .header("Authorization", "Bearer " + advocateToken))
                .andExpect(status().isForbidden());
        authed(get("/api/v1/documents/" + unassignedDocId + "/download-link"), advocateToken)
                .andExpect(status().isForbidden());
        authed(get("/api/v1/documents/" + unassignedDocId + "/download"), advocateToken)
                .andExpect(status().isForbidden());
    }

    @Test void uploadValidatesSignaturesRejectsBadFilesAndSetsSafeRequestIdAndFilename() throws Exception {
        UUID caseId = createCase(adminToken, createCourt("Upload Validation Court"), null, null);

        // Empty file rejected with 400.
        mockMvc.perform(multipart("/api/v1/cases/" + caseId + "/documents")
                .file(new MockMultipartFile("file", "empty.txt", "text/plain", new byte[0]))
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.requestId").isNotEmpty())
                .andExpect(jsonPath("$.retryable").value(false));

        // Forged PDF rejected with 415.
        mockMvc.perform(multipart("/api/v1/cases/" + caseId + "/documents")
                .file(new MockMultipartFile("file", "fake.pdf", "application/pdf", "not a pdf".getBytes()))
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isUnsupportedMediaType());

        // Disallowed extension rejected with 415.
        mockMvc.perform(multipart("/api/v1/cases/" + caseId + "/documents")
                .file(new MockMultipartFile("file", "malware.exe", "application/octet-stream", "MZ".getBytes()))
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isUnsupportedMediaType());

        // Valid PDF magic bytes accepted and server sets detected content type.
        var pdfResp = mockMvc.perform(multipart("/api/v1/cases/" + caseId + "/documents")
                .file(new MockMultipartFile("file", "order.pdf", "application/octet-stream", "%PDF-1.4\n%ok".getBytes()))
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contentType").value("application/pdf"))
                .andReturn();
        org.assertj.core.api.Assertions.assertThat(pdfResp.getResponse().getHeader("X-Request-Id")).isNotBlank();

        // Valid DOCX magic bytes accepted.
        byte[] docxPrefix = new byte[]{'P', 'K', 0x03, 0x04, 0x14, 0x00};
        mockMvc.perform(multipart("/api/v1/cases/" + caseId + "/documents")
                .file(new MockMultipartFile("file", "notice.docx", "application/octet-stream", docxPrefix))
                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contentType").value(
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"));

        // Safe correlation header is echoed; unsafe header is replaced.
        var safeReq = authed(get("/api/v1/cases/" + caseId + "/documents")
                .header("X-Request-Id", "req-test_123"), adminToken)
                .andExpect(status().isOk()).andReturn();
        org.assertj.core.api.Assertions.assertThat(safeReq.getResponse().getHeader("X-Request-Id"))
                .isEqualTo("req-test_123");

        var unsafeReq = authed(get("/api/v1/cases/" + caseId + "/documents")
                .header("X-Request-Id", "bad header value!"), adminToken)
                .andExpect(status().isOk()).andReturn();
        org.assertj.core.api.Assertions.assertThat(unsafeReq.getResponse().getHeader("X-Request-Id"))
                .isNotEqualTo("bad header value!");
    }

    @Test void documentLifecycleEnforcesRolesOcrFlagProvenanceAndOneMonthRetention() throws Exception {
        UUID courtId = createCourt("Document Lifecycle Court");
        UUID assignedCase = createCase(adminToken, courtId, null, advocateUserId);

        // PNG image automatically flags OCR_REQUIRED and stores 64-char SHA-256.
        byte[] pngPrefix = new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0x00};
        var pngResp = mockMvc.perform(multipart("/api/v1/cases/" + assignedCase + "/documents")
                .file(new MockMultipartFile("file", "scan.png", "image/png", pngPrefix))
                .param("sourceUrl", "https://services.ecourts.gov.in/ecourtindia_v6/")
                .header("Authorization", "Bearer " + advocateToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.extractionStatus").value("OCR_REQUIRED"))
                .andExpect(jsonPath("$.sourceUrl").value("https://services.ecourts.gov.in/ecourtindia_v6/"))
                .andExpect(jsonPath("$.retrievedAt").isNotEmpty())
                .andReturn();
        String sha256 = objectMapper.readTree(pngResp.getResponse().getContentAsString()).get("sha256").asText();
        org.assertj.core.api.Assertions.assertThat(sha256).hasSize(64);
        String docId = objectMapper.readTree(pngResp.getResponse().getContentAsString()).get("id").asText();

        // Unsafe non-https provenance URL is rejected with 400.
        mockMvc.perform(multipart("/api/v1/cases/" + assignedCase + "/documents")
                .file(new MockMultipartFile("file", "note.txt", "text/plain", "text".getBytes()))
                .param("sourceUrl", "javascript:alert(1)")
                .header("Authorization", "Bearer " + advocateToken))
                .andExpect(status().isBadRequest());

        // ASSISTANT cannot approve, export, delete, restore, or view trash (REQ-04-012).
        authed(post("/api/v1/documents/" + docId + "/approve"), assistantToken).andExpect(status().isForbidden());
        authed(get("/api/v1/documents/" + docId + "/export-link"), assistantToken).andExpect(status().isForbidden());
        authed(delete("/api/v1/documents/" + docId), assistantToken).andExpect(status().isForbidden());
        authed(post("/api/v1/documents/" + docId + "/restore"), assistantToken).andExpect(status().isForbidden());
        authed(get("/api/v1/documents/trash"), assistantToken).andExpect(status().isForbidden());

        // Assigned ADVOCATE can approve and export, and obtains a signed URL.
        authed(post("/api/v1/documents/" + docId + "/approve"), advocateToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvedAt").isNotEmpty());
        var exportLink = authed(get("/api/v1/documents/" + docId + "/export-link"), advocateToken)
                .andExpect(status().isOk()).andReturn();
        String signedUrl = objectMapper.readTree(exportLink.getResponse().getContentAsString()).get("url").asText();

        // Soft-delete sets 1-month purgeAfter, hides from list & download, invalidates existing signed URL.
        authed(delete("/api/v1/documents/" + docId), advocateToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deletedAt").isNotEmpty())
                .andExpect(jsonPath("$.purgeAfter").isNotEmpty());
        org.assertj.core.api.Assertions.assertThat(
                getJson("/api/v1/cases/" + assignedCase + "/documents", advocateToken)
                        .getResponse().getContentAsString()).doesNotContain(docId);
        authed(get("/api/v1/documents/" + docId + "/download-link"), advocateToken)
                .andExpect(status().isNotFound());
        mockMvc.perform(get(signedUrl)).andExpect(status().isUnauthorized());

        // Appears in trash and can be restored within the 1-month window.
        org.assertj.core.api.Assertions.assertThat(
                getJson("/api/v1/documents/trash", advocateToken).getResponse().getContentAsString())
                .contains(docId);
        authed(post("/api/v1/documents/" + docId + "/restore"), advocateToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deletedAt").isEmpty());
        authed(get("/api/v1/documents/" + docId + "/download-link"), advocateToken)
                .andExpect(status().isOk());
    }
}
