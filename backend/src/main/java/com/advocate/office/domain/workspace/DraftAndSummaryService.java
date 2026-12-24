package com.advocate.office.domain.workspace;

import com.advocate.office.common.ApiException;
import com.advocate.office.common.CurrentUser;
import com.advocate.office.domain.audit.AuditService;
import com.advocate.office.domain.casemgmt.CaseEntity;
import com.advocate.office.domain.casemgmt.CaseRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Versioned legal drafts & summaries with optimistic concurrency locking (ERR-014, ERR-080),
 * deterministic source citation validation (ERR-063), and role checks (REQ-04-012).
 */
@Service
public class DraftAndSummaryService {

    private static final Set<String> DOC_TYPES = Set.of("AFFIDAVIT", "LEGAL_NOTICE");
    private static final Set<String> SUMMARY_TYPES = Set.of("BRIEF", "DETAILED", "TIMELINE", "CASE_PREP");
    private static final Set<String> LANGUAGES = Set.of("en", "te", "hi");

    public record SectionItem(String key, String heading, String content) {}

    public record TemplateView(UUID id, String docType, String jurisdiction, String language,
                               String templateVersion, String approvalStatus, String title,
                               List<String> requiredFields, List<Map<String, String>> sections) {}

    public record SourceRefStatus(UUID documentId, String availability) {}

    public record DraftVersionView(UUID id, int versionNumber, String title, List<SectionItem> sections,
                                   List<SourceRefValidator.SourceRef> sourceRefs,
                                   List<SourceRefStatus> sourceRefStatuses,
                                   List<String> missingInfo,
                                   String reviewNotes, UUID createdBy, OffsetDateTime createdAt) {}

    public record ApprovalHistoryRow(UUID id, String resourceType, UUID resourceId, int approvedVersion,
                                     int versionLock, UUID approvedBy, OffsetDateTime approvedAt) {}

    public record DraftView(UUID id, UUID caseId, UUID templateId, UUID sourceJobId, String docType, String language,
                            String title, String status, int currentVersion, int versionLock,
                            OffsetDateTime approvedAt, UUID approvedBy,
                            UUID createdBy, UUID updatedBy, OffsetDateTime createdAt, OffsetDateTime updatedAt,
                            DraftVersionView latest) {}

    public record SummaryVersionView(UUID id, int versionNumber, Map<String, Object> content,
                                     List<SourceRefValidator.SourceRef> sourceRefs,
                                     List<SourceRefStatus> sourceRefStatuses,
                                     Map<String, Object> coverage, List<String> warnings,
                                     UUID createdBy, OffsetDateTime createdAt) {}

    public record SummaryView(UUID id, UUID caseId, UUID sourceJobId, String summaryType, String language,
                              String title, String status, int currentVersion, int versionLock,
                              OffsetDateTime approvedAt, UUID approvedBy,
                              UUID createdBy, UUID updatedBy, OffsetDateTime createdAt, OffsetDateTime updatedAt,
                              SummaryVersionView latest) {}

    private final JdbcTemplate jdbc;
    private final CaseRepository cases;
    private final SourceRefValidator sourceRefs;
    private final AuditService audit;
    private final ObjectMapper mapper;
    private final DocxExportService docxExporter;
    private final PdfExportService pdfExporter;

    @org.springframework.beans.factory.annotation.Autowired
    public DraftAndSummaryService(JdbcTemplate jdbc, CaseRepository cases, SourceRefValidator sourceRefs,
                                  AuditService audit, ObjectMapper mapper,
                                  DocxExportService docxExporter, PdfExportService pdfExporter) {
        this.jdbc = jdbc;
        this.cases = cases;
        this.sourceRefs = sourceRefs;
        this.audit = audit;
        this.mapper = mapper;
        this.docxExporter = docxExporter;
        this.pdfExporter = pdfExporter;
    }

    public List<TemplateView> templates(UUID officeId, String docType, String language) {
        StringBuilder sql = new StringBuilder(
                "SELECT * FROM legal_templates WHERE (office_id IS NULL OR office_id = ?)");
        List<Object> params = new ArrayList<>();
        params.add(officeId);
        if (docType != null && !docType.isBlank()) {
            sql.append(" AND doc_type = ?");
            params.add(docType.trim().toUpperCase());
        }
        if (language != null && !language.isBlank()) {
            sql.append(" AND language = ?");
            params.add(language.trim().toLowerCase());
        }
        sql.append(" ORDER BY doc_type, template_version");
        return jdbc.query(sql.toString(), this::mapTemplate, params.toArray());
    }

    @Transactional
    public DraftView createDraft(CurrentUser actor, UUID caseId, UUID templateId, String docType,
                                 String language, String title, List<SectionItem> sections,
                                 List<SourceRefValidator.SourceRef> refs, List<String> missingInfo,
                                 String reviewNotes) {
        return createDraft(actor, caseId, templateId, null, docType, language, title, sections,
                refs, missingInfo, reviewNotes);
    }

