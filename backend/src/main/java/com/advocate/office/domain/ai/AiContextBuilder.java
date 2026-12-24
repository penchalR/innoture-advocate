package com.advocate.office.domain.ai;

import com.advocate.office.common.ApiException;
import com.advocate.office.domain.casemgmt.CaseEntity;
import com.advocate.office.domain.casemgmt.CaseRepository;
import com.advocate.office.domain.document.DocumentExtraction;
import com.advocate.office.domain.document.DocumentExtractionRepository;
import com.advocate.office.domain.document.DocumentFile;
import com.advocate.office.domain.document.DocumentRepository;
import com.advocate.office.domain.document.DocumentSegment;
import com.advocate.office.domain.document.DocumentSegmentRepository;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Constructs authorized, prompt-injection-resistant generation context from actual
 * case records, selected extracted documents, optional template metadata, and user instructions.
 * Never substitutes fictional fixtures.
 */
@Component
public class AiContextBuilder {

    public record BuiltContext(
            CaseEntity caseEntity,
            Set<UUID> documentIds,
            String sourceTextForDiscrepancyCheck,
            String promptSource) {}

    private final CaseRepository cases;
    private final DocumentRepository documents;
    private final DocumentExtractionRepository extractions;
    private final DocumentSegmentRepository segments;
    private final JdbcTemplate jdbc;
    private final boolean requireCleanScan;

    @org.springframework.beans.factory.annotation.Autowired
    public AiContextBuilder(CaseRepository cases,
                            DocumentRepository documents,
                            DocumentExtractionRepository extractions,
                            DocumentSegmentRepository segments,
                            JdbcTemplate jdbc,
                            @org.springframework.beans.factory.annotation.Value("${app.malware.require-clean:false}")
                            boolean requireCleanScan) {
        this.cases = cases;
        this.documents = documents;
        this.extractions = extractions;
        this.segments = segments;
        this.jdbc = jdbc;
        this.requireCleanScan = requireCleanScan;
    }

