package com.advocate.office.domain.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.advocate.office.AbstractApiTest;
import com.advocate.office.common.ApiException;
import com.advocate.office.common.CurrentUser;
import com.advocate.office.domain.auth.Office;
import com.advocate.office.domain.auth.OfficeRepository;
import com.advocate.office.domain.casemgmt.CaseEntity;
import com.advocate.office.domain.casemgmt.CaseRepository;
import com.advocate.office.domain.document.DocumentRepository;
import com.advocate.office.domain.document.DocumentService;
import com.advocate.office.domain.document.DocumentStorage;
import com.advocate.office.domain.document.LocalDiskStorage;
import com.advocate.office.domain.document.MalwareScanner;
import com.advocate.office.domain.document.TestMalwareScanner;
import com.advocate.office.domain.document.UnconfiguredMalwareScanner;
import com.fasterxml.jackson.databind.JsonNode;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import javax.imageio.ImageIO;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;

/**
 * Verifies V11 master-completion features:
 * - Phase 3: Secure single-use hashed office invitations (GAP-ONBOARD)
 * - Phase 4: Malware scanner quarantine enforcement & TestMalwareScanner (DEF-019)
 * - Phase 6: Pure-Java OOXML .docx & PDFBox .pdf export engines (DEF-020), including
 *   Indic UTF-8 preservation in .docx, Indic fail-closed 400 in .pdf, multi-page pagination,
 *   draft watermark, and rendered PDF PNG artifact for visual inspection.
 */
@org.springframework.test.context.TestPropertySource(properties = "app.pdf.libreoffice.binary=/nonexistent/soffice")
class Phase11FeatureTest extends AbstractApiTest {

    @Autowired JdbcTemplate jdbc;
    @Autowired OfficeRepository offices;

    private Office createOffice(String label) {
        Office o = new Office();
        o.setId(UUID.randomUUID());
        o.setName("P11 " + label);
        o.setCreatedAt(LocalDateTime.now());
        return offices.save(o);
    }