    @Transactional
    public DraftView createDraft(CurrentUser actor, UUID caseId, UUID templateId, UUID sourceJobId,
                                 String docType, String language, String title, List<SectionItem> sections,
                                 List<SourceRefValidator.SourceRef> refs, List<String> missingInfo,
                                 String reviewNotes) {
        if (sourceJobId != null) {
            List<UUID> existing = jdbc.queryForList(
                    "SELECT id FROM ai_drafts WHERE office_id = ? AND source_job_id = ?",
                    UUID.class, actor.officeId(), sourceJobId);
            if (!existing.isEmpty()) {
                return getDraft(actor, existing.get(0));
            }
        }
        if (docType == null || !DOC_TYPES.contains(docType)) {
            throw ApiException.badRequest("docType must be AFFIDAVIT or LEGAL_NOTICE");
        }
        String lang = language == null || language.isBlank() ? "en" : language.trim().toLowerCase();
        if (!LANGUAGES.contains(lang)) {
            throw ApiException.badRequest("language must be one of en, te, hi");
        }
        if (title == null || title.isBlank()) {
            throw ApiException.badRequest("title is required");
        }
        if (caseId != null) {
            requireCaseAccess(actor, caseId);
        }
        if (templateId != null) {
            Integer found = jdbc.queryForObject(
                    "SELECT count(*) FROM legal_templates WHERE id = ? AND (office_id IS NULL OR office_id = ?)",
                    Integer.class, templateId, actor.officeId());
            if (found == null || found == 0) {
                throw ApiException.badRequest("Unknown template");
            }
        }
        List<SourceRefValidator.SourceRef> verifiedRefs = sourceRefs.validate(actor.officeId(), caseId, refs);
        UUID draftId = UUID.randomUUID();
        UUID versionId = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO ai_drafts (
                    id, office_id, case_id, template_id, source_job_id, doc_type, language, title,
                    status, current_version, version_lock, created_by, updated_by
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'DRAFT', 1, 0, ?, ?)
                """,
                draftId, actor.officeId(), caseId, templateId, sourceJobId, docType, lang, title.trim(),
                actor.id(), actor.id());
        jdbc.update("""
                INSERT INTO ai_draft_versions (
                    id, office_id, draft_id, version_number, title, sections_json,
                    source_refs_json, missing_info_json, review_notes, created_by
                ) VALUES (?, ?, ?, 1, ?, ?, ?, ?, ?, ?)
                """,
                versionId, actor.officeId(), draftId, title.trim(),
                toJson(sections == null ? List.of() : sections),
                toJson(verifiedRefs),
                toJson(missingInfo == null ? List.of() : missingInfo),
                reviewNotes, actor.id());
        audit.record(actor.officeId(), "ai_draft", draftId.toString(), "create", actor.id(),
                Map.of("docType", docType, "version", 1));
        return getDraft(actor, draftId);
    }

    public List<DraftView> listDrafts(CurrentUser actor, UUID caseId) {
        if (caseId != null) {
            requireCaseAccess(actor, caseId);
            return jdbc.query("""
                    SELECT * FROM ai_drafts WHERE office_id = ? AND case_id = ?
                    ORDER BY updated_at DESC LIMIT 100
                    """, this::mapDraftHeader, actor.officeId(), caseId);
        }
        if ("ADVOCATE".equals(actor.role())) {
            return jdbc.query("""
                    SELECT d.* FROM ai_drafts d
                      LEFT JOIN cases c ON c.office_id = d.office_id AND c.id = d.case_id
                     WHERE d.office_id = ?
                       AND ((d.case_id IS NULL AND d.created_by = ?) OR c.assigned_advocate_id = ?)
                     ORDER BY d.updated_at DESC LIMIT 100
                    """, this::mapDraftHeader, actor.officeId(), actor.id(), actor.id());
        }
        return jdbc.query("SELECT * FROM ai_drafts WHERE office_id = ? ORDER BY updated_at DESC LIMIT 100",
                this::mapDraftHeader, actor.officeId());
    }

    public DraftView getDraft(CurrentUser actor, UUID draftId) {
        DraftView base = jdbc.query("SELECT * FROM ai_drafts WHERE office_id = ? AND id = ?",
                this::mapDraftHeader, actor.officeId(), draftId)
                .stream().findFirst()
                .orElseThrow(() -> ApiException.notFound("Draft not found"));
        enforceRecordAccess(actor, base.caseId(), base.createdBy());
        DraftVersionView latest = jdbc.query("""
                SELECT * FROM ai_draft_versions
                 WHERE office_id = ? AND draft_id = ? AND version_number = ?
                """, (rs, i) -> mapDraftVersion(actor.officeId(), rs),
                actor.officeId(), draftId, base.currentVersion())
                .stream().findFirst().orElse(null);
        return new DraftView(base.id(), base.caseId(), base.templateId(), base.sourceJobId(),
                base.docType(), base.language(), base.title(), base.status(), base.currentVersion(),
                base.versionLock(), base.approvedAt(), base.approvedBy(), base.createdBy(),
                base.updatedBy(), base.createdAt(), base.updatedAt(), latest);
    }

    public List<DraftVersionView> draftVersions(CurrentUser actor, UUID draftId) {
        getDraft(actor, draftId);
        return jdbc.query("""
                SELECT * FROM ai_draft_versions
                 WHERE office_id = ? AND draft_id = ?
                 ORDER BY version_number DESC
                """, (rs, i) -> mapDraftVersion(actor.officeId(), rs), actor.officeId(), draftId);
    }

    @Transactional
    public DraftView updateDraft(CurrentUser actor, UUID draftId, int expectedVersionLock, String title,
                                 List<SectionItem> sections, List<SourceRefValidator.SourceRef> refs,
                                 List<String> missingInfo, String reviewNotes) {
        DraftView existing = getDraft(actor, draftId);
        List<SourceRefValidator.SourceRef> verifiedRefs =
                sourceRefs.validate(actor.officeId(), existing.caseId(), refs);
        int nextVersion = existing.currentVersion() + 1;
        String newTitle = (title == null || title.isBlank()) ? existing.title() : title.trim();
        int updated = jdbc.update("""
                UPDATE ai_drafts
                   SET title = ?,
                       status = 'DRAFT',
                       approved_at = NULL,
                       approved_by = NULL,
                       current_version = ?,
                       version_lock = version_lock + 1,
                       updated_by = ?,
                       updated_at = now()
                 WHERE office_id = ? AND id = ? AND version_lock = ?
                """, newTitle, nextVersion, actor.id(), actor.officeId(), draftId, expectedVersionLock);
        if (updated == 0) {
            throw ApiException.conflict("Draft was modified by another user. Reload and merge your edits.");
        }
        jdbc.update("""
                INSERT INTO ai_draft_versions (
                    id, office_id, draft_id, version_number, title, sections_json,
                    source_refs_json, missing_info_json, review_notes, created_by
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                UUID.randomUUID(), actor.officeId(), draftId, nextVersion, newTitle,
                toJson(sections == null ? List.of() : sections),
                toJson(verifiedRefs),
                toJson(missingInfo == null ? List.of() : missingInfo),
                reviewNotes, actor.id());
        audit.record(actor.officeId(), "ai_draft", draftId.toString(), "update", actor.id(),
                Map.of("version", nextVersion));
        return getDraft(actor, draftId);
    }

