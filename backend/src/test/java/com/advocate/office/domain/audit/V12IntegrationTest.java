package com.advocate.office.domain.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.advocate.office.AbstractApiTest;
import com.advocate.office.common.ApiException;
import com.advocate.office.domain.auth.Office;
import com.advocate.office.domain.auth.OfficeRepository;
import com.advocate.office.domain.document.ClamAvMalwareScanner;
import com.advocate.office.domain.document.MalwareScanner;
import com.advocate.office.domain.document.TestMalwareScanner;
import com.advocate.office.domain.workspace.LibreOfficePdfRenderer;
import com.fasterxml.jackson.databind.JsonNode;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;

/**
 * Comprehensive V12 VakeelDesk verification suite:
 * - Global identities, multi-office memberships, selectionToken isolation, office switching,
 *   account-takeover prevention, instant token_version revocation, password reset flow
 * - Signup approval auto-provisioning new office + initial ADMIN invitation + resend rotation
 * - Real ClamAV TCP INSTREAM protocol (ping, CLEAN, INFECTED EICAR, UNAVAILABLE)
 * - Document lifecycle: rescan, replace (OUTDATED_VERSION in sourceRefStatuses), archive
 * - LibreOfficePdfRenderer fail-closed 503 when soffice binary absent + invalid-payload guards
 */
@org.springframework.test.context.TestPropertySource(properties = "app.pdf.libreoffice.binary=/nonexistent/soffice")
class V12IntegrationTest extends AbstractApiTest {

    @Autowired JdbcTemplate jdbc;
    @Autowired OfficeRepository offices;

    private Office createOffice(String label) {
        Office o = new Office();
        o.setId(UUID.randomUUID());
        o.setName("V12 " + label);
        o.setCreatedAt(LocalDateTime.now());
        return offices.save(o);
    }