    @Test
    void officeInvitationLifecycleIsHashedSingleUseExpirableAndRaceSafe() throws Exception {
        String email = "invitee-" + UUID.randomUUID() + "@advocate.test";

        // Non-admin cannot invite.
        perform(post("/api/v1/admin/invitations"), advocateToken, Map.of(
                "email", email, "fullName", "New Advocate", "role", "ADVOCATE"))
                .andExpect(status().isForbidden());

        // Admin creates invitation; devToken returned in test profile, only SHA-256 hash stored in DB.
        String createdJson = perform(post("/api/v1/admin/invitations"), adminToken, Map.of(
                "email", email, "fullName", "Invited Advocate", "role", "ADVOCATE"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode created = objectMapper.readTree(createdJson);
        UUID invId = UUID.fromString(created.get("id").asText());
        String devToken = created.get("devToken").asText();
        assertThat(devToken).isNotBlank().hasSizeGreaterThan(30);

        String storedHash = jdbc.queryForObject(
                "SELECT token_hash FROM office_invitations WHERE id = ?", String.class, invId);
        assertThat(storedHash).hasSize(64).isNotEqualTo(devToken);

        // Duplicate pending invitation blocked with 409.
        perform(post("/api/v1/admin/invitations"), adminToken, Map.of(
                "email", email, "fullName", "Duplicate", "role", "ADVOCATE"))
                .andExpect(status().isConflict());

        // Cross-office admin cannot revoke another office's invitation.
        Office other = createOffice("OTHER");
        var otherAdmin = authService.createUser(other.getId(), "Other Admin",
                "other-adm-" + UUID.randomUUID() + "@advocate.test", "secret123", "ADMIN");
        String otherTok = login(otherAdmin.getEmail(), "secret123");
        authed(post("/api/v1/admin/invitations/" + invId + "/revoke"), otherTok)
                .andExpect(status().isNotFound());

        // Concurrent accept race: exactly one succeeds (201), one conflicts (409).
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            CountDownLatch latch = new CountDownLatch(1);
            List<Integer> codes = Collections.synchronizedList(new ArrayList<>());
            for (int i = 0; i < 2; i++) {
                pool.submit(() -> {
                    latch.await(5, TimeUnit.SECONDS);
                    int code = mockMvc.perform(post("/api/v1/public/invitations/accept")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(objectMapper.writeValueAsString(Map.of(
                                            "token", devToken, "password", "StrongPass!99"))))
                            .andReturn().getResponse().getStatus();
                    codes.add(code);
                    return null;
                });
            }
            latch.countDown();
            pool.shutdown();
            assertThat(pool.awaitTermination(15, TimeUnit.SECONDS)).isTrue();
            assertThat(codes).containsExactlyInAnyOrder(201, 409);
        } finally {
            pool.shutdownNow();
        }

        // Accepted user can sign in with their chosen password and role.
        String newTok = login(email, "StrongPass!99");
        JsonNode me = objectMapper.readTree(getJson("/api/v1/auth/me", newTok)
                .getResponse().getContentAsString());
        assertThat(me.get("role").asText()).isEqualTo("ADVOCATE");

        // Replaying accepted token returns 409.
        mockMvc.perform(post("/api/v1/public/invitations/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "token", devToken, "password", "AnotherPass!99"))))
                .andExpect(status().isConflict());

        // Revoked invitation returns 410 GONE.
        String email2 = "revoked-" + UUID.randomUUID() + "@advocate.test";
        JsonNode rev = objectMapper.readTree(perform(post("/api/v1/admin/invitations"), adminToken, Map.of(
                "email", email2, "fullName", "Revoked User", "role", "ASSISTANT"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        authed(post("/api/v1/admin/invitations/" + rev.get("id").asText() + "/revoke"), adminToken)
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/public/invitations/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "token", rev.get("devToken").asText(), "password", "StrongPass!99"))))
                .andExpect(status().isGone());

        // Expired invitation returns 410 GONE.
        String email3 = "expired-" + UUID.randomUUID() + "@advocate.test";
        JsonNode exp = objectMapper.readTree(perform(post("/api/v1/admin/invitations"), adminToken, Map.of(
                "email", email3, "fullName", "Expired User", "role", "ASSISTANT"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        jdbc.update("UPDATE office_invitations SET expires_at = now() - interval '2 hours' WHERE id = ?",
                UUID.fromString(exp.get("id").asText()));
        mockMvc.perform(post("/api/v1/public/invitations/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "token", exp.get("devToken").asText(), "password", "StrongPass!99"))))
                .andExpect(status().isGone());
    }

    @Test
    void malwareScannerAndQuarantineFailClosed() throws Exception {
        // 1. Unit check: TestMalwareScanner detects EICAR and passes clean text.
        TestMalwareScanner scanner = new TestMalwareScanner();
        assertThat(scanner.scan("a.txt",
                new ByteArrayInputStream("Ordinary plaint text".getBytes(StandardCharsets.UTF_8))).verdict())
                .isEqualTo(MalwareScanner.ScanVerdict.CLEAN);
        assertThat(scanner.scan("eicar.txt",
                new ByteArrayInputStream(("X5O!" + TestMalwareScanner.EICAR_SIGNATURE)
                        .getBytes(StandardCharsets.UTF_8))).verdict())
                .isEqualTo(MalwareScanner.ScanVerdict.INFECTED);

        // 2. Upload blocked when scanner reports INFECTED (422) or UNAVAILABLE with requireCleanScan=true (503).
        UUID officeId = UUID.randomUUID();
        UUID caseId = UUID.randomUUID();
        CurrentUser actor = new CurrentUser(UUID.randomUUID(), officeId, "adm@t.in", "ADMIN");
        CaseRepository caseRepo = mock(CaseRepository.class);
        CaseEntity c = new CaseEntity();
        c.setId(caseId);
        c.setOfficeId(officeId);
        when(caseRepo.findByOfficeIdAndId(officeId, caseId)).thenReturn(Optional.of(c));
        DocumentRepository docRepo = mock(DocumentRepository.class);
        DocumentStorage storage = mock(DocumentStorage.class);
        LocalDiskStorage localDisk = mock(LocalDiskStorage.class);
        AuditService audit = mock(AuditService.class);

        DocumentService strictTestSvc = new DocumentService(
                docRepo, caseRepo, storage, localDisk, audit, null, scanner, true);
        MockMultipartFile eicar = new MockMultipartFile("file", "bad.txt", "text/plain",
                TestMalwareScanner.EICAR_SIGNATURE.getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> strictTestSvc.upload(actor, caseId, "OTHER", null, eicar))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("malware");

        DocumentService strictUnconfiguredSvc = new DocumentService(
                docRepo, caseRepo, storage, localDisk, audit, null, new UnconfiguredMalwareScanner(), true);
        MockMultipartFile clean = new MockMultipartFile("file", "ok.txt", "text/plain",
                "Safe evidence".getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> strictUnconfiguredSvc.upload(actor, caseId, "OTHER", null, clean))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("SCANNER_UNAVAILABLE");

        // 3. Full-stack DB integration: INFECTED row is blocked from download-link and extraction.
        UUID realCourt = createCourt("Quarantine Court");
        UUID realCase = createCase(adminToken, realCourt, null, advocateUserId);
        String uploaded = mockMvc.perform(multipart("/api/v1/cases/" + realCase + "/documents")
                        .file(new MockMultipartFile("file", "evidence.txt", "text/plain",
                                "Evidence text".getBytes(StandardCharsets.UTF_8)))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode docNode = objectMapper.readTree(uploaded);
        UUID docId = UUID.fromString(docNode.get("id").asText());
        assertThat(docNode.get("scanStatus").asText()).isEqualTo("SCANNER_UNAVAILABLE");

        jdbc.update("UPDATE documents SET scan_status = 'INFECTED', scan_reason = 'EICAR-Test' WHERE id = ?", docId);
        authed(get("/api/v1/documents/" + docId + "/download-link"), adminToken).andExpect(status().isForbidden());
        authed(post("/api/v1/documents/" + docId + "/extract"), adminToken).andExpect(status().isForbidden());
    }

    @Test
    void docxAndPdfExportsVerifyStructureUnicodeWatermarkAndIndicFailClosed() throws Exception {
        UUID courtId = createCourt("Export Court");
        UUID caseId = createCase(adminToken, courtId, null, advocateUserId);

        // Long English draft so PDF wraps cleanly onto 2+ pages to verify "Page 1 of N" / "Page 2 of N".
        StringBuilder longPara = new StringBuilder();
        for (int i = 1; i <= 45; i++) {
            longPara.append("Paragraph ").append(i)
                    .append(": This is a fictional legal assertion prepared for automated export verification ")
                    .append("confirming A4 layout, margins, line wrapping, headers, footers, and watermarks. ");
        }
        String engDraftJson = perform(post("/api/v1/drafts"), adminToken, Map.of(
                "caseId", caseId.toString(),
                "docType", "LEGAL_NOTICE",
                "language", "en",
                "title", "Export Verification Legal Notice",
                "sections", List.of(
                        Map.of("key", "facts", "heading", "Statement of Facts", "content", longPara.toString()),
                        Map.of("key", "demand", "heading", "Demand", "content", "Please remit Rs. 2,50,000 within 15 days.")
                ),
                "missingInfo", List.of("Date of original invoice"),
                "reviewNotes", "Synthetic test draft")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        UUID engDraftId = UUID.fromString(objectMapper.readTree(engDraftJson).get("id").asText());

        // ASSISTANT blocked from docx and pdf export (403).
        authed(get("/api/v1/drafts/" + engDraftId + "/export?format=docx"), assistantToken)
                .andExpect(status().isForbidden());
        authed(get("/api/v1/drafts/" + engDraftId + "/export?format=pdf"), assistantToken)
                .andExpect(status().isForbidden());

        // 1. Export .pdf and verify PDFBox parse, page count >= 2, watermark, and Page X of Y footer.
        byte[] pdfBytes = authed(get("/api/v1/drafts/" + engDraftId + "/export?format=pdf"), adminToken)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdfBytes, 0, 5, StandardCharsets.ISO_8859_1)).isEqualTo("%PDF-");
        try (PDDocument pdf = Loader.loadPDF(pdfBytes)) {
            assertThat(pdf.getNumberOfPages()).isGreaterThanOrEqualTo(2);
            String extracted = new PDFTextStripper().getText(pdf);
            assertThat(extracted).contains("UNAPPROVED DRAFT");
            assertThat(extracted).contains("Export Verification Legal Notice");
            assertThat(extracted).contains("Page 1 of " + pdf.getNumberOfPages());
            assertThat(extracted).contains("Page 2 of " + pdf.getNumberOfPages());
            assertThat(extracted).contains("Advocate Review & Verification");

            // Render page 1 to PNG in /tmp for visual inspection.
            PDFRenderer renderer = new PDFRenderer(pdf);
            var img = renderer.renderImageWithDPI(0, 144);
            Path outPng = Path.of("/tmp/innoture-export-sample-page1.png");
            ImageIO.write(img, "PNG", outPng.toFile());
            assertThat(Files.size(outPng)).isGreaterThan(5000);
        }

        // 2. Multilingual Telugu + Hindi + Tamil draft: .docx preserves exact UTF-8; .pdf fails closed (400).
        String telugu = "తెలుగు చట్టపరమైన నోటీసు - నమూనా";
        String hindi = "हिंदी कानूनी नोटिस - नमूना";
        String tamil = "தமிழ் சட்ட அறிவிப்பு - மாதிரி";
        String indicDraftJson = perform(post("/api/v1/drafts"), adminToken, Map.of(
                "caseId", caseId.toString(),
                "docType", "AFFIDAVIT",
                "language", "te",
                "title", "Multilingual Affidavit Sample",
                "sections", List.of(Map.of(
                        "key", "body",
                        "heading", "Multilingual Text",
                        "content", telugu + "\n" + hindi + "\n" + tamil))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        UUID indicDraftId = UUID.fromString(objectMapper.readTree(indicDraftJson).get("id").asText());

        // .pdf MUST fail closed with 503 when LibreOffice renderer is unavailable (never silently emit broken glyphs).
        String pdfFail = authed(get("/api/v1/drafts/" + indicDraftId + "/export?format=pdf"), adminToken)
                .andExpect(status().isServiceUnavailable())
                .andReturn().getResponse().getContentAsString();
        assertThat(pdfFail).contains("DEF-020").contains(".docx");

        // .docx ZIP structure + A4 geometry + exact Unicode characters.
        byte[] docxBytes = authed(get("/api/v1/drafts/" + indicDraftId + "/export?format=docx"), adminToken)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        Map<String, String> entries = new HashMap<>();
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(docxBytes), StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                entries.put(entry.getName(), new String(zis.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
        assertThat(entries.keySet()).contains(
                "[Content_Types].xml", "_rels/.rels", "word/_rels/document.xml.rels",
                "word/styles.xml", "word/header1.xml", "word/footer1.xml", "word/document.xml");
        String docXml = entries.get("word/document.xml");
        assertThat(docXml).contains("w:w=\"11906\" w:h=\"16838\"");
        assertThat(docXml).contains("UNAPPROVED DRAFT");
        assertThat(docXml).contains(telugu);
        assertThat(docXml).contains(hindi);
        assertThat(docXml).contains(tamil);
        assertThat(entries.get("word/footer1.xml")).contains("NUMPAGES");
    }
}