    @Transactional
    public DraftView updateDraftSection(CurrentUser actor, UUID draftId, String sectionKey,
                                        int expectedVersionLock, String newContent, String reviewNotes) {
        DraftView existing = getDraft(actor, draftId);
        List<SectionItem> currentSections = existing.latest() == null
                ? List.of() : existing.latest().sections();
        boolean found = false;
        List<SectionItem> nextSections = new ArrayList<>(currentSections.size());
        for (SectionItem item : currentSections) {
            if (sectionKey.equals(item.key())) {
                nextSections.add(new SectionItem(item.key(), item.heading(), newContent));
                found = true;
            } else {
                nextSections.add(item);
            }
        }
        if (!found) {
            throw ApiException.notFound("Section not found: " + sectionKey);
        }
        return updateDraft(actor, draftId, expectedVersionLock, existing.title(), nextSections,
                existing.latest() == null ? List.of() : existing.latest().sourceRefs(),
                existing.latest() == null ? List.of() : existing.latest().missingInfo(),
                reviewNotes);
    }

    @Transactional
    public DraftView approveDraft(CurrentUser actor, UUID draftId, int expectedVersionLock) {
        requireApproveRole(actor, "drafts");
        DraftView existing = getDraft(actor, draftId);
        int updated = jdbc.update("""
                UPDATE ai_drafts
                   SET status = 'APPROVED',
                       approved_at = now(),
                       approved_by = ?,
                       version_lock = version_lock + 1,
                       updated_by = ?,
                       updated_at = now()
                 WHERE office_id = ? AND id = ? AND version_lock = ? AND status <> 'APPROVED'
                """, actor.id(), actor.id(), actor.officeId(), draftId, expectedVersionLock);
        if (updated == 0) {
            DraftView current = getDraft(actor, draftId);
            if ("APPROVED".equals(current.status()) && current.versionLock() == expectedVersionLock) {
                throw ApiException.conflict("Draft version is already approved");
            }
            throw ApiException.conflict(
                    "Draft was modified since you opened it (expected lock " + expectedVersionLock
                            + "). Reload and review the latest version before approving.");
        }
        jdbc.update("""
                INSERT INTO workspace_approval_history (
                    id, office_id, resource_type, resource_id, approved_version, version_lock, approved_by
                ) VALUES (?, ?, 'DRAFT', ?, ?, ?, ?)
                """, UUID.randomUUID(), actor.officeId(), draftId, existing.currentVersion(),
                expectedVersionLock, actor.id());
        audit.record(actor.officeId(), "ai_draft", draftId.toString(), "approve", actor.id(),
                Map.of("approvedVersion", existing.currentVersion(), "versionLock", expectedVersionLock));
        return getDraft(actor, draftId);
    }

    public List<ApprovalHistoryRow> draftApprovals(CurrentUser actor, UUID draftId) {
        getDraft(actor, draftId);
        return approvalHistory(actor.officeId(), "DRAFT", draftId);
    }

    @Transactional
    public SummaryView createSummary(CurrentUser actor, UUID caseId, String summaryType, String language,
                                     String title, Map<String, Object> content,
                                     List<SourceRefValidator.SourceRef> refs,
                                     Map<String, Object> coverage, List<String> warnings) {
        return createSummary(actor, caseId, null, summaryType, language, title, content,
                refs, coverage, warnings);
    }