    @Test
    void globalIdentityMultiOfficeSelectionSwitchingRevocationAndPasswordReset() throws Exception {
        Office office2 = createOffice("OFFICE-2");
        Office office3 = createOffice("OFFICE-3");
        var admin2 = authService.createUser(office2.getId(), "Admin 2",
                "adm2-" + UUID.randomUUID() + "@vakeeldesk.test", "Admin2Pass!", "ADMIN");
        String tokAdm2 = login(admin2.getEmail(), "Admin2Pass!");

        String sharedEmail = "multi-" + UUID.randomUUID() + "@vakeeldesk.test";

        // 1. Invite brand-new user into Office 1 (demo) as ADVOCATE.
        JsonNode inv1 = objectMapper.readTree(perform(post("/api/v1/admin/invitations"), adminToken, Map.of(
                "email", sharedEmail, "fullName", "Adv. Multi", "role", "ADVOCATE"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        assertThat(inv1.get("deliveryStatus").asText()).isEqualTo("DEV_ONLY");
        String accept1 = mockMvc.perform(post("/api/v1/public/invitations/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "token", inv1.get("devToken").asText(), "password", "GlobalPass!12"))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(accept1).get("existingIdentityLinked").asBoolean()).isFalse();

        // 2. Invite SAME global identity into Office 2 as ASSISTANT.
        JsonNode inv2 = objectMapper.readTree(perform(post("/api/v1/admin/invitations"), tokAdm2, Map.of(
                "email", sharedEmail, "fullName", "Adv. Multi", "role", "ASSISTANT"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());

        // Wrong password MUST be rejected (prevents hijacking an existing global identity!).
        mockMvc.perform(post("/api/v1/public/invitations/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "token", inv2.get("devToken").asText(), "password", "WrongPassword!99"))))
                .andExpect(status().isUnauthorized());

        // Wait: inv2 was atomically marked ACCEPTED inside transaction before rollback on 401 -> rolled back cleanly!
        String accept2 = mockMvc.perform(post("/api/v1/public/invitations/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "token", inv2.get("devToken").asText(), "password", "GlobalPass!12"))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(accept2).get("existingIdentityLinked").asBoolean()).isTrue();

        // 3. Login without officeId returns officeSelectionRequired=true + selectionToken.
        JsonNode loginNode = objectMapper.readTree(mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", sharedEmail, "password", "GlobalPass!12"))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(loginNode.get("officeSelectionRequired").asBoolean()).isTrue();
        assertThat(loginNode.get("memberships")).hasSize(2);
        String selectionToken = loginNode.get("selectionToken").asText();

        // selectionToken MUST be rejected on regular protected API endpoints!
        authed(get("/api/v1/auth/me"), selectionToken).andExpect(status().isUnauthorized());
        authed(get("/api/v1/cases"), selectionToken).andExpect(status().isUnauthorized());

        // 4. Select Office 1 -> gets ADVOCATE token; office 3 blocked.
        JsonNode sel1 = objectMapper.readTree(mockMvc.perform(post("/api/v1/auth/select-office")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "selectionToken", selectionToken, "officeId", OFFICE_ID.toString()))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        String tokOffice1 = sel1.get("token").asText();
        assertThat(sel1.get("user").get("role").asText()).isEqualTo("ADVOCATE");

        // Trying to select Office 3 (no membership) returns 403.
        mockMvc.perform(post("/api/v1/auth/select-office")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "selectionToken", selectionToken, "officeId", office3.getId().toString()))))
                .andExpect(status().isForbidden());

        // 5. Switch to Office 2 -> role changes to ASSISTANT!
        JsonNode sw2 = objectMapper.readTree(perform(post("/api/v1/auth/switch-office"), tokOffice1,
                Map.of("officeId", office2.getId().toString()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        String tokOffice2 = sw2.get("token").asText();
        assertThat(sw2.get("user").get("role").asText()).isEqualTo("ASSISTANT");
        UUID office2UserId = UUID.fromString(sw2.get("user").get("id").asText());

        // 6. Deactivate membership in Office 2 -> tokOffice2 immediately 401; tokOffice1 still 200!
        perform(patch("/api/v1/auth/users/" + office2UserId), tokAdm2, Map.of("active", false))
                .andExpect(status().isOk());
        authed(get("/api/v1/auth/me"), tokOffice2).andExpect(status().isUnauthorized());
        authed(get("/api/v1/auth/me"), tokOffice1).andExpect(status().isOk());

        // 7. Password reset revokes ALL existing JWTs immediately and prevents email enumeration.
        mockMvc.perform(post("/api/v1/auth/password-reset/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", "nobody@missing.test"))))
                .andExpect(status().isAccepted());
        JsonNode resetReq = objectMapper.readTree(mockMvc.perform(post("/api/v1/auth/password-reset/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", sharedEmail))))
                .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString());
        String resetToken = resetReq.get("devToken").asText();
        mockMvc.perform(post("/api/v1/auth/password-reset/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "token", resetToken, "newPassword", "BrandNewPass!88"))))
                .andExpect(status().isOk());

        // Previous Office 1 token is now instantly invalid!
        authed(get("/api/v1/auth/me"), tokOffice1).andExpect(status().isUnauthorized());

        // Login with new password succeeds.
        JsonNode postReset = objectMapper.readTree(mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", sharedEmail, "password", "BrandNewPass!88"))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(postReset.get("user").get("role").asText()).isEqualTo("ADVOCATE");
    }

    @Test
    void signupApprovalProvisionsNewOfficeAndInitialAdminInviteAndSupportsResend() throws Exception {
        // Elevate a dedicated platform admin user.
        String pEmail = "plat-" + UUID.randomUUID() + "@vakeeldesk.test";
        var pAdmin = authService.createUser(OFFICE_ID, "Platform Admin", pEmail, "PlatPass!1", "ADMIN");
        jdbc.update("UPDATE users SET is_platform_admin = true WHERE id = ?", pAdmin.getId());
        String pTok = login(pEmail, "PlatPass!1");

        String newEmail = "founder-" + UUID.randomUUID() + "@chambers.test";
        JsonNode req = objectMapper.readTree(mockMvc.perform(post("/api/v1/public/signup-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "officeName", "Chambers of Rao",
                                "contactName", "Adv. Srinivas Rao",
                                "contactEmail", newEmail,
                                "state", "Andhra Pradesh"))))
                .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString());
        UUID reqId = UUID.fromString(req.get("id").asText());

        // Approve -> auto-creates office + initial ADMIN invitation (zero plaintext password!).
        JsonNode approved = objectMapper.readTree(perform(
                post("/api/v1/admin/signup-requests/" + reqId + "/review"),
                pTok, Map.of("decision", "APPROVE"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        UUID newOfficeId = UUID.fromString(approved.get("provisionedOfficeId").asText());
        String initToken = approved.get("initialInvitation").get("devToken").asText();
        assertThat(initToken).isNotBlank();

        // The provisioned office cannot log in yet. Only the platform reviewer can resend its initial invitation.
        authed(post("/api/v1/admin/signup-requests/" + reqId + "/resend-invitation"), adminToken)
                .andExpect(status().isForbidden());
        JsonNode listed = objectMapper.readTree(getJson("/api/v1/admin/signup-requests?status=APPROVED", pTok)
                .getResponse().getContentAsString());
        assertThat(listed.toString()).contains(reqId.toString(), "initialInvitation", "DEV_ONLY");
        JsonNode renewed = objectMapper.readTree(authed(post("/api/v1/admin/signup-requests/" + reqId + "/resend-invitation"), pTok)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(renewed.get("devToken").asText()).isNotEqualTo(initToken);
        mockMvc.perform(post("/api/v1/public/invitations/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("token", initToken, "password", "FounderPass!99"))))
                .andExpect(status().isNotFound());
        initToken = renewed.get("devToken").asText();

        // Accept initial admin invitation -> becomes active ADMIN in new office!
        mockMvc.perform(post("/api/v1/public/invitations/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "token", initToken, "password", "FounderPass!99"))))
                .andExpect(status().isCreated());
        String founderTok = login(newEmail, "FounderPass!99");
        JsonNode me = objectMapper.readTree(getJson("/api/v1/auth/me", founderTok)
                .getResponse().getContentAsString());
        assertThat(UUID.fromString(me.get("officeId").asText())).isEqualTo(newOfficeId);
        assertThat(me.get("role").asText()).isEqualTo("ADMIN");

        // Resend invitation rotates token hash cleanly.
        String invEmail = "assoc-" + UUID.randomUUID() + "@chambers.test";
        JsonNode inv = objectMapper.readTree(perform(post("/api/v1/admin/invitations"), founderTok, Map.of(
                "email", invEmail, "fullName", "Associate", "role", "ADVOCATE"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        UUID invId = UUID.fromString(inv.get("id").asText());
        String oldTok = inv.get("devToken").asText();

        JsonNode resent = objectMapper.readTree(authed(post("/api/v1/admin/invitations/" + invId + "/resend"), founderTok)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        String newTok = resent.get("devToken").asText();
        assertThat(newTok).isNotEqualTo(oldTok);
        assertThat(resent.get("resentCount").asInt()).isEqualTo(1);

        // Old token rejected; new token accepted.
        mockMvc.perform(post("/api/v1/public/invitations/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("token", oldTok, "password", "AssocPass!1"))))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/public/invitations/accept")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("token", newTok, "password", "AssocPass!1"))))
                .andExpect(status().isCreated());
    }

    @Test
    void clamAvTcpInstreamProtocolDetectsCleanEicarAndUnavailable() throws Exception {
        ExecutorService exec = Executors.newSingleThreadExecutor();
        try (ServerSocket server = new ServerSocket(0)) {
            int port = server.getLocalPort();
            exec.submit(() -> {
                for (int i = 0; i < 3; i++) {
                    try (Socket s = server.accept()) {
                        DataInputStream in = new DataInputStream(s.getInputStream());
                        OutputStream out = s.getOutputStream();
                        StringBuilder cmd = new StringBuilder();
                        int b;
                        while ((b = in.read()) != -1 && b != 0) cmd.append((char) b);
                        if ("zPING".equals(cmd.toString())) {
                            out.write("PONG\0".getBytes(StandardCharsets.US_ASCII));
                        } else if ("zINSTREAM".equals(cmd.toString())) {
                            StringBuilder data = new StringBuilder();
                            while (true) {
                                int len = in.readInt();
                                if (len == 0) break;
                                byte[] chunk = in.readNBytes(len);
                                data.append(new String(chunk, StandardCharsets.ISO_8859_1));
                            }
                            if (data.toString().contains(TestMalwareScanner.EICAR_SIGNATURE)) {
                                out.write("stream: Eicar-Test-Signature FOUND\0".getBytes(StandardCharsets.US_ASCII));
                            } else {
                                out.write("stream: OK\0".getBytes(StandardCharsets.US_ASCII));
                            }
                        }
                        out.flush();
                    } catch (Exception ignored) {
                        break;
                    }
                }
            });

            ClamAvMalwareScanner clam = new ClamAvMalwareScanner("127.0.0.1", port, 2000, 3000, 0);
            assertThat(clam.ping()).isTrue();
            assertThat(clam.scan("clean.txt",
                    new ByteArrayInputStream("Ordinary legal filing".getBytes(StandardCharsets.UTF_8))).verdict())
                    .isEqualTo(MalwareScanner.ScanVerdict.CLEAN);
            MalwareScanner.ScanResult infected = clam.scan("eicar.txt",
                    new ByteArrayInputStream(TestMalwareScanner.EICAR_SIGNATURE.getBytes(StandardCharsets.UTF_8)));
            assertThat(infected.verdict()).isEqualTo(MalwareScanner.ScanVerdict.INFECTED);
            assertThat(infected.signatureOrReason()).contains("Eicar");
        } finally {
            exec.shutdownNow();
        }

        // Closed port fails closed as UNAVAILABLE.
        ClamAvMalwareScanner unreachable = new ClamAvMalwareScanner("127.0.0.1", 1, 300, 500, 0);
        assertThat(unreachable.ping()).isFalse();
        assertThat(unreachable.scan("a.txt",
                new ByteArrayInputStream("x".getBytes(StandardCharsets.UTF_8))).verdict())
                .isEqualTo(MalwareScanner.ScanVerdict.UNAVAILABLE);
    }

    @Test
    void documentLifecycleRescanReplaceOutdatedSourceAndIndicPdfFailClosed() throws Exception {
        UUID courtId = createCourt("Lifecycle Court");
        UUID caseId = createCase(adminToken, courtId, null, advocateUserId);

        // Upload v1, force SCAN_PENDING, rescan.
        JsonNode v1 = objectMapper.readTree(mockMvc.perform(multipart("/api/v1/cases/" + caseId + "/documents")
                        .file(new MockMultipartFile("file", "notice-v1.txt", "text/plain",
                                "Original invoice claim Rs. 1,00,000".getBytes(StandardCharsets.UTF_8)))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        UUID v1Id = UUID.fromString(v1.get("id").asText());
        jdbc.update("UPDATE documents SET scan_status = 'SCAN_PENDING' WHERE id = ?", v1Id);
        JsonNode rescanned = objectMapper.readTree(authed(post("/api/v1/documents/" + v1Id + "/rescan"), adminToken)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(rescanned.get("scanStatus").asText()).isEqualTo("SCANNER_UNAVAILABLE");

        // Extract v1 and create a draft citing v1.
        authed(post("/api/v1/documents/" + v1Id + "/extract"), adminToken).andExpect(status().isOk());
        JsonNode draft = objectMapper.readTree(perform(post("/api/v1/drafts"), adminToken, Map.of(
                "caseId", caseId.toString(),
                "docType", "LEGAL_NOTICE",
                "language", "en",
                "title", "Lifecycle Citation Notice",
                "sections", List.of(Map.of("key", "facts", "heading", "Facts", "content", "Claim Rs. 1,00,000")),
                "sourceRefs", List.of(Map.of(
                        "documentId", v1Id.toString(),
                        "locationType", "PARAGRAPH",
                        "locationIndex", 1,
                        "excerpt", "Original invoice claim Rs. 1,00,000"))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        UUID draftId = UUID.fromString(draft.get("id").asText());
        assertThat(draft.get("latest").get("sourceRefStatuses").get(0).get("availability").asText())
                .isEqualTo("ACTIVE");

        // Replace v1 with v2 -> draft's sourceRefStatus immediately becomes OUTDATED_VERSION!
        JsonNode v2 = objectMapper.readTree(mockMvc.perform(multipart("/api/v1/documents/" + v1Id + "/replace")
                        .file(new MockMultipartFile("file", "notice-v2.txt", "text/plain",
                                "Revised invoice claim Rs. 1,25,000".getBytes(StandardCharsets.UTF_8)))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        UUID v2Id = UUID.fromString(v2.get("id").asText());
        assertThat(v2.get("versionNumber").asInt()).isEqualTo(2);
        assertThat(UUID.fromString(v2.get("replacesDocumentId").asText())).isEqualTo(v1Id);

        JsonNode reloadedDraft = objectMapper.readTree(getJson("/api/v1/drafts/" + draftId, adminToken)
                .getResponse().getContentAsString());
        assertThat(reloadedDraft.get("latest").get("sourceRefStatuses").get(0).get("availability").asText())
                .isEqualTo("OUTDATED_VERSION");

        // Archive v2.
        JsonNode archived = objectMapper.readTree(authed(post("/api/v1/documents/" + v2Id + "/archive"), adminToken)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(archived.get("archivedAt").isNull()).isFalse();

        // LibreOffice unavailable -> Indic PDF returns 503 honestly; invalid payload rejected cleanly.
        LibreOfficePdfRenderer missing = new LibreOfficePdfRenderer("/nonexistent/soffice", 10, 1);
        assertThat(missing.isAvailable()).isFalse();
        assertThatThrownBy(() -> missing.convertDocxToPdf(new byte[]{1, 2, 3}))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("LibreOffice");
        JsonNode indicDraft = objectMapper.readTree(perform(post("/api/v1/drafts"), adminToken, Map.of(
                "caseId", caseId.toString(),
                "docType", "AFFIDAVIT",
                "language", "te",
                "title", "Telugu Renderer Test",
                "sections", List.of(Map.of("key", "body", "heading", "Body", "content", "తెలుగు వచనం हिंदी தமிழ் ಕನ್ನಡ മലയാളം"))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        authed(get("/api/v1/drafts/" + indicDraft.get("id").asText() + "/export?format=pdf"), adminToken)
                .andExpect(status().isServiceUnavailable());
    }
}