    public BuiltContext build(UUID officeId, UUID caseId, List<UUID> requestedDocIds,
                              UUID templateId, String docType, String summaryType,
                              String language, String userInstructions) {
        CaseEntity entity = cases.findByOfficeIdAndId(officeId, caseId)
                .orElseThrow(() -> ApiException.notFound("Case not found"));

        if (requestedDocIds == null || requestedDocIds.isEmpty()) {
            throw ApiException.badRequest("Select at least one extracted document for generation");
        }
        Set<UUID> uniqueIds = new LinkedHashSet<>(requestedDocIds);
        if (uniqueIds.size() > 10) {
            throw ApiException.badRequest("At most 10 source documents may be selected per generation");
        }

        StringBuilder prompt = new StringBuilder();
        StringBuilder discrepancyText = new StringBuilder();
        prompt.append("CASE_ID=").append(entity.getId()).append('\n');
        prompt.append("CASE_NUMBER=").append(safe(entity.getCaseNumber())).append('\n');
        if (docType != null) prompt.append("DOC_TYPE=").append(docType).append('\n');
        if (summaryType != null) prompt.append("SUMMARY_TYPE=").append(summaryType).append('\n');
        prompt.append("LANGUAGE=").append(language == null ? "en" : language).append('\n');

        discrepancyText.append(safe(entity.getCaseNumber())).append(' ')
                .append(safe(entity.getTitle())).append(' ')
                .append(safe(entity.getOppositeParty())).append(' ');

        if (templateId != null) {
            List<String> titles = jdbc.queryForList(
                    "SELECT title || ' [' || approval_status || ']' FROM legal_templates WHERE id = ? AND (office_id IS NULL OR office_id = ?)",
                    String.class, templateId, officeId);
            if (!titles.isEmpty()) {
                prompt.append("TEMPLATE=").append(titles.get(0)).append('\n');
            }
        }
        if (userInstructions != null && !userInstructions.isBlank()) {
            String trimmed = sanitizeControlLines(userInstructions.trim());
            if (trimmed.length() > 1500) {
                trimmed = trimmed.substring(0, 1500);
            }
            prompt.append("USER_INSTRUCTIONS=").append(escapeDelimiters(trimmed.replace('\n', ' '))).append('\n');
        }

        prompt.append("\n<evidence_data untrusted=\"true\">\n");
        boolean firstQuoteSet = false;
        for (UUID docId : uniqueIds) {
            DocumentFile doc = documents.findByOfficeIdAndIdAndDeletedAtIsNull(officeId, docId)
                    .orElseThrow(() -> ApiException.badRequest("Document not found or deleted: " + docId));
            if ("INFECTED".equals(doc.getScanStatus())) {
                throw ApiException.badRequest("Document is quarantined due to malware detection: " + doc.getFileName());
            }
            if (requireCleanScan && !"CLEAN".equals(doc.getScanStatus())) {
                throw ApiException.badRequest(
                        "Document must pass malware scanning before AI generation (" + doc.getScanStatus() + "): "
                                + doc.getFileName());
            }
            if (!caseId.equals(doc.getCaseId())) {
                throw ApiException.badRequest("Document does not belong to the selected case: " + docId);
            }
            DocumentExtraction ext = extractions
                    .findFirstByOfficeIdAndDocumentIdOrderByExtractedAtDesc(officeId, docId)
                    .orElseThrow(() -> ApiException.badRequest(
                            "Document has not been extracted yet: " + doc.getFileName()));
            if (!"EXTRACTED".equals(ext.getStatus())) {
                throw ApiException.badRequest(
                        "Document extraction is not usable (" + ext.getStatus() + "): " + doc.getFileName());
            }
            List<DocumentSegment> docSegs = segments
                    .findByOfficeIdAndExtractionIdOrderByLocationIndexAsc(officeId, ext.getId());
            if (docSegs.isEmpty()) {
                throw ApiException.badRequest("Document has no extracted segments: " + doc.getFileName());
            }
            if (!firstQuoteSet) {
                DocumentSegment first = docSegs.get(0);
                String sample = first.getTextContent().replace('\n', ' ').replace('\r', ' ').trim();
                if (sample.length() > 120) sample = sample.substring(0, 120).trim();
                prompt.append("DOC_ID=").append(docId).append('\n');
                prompt.append("LOC_TYPE=").append(first.getLocationType()).append('\n');
                prompt.append("LOC_INDEX=").append(first.getLocationIndex()).append('\n');
                prompt.append("SAMPLE_QUOTE=").append(escapeDelimiters(sanitizeControlLines(sample))).append('\n');
                firstQuoteSet = true;
            }
            prompt.append("\n[DOCUMENT id=").append(docId)
                    .append(" extractionId=").append(ext.getId()).append("]\n");
            for (DocumentSegment seg : docSegs) {
                prompt.append("[").append(seg.getLocationType()).append(" ")
                        .append(seg.getLocationIndex()).append("] ")
                        .append(escapeDelimiters(sanitizeControlLines(seg.getTextContent()))).append('\n');
                discrepancyText.append(seg.getTextContent()).append('\n');
            }
        }
        prompt.append("</evidence_data>\n");
        if (prompt.length() > 15_500) {
            throw ApiException.badRequest("Selected evidence exceeds maximum prompt budget (15,500 chars). Select fewer documents.");
        }
        return new BuiltContext(entity, uniqueIds, discrepancyText.toString(), prompt.toString());
    }

    /** DEF-027: Prevent untrusted documents from breaking out of <evidence_data> or spoofing control markers. */
    static String escapeDelimiters(String text) {
        if (text == null) return "";
        return text.replace("<", "&lt;").replace(">", "&gt;");
    }

    static String sanitizeControlLines(String text) {
        if (text == null) return "";
        return text
                .replace("[DOCUMENT", "[QUOTED_DOCUMENT")
                .replace("CASE_ID=", "QUOTED_CASE_ID=")
                .replace("DOC_ID=", "QUOTED_DOC_ID=")
                .replace("SAMPLE_QUOTE=", "QUOTED_SAMPLE=");
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }
}