    @Transactional
    public SummaryView createSummary(CurrentUser actor, UUID caseId, UUID sourceJobId, String summaryType,
                                     String language, String title, Map<String, Object> content,
                                     List<SourceRefValidator.SourceRef> refs,
                                     Map<String, Object> coverage, List<String> warnings) {
        if (sourceJobId != null) {
            List<UUID> existing = jdbc.queryForList(
                    "SELECT id FROM ai_summaries WHERE office_id = ? AND source_job_id = ?",
                    UUID.class, actor.officeId(), sourceJobId);
            if (!existing.isEmpty()) {
                return getSummary(actor, existing.get(0));
            }
        }
        if (summaryType == null || !SUMMARY_TYPES.contains(summaryType)) {
            throw ApiException.badRequest("summaryType must be BRIEF, DETAILED, TIMELINE or CASE_PREP");
        }
        String lang = language == null || language.isBlank() ? "en" : language.trim().toLowerCase();
        if (!LANGUAGES.contains(lang)) {
            throw ApiException.badRequest("language must be one of en, te, hi");
        }
        if (title == null || title.isBlank()) {
            throw ApiException.badRequest("title is required");
        }
        if (caseId != null) {
            requireCaseAccess(actor, caseId);
        }
        List<SourceRefValidator.SourceRef> verifiedRefs = sourceRefs.validate(actor.officeId(), caseId, refs);
        UUID summaryId = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO ai_summaries (
                    id, office_id, case_id, source_job_id, summary_type, language, title,
                    status, current_version, version_lock, created_by, updated_by
                ) VALUES (?, ?, ?, ?, ?, ?, ?, 'DRAFT', 1, 0, ?, ?)
                """,
                summaryId, actor.officeId(), caseId, sourceJobId, summaryType, lang, title.trim(),
                actor.id(), actor.id());
        jdbc.update("""
                INSERT INTO ai_summary_versions (
                    id, office_id, summary_id, version_number, content_json,
                    source_refs_json, coverage_json, warnings_json, created_by
                ) VALUES (?, ?, ?, 1, ?, ?, ?, ?, ?)
                """,
                UUID.randomUUID(), actor.officeId(), summaryId,
                toJson(content == null ? Map.of() : content),
                toJson(verifiedRefs),
                toJson(coverage == null ? Map.of() : coverage),
                toJson(warnings == null ? List.of() : warnings),
                actor.id());
        audit.record(actor.officeId(), "ai_summary", summaryId.toString(), "create", actor.id(),
                Map.of("summaryType", summaryType, "version", 1));
        return getSummary(actor, summaryId);
    }

    public List<SummaryView> listSummaries(CurrentUser actor, UUID caseId) {
        if (caseId != null) {
            requireCaseAccess(actor, caseId);
            return jdbc.query("""
                    SELECT * FROM ai_summaries WHERE office_id = ? AND case_id = ?
                    ORDER BY updated_at DESC LIMIT 100
                    """, this::mapSummaryHeader, actor.officeId(), caseId);
        }
        if ("ADVOCATE".equals(actor.role())) {
            return jdbc.query("""
                    SELECT s.* FROM ai_summaries s
                      LEFT JOIN cases c ON c.office_id = s.office_id AND c.id = s.case_id
                     WHERE s.office_id = ?
                       AND ((s.case_id IS NULL AND s.created_by = ?) OR c.assigned_advocate_id = ?)
                     ORDER BY s.updated_at DESC LIMIT 100
                    """, this::mapSummaryHeader, actor.officeId(), actor.id(), actor.id());
        }
        return jdbc.query("SELECT * FROM ai_summaries WHERE office_id = ? ORDER BY updated_at DESC LIMIT 100",
                this::mapSummaryHeader, actor.officeId());
    }

    public SummaryView getSummary(CurrentUser actor, UUID summaryId) {
        SummaryView base = jdbc.query("SELECT * FROM ai_summaries WHERE office_id = ? AND id = ?",
                this::mapSummaryHeader, actor.officeId(), summaryId)
                .stream().findFirst()
                .orElseThrow(() -> ApiException.notFound("Summary not found"));
        enforceRecordAccess(actor, base.caseId(), base.createdBy());
        SummaryVersionView latest = jdbc.query("""
                SELECT * FROM ai_summary_versions
                 WHERE office_id = ? AND summary_id = ? AND version_number = ?
                """, (rs, i) -> mapSummaryVersion(actor.officeId(), rs),
                actor.officeId(), summaryId, base.currentVersion())
                .stream().findFirst().orElse(null);
        return new SummaryView(base.id(), base.caseId(), base.sourceJobId(), base.summaryType(),
                base.language(), base.title(), base.status(), base.currentVersion(),
                base.versionLock(), base.approvedAt(), base.approvedBy(), base.createdBy(),
                base.updatedBy(), base.createdAt(), base.updatedAt(), latest);
    }

    @Transactional
    public SummaryView updateSummary(CurrentUser actor, UUID summaryId, int expectedVersionLock,
                                     Map<String, Object> content, List<SourceRefValidator.SourceRef> refs,
                                     Map<String, Object> coverage, List<String> warnings) {
        SummaryView existing = getSummary(actor, summaryId);
        List<SourceRefValidator.SourceRef> verifiedRefs =
                sourceRefs.validate(actor.officeId(), existing.caseId(), refs);
        int nextVersion = existing.currentVersion() + 1;
        int updated = jdbc.update("""
                UPDATE ai_summaries
                   SET status = 'DRAFT',
                       approved_at = NULL,
                       approved_by = NULL,
                       current_version = ?,
                       version_lock = version_lock + 1,
                       updated_by = ?,
                       updated_at = now()
                 WHERE office_id = ? AND id = ? AND version_lock = ?
                """, nextVersion, actor.id(), actor.officeId(), summaryId, expectedVersionLock);
        if (updated == 0) {
            throw ApiException.conflict("Summary was modified by another user. Reload and merge your edits.");
        }
        jdbc.update("""
                INSERT INTO ai_summary_versions (
                    id, office_id, summary_id, version_number, content_json,
                    source_refs_json, coverage_json, warnings_json, created_by
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                UUID.randomUUID(), actor.officeId(), summaryId, nextVersion,
                toJson(content == null ? Map.of() : content),
                toJson(verifiedRefs),
                toJson(coverage == null ? Map.of() : coverage),
                toJson(warnings == null ? List.of() : warnings),
                actor.id());
        audit.record(actor.officeId(), "ai_summary", summaryId.toString(), "update", actor.id(),
                Map.of("version", nextVersion));
        return getSummary(actor, summaryId);
    }

    @Transactional
    public SummaryView approveSummary(CurrentUser actor, UUID summaryId, int expectedVersionLock) {
        requireApproveRole(actor, "summaries");
        SummaryView existing = getSummary(actor, summaryId);
        int updated = jdbc.update("""
                UPDATE ai_summaries
                   SET status = 'APPROVED',
                       approved_at = now(),
                       approved_by = ?,
                       version_lock = version_lock + 1,
                       updated_by = ?,
                       updated_at = now()
                 WHERE office_id = ? AND id = ? AND version_lock = ? AND status <> 'APPROVED'
                """, actor.id(), actor.id(), actor.officeId(), summaryId, expectedVersionLock);
        if (updated == 0) {
            SummaryView current = getSummary(actor, summaryId);
            if ("APPROVED".equals(current.status()) && current.versionLock() == expectedVersionLock) {
                throw ApiException.conflict("Summary version is already approved");
            }
            throw ApiException.conflict(
                    "Summary was modified since you opened it (expected lock " + expectedVersionLock
                            + "). Reload and review the latest version before approving.");
        }
        jdbc.update("""
                INSERT INTO workspace_approval_history (
                    id, office_id, resource_type, resource_id, approved_version, version_lock, approved_by
                ) VALUES (?, ?, 'SUMMARY', ?, ?, ?, ?)
                """, UUID.randomUUID(), actor.officeId(), summaryId, existing.currentVersion(),
                expectedVersionLock, actor.id());
        audit.record(actor.officeId(), "ai_summary", summaryId.toString(), "approve", actor.id(),
                Map.of("approvedVersion", existing.currentVersion(), "versionLock", expectedVersionLock));
        return getSummary(actor, summaryId);
    }

    public List<ApprovalHistoryRow> summaryApprovals(CurrentUser actor, UUID summaryId) {
        getSummary(actor, summaryId);
        return approvalHistory(actor.officeId(), "SUMMARY", summaryId);
    }

    public record ExportedDocument(String fileName, String contentType, byte[] bytes) {}

    public ExportedDocument exportDraft(CurrentUser actor, UUID draftId, String format) {
        if ("ASSISTANT".equals(actor.role())) {
            throw ApiException.forbidden("Assistants are not permitted to export drafts");
        }
        String fmt = normalizeExportFormat(format);
        DraftView draft = getDraft(actor, draftId);
        String safe = safeExportBaseName(draft.title()) + "-v" + draft.currentVersion();
        if ("docx".equals(fmt) || "pdf".equals(fmt)) {
            DocxExportService.ExportPayload payload = buildDraftPayload(actor.officeId(), draft);
            if ("docx".equals(fmt)) {
                return new ExportedDocument(safe + ".docx",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                        docxExporter.render(payload));
            }
            return new ExportedDocument(safe + ".pdf", "application/pdf", pdfExporter.render(payload));
        }
        StringBuilder sb = new StringBuilder();
        String stamp = "APPROVED".equals(draft.status())
                ? "APPROVED (v" + draft.currentVersion() + ")"
                : "UNAPPROVED DRAFT (v" + draft.currentVersion() + ") - ADVOCATE REVIEW REQUIRED";
        if ("md".equals(fmt)) {
            sb.append("# ").append(draft.title()).append("\n\n");
            sb.append("> **Status:** ").append(stamp).append("  \n");
            sb.append("> **Type:** ").append(draft.docType()).append(" | **Language:** ").append(draft.language()).append("\n\n");
        } else {
            sb.append(draft.title()).append("\n");
            sb.append("Status: ").append(stamp).append("\n");
            sb.append("Type: ").append(draft.docType()).append(" | Language: ").append(draft.language()).append("\n\n");
        }
        if (draft.latest() != null) {
            for (SectionItem s : draft.latest().sections()) {
                if ("md".equals(fmt)) {
                    sb.append("## ").append(s.heading()).append("\n\n").append(s.content()).append("\n\n");
                } else {
                    sb.append(s.heading()).append("\n").append(s.content()).append("\n\n");
                }
            }
            if (!draft.latest().missingInfo().isEmpty()) {
                sb.append("Missing Information: ").append(String.join(", ", draft.latest().missingInfo())).append("\n\n");
            }
            if (!draft.latest().sourceRefStatuses().isEmpty()) {
                sb.append("Evidence References:\n");
                for (SourceRefStatus st : draft.latest().sourceRefStatuses()) {
                    sb.append("- ").append(st.documentId()).append(" [").append(st.availability()).append("]\n");
                }
            }
        }
        return new ExportedDocument(safe + "." + fmt,
                "md".equals(fmt) ? "text/markdown; charset=utf-8" : "text/plain; charset=utf-8",
                sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    public ExportedDocument exportSummary(CurrentUser actor, UUID summaryId, String format) {
        if ("ASSISTANT".equals(actor.role())) {
            throw ApiException.forbidden("Assistants are not permitted to export summaries");
        }
        String fmt = normalizeExportFormat(format);
        SummaryView sum = getSummary(actor, summaryId);
        String safe = safeExportBaseName(sum.title()) + "-v" + sum.currentVersion();
        if ("docx".equals(fmt) || "pdf".equals(fmt)) {
            DocxExportService.ExportPayload payload = buildSummaryPayload(actor.officeId(), sum);
            if ("docx".equals(fmt)) {
                return new ExportedDocument(safe + ".docx",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                        docxExporter.render(payload));
            }
            return new ExportedDocument(safe + ".pdf", "application/pdf", pdfExporter.render(payload));
        }
        StringBuilder sb = new StringBuilder();
        String stamp = "APPROVED".equals(sum.status())
                ? "APPROVED (v" + sum.currentVersion() + ")"
                : "UNAPPROVED SUMMARY (v" + sum.currentVersion() + ") - ADVOCATE REVIEW REQUIRED";
        sb.append("md".equals(fmt) ? "# " : "").append(sum.title()).append("\n\n");
        sb.append("Status: ").append(stamp).append("\n");
        sb.append("Type: ").append(sum.summaryType()).append(" | Language: ").append(sum.language()).append("\n\n");
        if (sum.latest() != null) {
            sum.latest().content().forEach((k, v) -> sb.append(k).append(": ").append(v).append("\n\n"));
            if (!sum.latest().warnings().isEmpty()) {
                sb.append("Warnings:\n");
                for (String w : sum.latest().warnings()) {
                    sb.append("- ").append(w).append("\n");
                }
            }
        }
        return new ExportedDocument(safe + "." + fmt,
                "md".equals(fmt) ? "text/markdown; charset=utf-8" : "text/plain; charset=utf-8",
                sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private DocxExportService.ExportPayload buildDraftPayload(UUID officeId, DraftView draft) {
        String officeName = lookupOfficeName(officeId);
        String caseRef = lookupCaseRef(officeId, draft.caseId());
        List<DocxExportService.ExportSection> sections = draft.latest() == null ? List.of()
                : draft.latest().sections().stream()
                    .map(s -> new DocxExportService.ExportSection(s.heading(), s.content())).toList();
        List<String> missing = draft.latest() == null ? List.of() : draft.latest().missingInfo();
        List<DocxExportService.ExportRef> refs = mapExportRefs(
                draft.latest() == null ? List.of() : draft.latest().sourceRefs(),
                draft.latest() == null ? List.of() : draft.latest().sourceRefStatuses());
        return new DocxExportService.ExportPayload(
                officeName, draft.title(), "LEGAL DRAFT", draft.docType(), draft.language(),
                draft.status(), draft.currentVersion(), caseRef, draft.approvedAt(),
                sections, missing, "Missing Information & Review Items", refs);
    }

    private DocxExportService.ExportPayload buildSummaryPayload(UUID officeId, SummaryView sum) {
        String officeName = lookupOfficeName(officeId);
        String caseRef = lookupCaseRef(officeId, sum.caseId());
        List<DocxExportService.ExportSection> sections = new ArrayList<>();
        if (sum.latest() != null && sum.latest().content() != null) {
            sum.latest().content().forEach((k, v) -> sections.add(
                    new DocxExportService.ExportSection(formatHeading(k), formatValue(v))));
        }
        List<String> warnings = sum.latest() == null ? List.of() : sum.latest().warnings();
        List<DocxExportService.ExportRef> refs = mapExportRefs(
                sum.latest() == null ? List.of() : sum.latest().sourceRefs(),
                sum.latest() == null ? List.of() : sum.latest().sourceRefStatuses());
        return new DocxExportService.ExportPayload(
                officeName, sum.title(), "CASE SUMMARY", sum.summaryType(), sum.language(),
                sum.status(), sum.currentVersion(), caseRef, sum.approvedAt(),
                sections, warnings, "Warnings & Verification Notes", refs);
    }

    private List<DocxExportService.ExportRef> mapExportRefs(
            List<SourceRefValidator.SourceRef> refs, List<SourceRefStatus> statuses) {
        if (refs == null || refs.isEmpty()) return List.of();
        Map<UUID, String> statusMap = new java.util.HashMap<>();
        if (statuses != null) {
            for (SourceRefStatus st : statuses) statusMap.put(st.documentId(), st.availability());
        }
        return refs.stream().map(r -> new DocxExportService.ExportRef(
                r.documentId() == null ? "—" : r.documentId().toString().substring(0, 8),
                (r.locationType() == null ? "DOC" : r.locationType()) + " " + (r.locationIndex() == null ? "" : r.locationIndex()),
                r.verificationStatus() == null ? "UNVERIFIED" : r.verificationStatus(),
                r.documentId() == null ? "UNKNOWN" : statusMap.getOrDefault(r.documentId(), "UNKNOWN"),
                r.excerpt() == null ? "" : r.excerpt())).toList();
    }

    private String lookupOfficeName(UUID officeId) {
        List<String> names = jdbc.queryForList("SELECT name FROM offices WHERE id = ?", String.class, officeId);
        return names.isEmpty() ? "INNOTURE ADVOCATE" : names.get(0);
    }

    private String lookupCaseRef(UUID officeId, UUID caseId) {
        if (caseId == null) return "Standalone (no linked case)";
        return cases.findByOfficeIdAndId(officeId, caseId)
                .map(c -> c.getCaseNumber() + (c.getTitle() == null ? "" : " — " + c.getTitle()))
                .orElse(caseId.toString());
    }

    private static String formatHeading(String key) {
        if (key == null || key.isBlank()) return "Section";
        String spaced = key.replace('_', ' ').trim();
        return Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
    }

    private static String formatValue(Object v) {
        if (v == null) return "";
        if (v instanceof List<?> list) {
            StringBuilder sb = new StringBuilder();
            for (Object item : list) sb.append("• ").append(item).append('\n');
            return sb.toString().trim();
        }
        return String.valueOf(v);
    }

    private static String safeExportBaseName(String title) {
        String safe = (title == null ? "export" : title).replaceAll("[^A-Za-z0-9._-]", "_");
        return safe.length() > 60 ? safe.substring(0, 60) : safe;
    }

    private static String normalizeExportFormat(String format) {
        String fmt = format == null || format.isBlank() ? "txt" : format.trim().toLowerCase();
        if (!Set.of("txt", "md", "docx", "pdf").contains(fmt)) {
            throw ApiException.badRequest("Supported export formats are: txt, md, docx, pdf.");
        }
        return fmt;
    }

    private List<ApprovalHistoryRow> approvalHistory(UUID officeId, String resourceType, UUID resourceId) {
        return jdbc.query("""
                SELECT id, resource_type, resource_id, approved_version, version_lock, approved_by, approved_at
                  FROM workspace_approval_history
                 WHERE office_id = ? AND resource_type = ? AND resource_id = ?
                 ORDER BY approved_at DESC
                """, (rs, i) -> new ApprovalHistoryRow(
                rs.getObject("id", UUID.class),
                rs.getString("resource_type"),
                rs.getObject("resource_id", UUID.class),
                rs.getInt("approved_version"),
                rs.getInt("version_lock"),
                rs.getObject("approved_by", UUID.class),
                rs.getObject("approved_at", OffsetDateTime.class)),
                officeId, resourceType, resourceId);
    }

    private void requireApproveRole(CurrentUser actor, String target) {
        if ("ASSISTANT".equals(actor.role())) {
            throw ApiException.forbidden("Assistants are not permitted to approve " + target);
        }
    }

    private void enforceRecordAccess(CurrentUser actor, UUID caseId, UUID createdBy) {
        if (caseId != null) {
            requireCaseAccess(actor, caseId);
            return;
        }
        if ("ADVOCATE".equals(actor.role()) && !actor.id().equals(createdBy)) {
            throw ApiException.forbidden("Advocates may access only their own standalone records");
        }
    }

    private CaseEntity requireCaseAccess(CurrentUser actor, UUID caseId) {
        CaseEntity entity = cases.findByOfficeIdAndId(actor.officeId(), caseId)
                .orElseThrow(() -> ApiException.notFound("Case not found"));
        if ("ADVOCATE".equals(actor.role()) && !actor.id().equals(entity.getAssignedAdvocateId())) {
            throw ApiException.forbidden("Advocates may access workspace records only for assigned cases");
        }
        return entity;
    }

    private TemplateView mapTemplate(ResultSet rs, int rowNum) throws SQLException {
        return new TemplateView(
                rs.getObject("id", UUID.class),
                rs.getString("doc_type"),
                rs.getString("jurisdiction"),
                rs.getString("language"),
                rs.getString("template_version"),
                rs.getString("approval_status"),
                rs.getString("title"),
                fromJson(rs.getString("required_fields_json"), new TypeReference<List<String>>() {}, List.of()),
                fromJson(rs.getString("sections_json"), new TypeReference<List<Map<String, String>>>() {}, List.of()));
    }

    private DraftView mapDraftHeader(ResultSet rs, int rowNum) throws SQLException {
        return new DraftView(
                rs.getObject("id", UUID.class),
                rs.getObject("case_id", UUID.class),
                rs.getObject("template_id", UUID.class),
                rs.getObject("source_job_id", UUID.class),
                rs.getString("doc_type"),
                rs.getString("language"),
                rs.getString("title"),
                rs.getString("status"),
                rs.getInt("current_version"),
                rs.getInt("version_lock"),
                rs.getObject("approved_at", OffsetDateTime.class),
                rs.getObject("approved_by", UUID.class),
                rs.getObject("created_by", UUID.class),
                rs.getObject("updated_by", UUID.class),
                rs.getObject("created_at", OffsetDateTime.class),
                rs.getObject("updated_at", OffsetDateTime.class),
                null);
    }

    private DraftVersionView mapDraftVersion(UUID officeId, ResultSet rs) throws SQLException {
        List<SourceRefValidator.SourceRef> refs = fromJson(rs.getString("source_refs_json"),
                new TypeReference<List<SourceRefValidator.SourceRef>>() {}, List.of());
        return new DraftVersionView(
                rs.getObject("id", UUID.class),
                rs.getInt("version_number"),
                rs.getString("title"),
                fromJson(rs.getString("sections_json"), new TypeReference<List<SectionItem>>() {}, List.of()),
                refs,
                resolveSourceRefStatuses(officeId, refs),
                fromJson(rs.getString("missing_info_json"), new TypeReference<List<String>>() {}, List.of()),
                rs.getString("review_notes"),
                rs.getObject("created_by", UUID.class),
                rs.getObject("created_at", OffsetDateTime.class));
    }

    private SummaryView mapSummaryHeader(ResultSet rs, int rowNum) throws SQLException {
        return new SummaryView(
                rs.getObject("id", UUID.class),
                rs.getObject("case_id", UUID.class),
                rs.getObject("source_job_id", UUID.class),
                rs.getString("summary_type"),
                rs.getString("language"),
                rs.getString("title"),
                rs.getString("status"),
                rs.getInt("current_version"),
                rs.getInt("version_lock"),
                rs.getObject("approved_at", OffsetDateTime.class),
                rs.getObject("approved_by", UUID.class),
                rs.getObject("created_by", UUID.class),
                rs.getObject("updated_by", UUID.class),
                rs.getObject("created_at", OffsetDateTime.class),
                rs.getObject("updated_at", OffsetDateTime.class),
                null);
    }

    private SummaryVersionView mapSummaryVersion(UUID officeId, ResultSet rs) throws SQLException {
        List<SourceRefValidator.SourceRef> refs = fromJson(rs.getString("source_refs_json"),
                new TypeReference<List<SourceRefValidator.SourceRef>>() {}, List.of());
        return new SummaryVersionView(
                rs.getObject("id", UUID.class),
                rs.getInt("version_number"),
                fromJson(rs.getString("content_json"), new TypeReference<Map<String, Object>>() {}, Map.of()),
                refs,
                resolveSourceRefStatuses(officeId, refs),
                fromJson(rs.getString("coverage_json"), new TypeReference<Map<String, Object>>() {}, Map.of()),
                fromJson(rs.getString("warnings_json"), new TypeReference<List<String>>() {}, List.of()),
                rs.getObject("created_by", UUID.class),
                rs.getObject("created_at", OffsetDateTime.class));
    }

    /**
     * Resolves live document availability for immutable historical source citations (DEF-023 / §7).
     * Never mutates stored version rows; accurately marks DELETED or PURGED_OR_MISSING documents.
     */
    private List<SourceRefStatus> resolveSourceRefStatuses(UUID officeId, List<SourceRefValidator.SourceRef> refs) {
        if (refs == null || refs.isEmpty()) {
            return List.of();
        }
        List<UUID> ids = refs.stream()
                .map(SourceRefValidator.SourceRef::documentId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
        if (ids.isEmpty()) {
            return List.of();
        }
        String placeholders = String.join(",", java.util.Collections.nCopies(ids.size(), "?"));
        Object[] params = new Object[ids.size() + 1];
        params[0] = officeId;
        for (int i = 0; i < ids.size(); i++) {
            params[i + 1] = ids.get(i);
        }
        java.util.Map<UUID, String> byId = new java.util.HashMap<>();
        jdbc.query("SELECT id, deleted_at, archived_at, superseded_by_document_id FROM documents WHERE office_id = ? AND id IN (" + placeholders + ")",
                rs -> {
                    UUID id = rs.getObject("id", UUID.class);
                    String status;
                    if (rs.getTimestamp("deleted_at") != null) {
                        status = "DELETED";
                    } else if (rs.getObject("superseded_by_document_id") != null) {
                        status = "OUTDATED_VERSION";
                    } else if (rs.getTimestamp("archived_at") != null) {
                        status = "ARCHIVED";
                    } else {
                        status = "ACTIVE";
                    }
                    byId.put(id, status);
                }, params);
        return ids.stream()
                .map(id -> new SourceRefStatus(id, byId.getOrDefault(id, "PURGED_OR_MISSING")))
                .toList();
    }

    private String toJson(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize JSON", ex);
        }
    }

    private <T> T fromJson(String json, TypeReference<T> type, T fallback) {
        if (json == null || json.isBlank()) {
            return fallback;
        }
        try {
            return mapper.readValue(json, type);
        } catch (Exception ex) {
            return fallback;
        }
    }
}
