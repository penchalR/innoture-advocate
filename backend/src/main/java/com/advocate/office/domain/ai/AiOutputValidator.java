package com.advocate.office.domain.ai;

import com.advocate.office.common.ApiException;
import com.advocate.office.domain.workspace.DraftAndSummaryService;
import com.advocate.office.domain.workspace.SourceRefValidator;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Strict schema & evidence validation for AI-generated drafts and summaries.
 * Rejects malformed/truncated JSON, missing caseId, empty sections, fabricated
 * document IDs, and unverified quotations before anything is persisted.
 */
@Component
public class AiOutputValidator {

    private static final int MAX_OUTPUT_CHARS = 50_000;
    private static final Set<String> DOC_TYPES = Set.of("AFFIDAVIT", "LEGAL_NOTICE");
    private static final Set<String> SUMMARY_TYPES = Set.of("BRIEF", "DETAILED", "TIMELINE", "CASE_PREP");
    private static final Set<String> LANGUAGES = Set.of("en", "te", "hi");

    public record ValidatedDraft(
            String docType,
            String language,
            String title,
            List<DraftAndSummaryService.SectionItem> sections,
            List<SourceRefValidator.SourceRef> sourceRefs,
            List<String> missingInfo,
            List<String> uncertaintyNotes) {}

    public record ValidatedSummary(
            String summaryType,
            String language,
            String title,
            Map<String, Object> content,
            List<SourceRefValidator.SourceRef> sourceRefs,
            Map<String, Object> coverage,
            List<String> warnings) {}

    private final ObjectMapper mapper;
    private final SourceRefValidator sourceRefValidator;

    public AiOutputValidator(ObjectMapper mapper, SourceRefValidator sourceRefValidator) {
        this.mapper = mapper;
        this.sourceRefValidator = sourceRefValidator;
    }

    public ValidatedDraft validateDraft(UUID officeId, UUID expectedCaseId, Set<UUID> selectedDocIds,
                                        String rawSourceText, String rawJson) {
        JsonNode root = parseStrict(rawJson);
        verifyCaseId(root, expectedCaseId);
        String docType = requireText(root, "docType");
        if (!DOC_TYPES.contains(docType)) {
            throw invalid("Unsupported docType in AI output: " + docType);
        }
        String language = requireLanguage(root);
        String title = requireText(root, "title");
        if (title.length() > 300) {
            throw invalid("AI draft title exceeds 300 characters");
        }
        JsonNode sectionsNode = root.get("sections");
        if (sectionsNode == null || !sectionsNode.isArray() || sectionsNode.isEmpty()) {
            throw invalid("AI draft must contain at least one section");
        }
        List<DraftAndSummaryService.SectionItem> sections = new ArrayList<>();
        StringBuilder combinedText = new StringBuilder();
        for (JsonNode s : sectionsNode) {
            if (!s.isObject()) {
                throw invalid("Each AI draft section must be a JSON object");
            }
            String key = requireText(s, "key");
            String heading = requireText(s, "heading");
            String content = requireText(s, "content");
            sections.add(new DraftAndSummaryService.SectionItem(key, heading, content));
            combinedText.append(content).append('\n');
        }
        List<SourceRefValidator.SourceRef> verifiedRefs =
                parseAndVerifyRefs(officeId, expectedCaseId, selectedDocIds, root.get("sourceRefs"));
        List<String> missingInfo = readStringList(root.get("missingInfo"));
        List<String> uncertaintyNotes = new ArrayList<>(readStringList(root.get("uncertaintyNotes")));

        List<String> unmatched = SourceRefValidator.findUnmatchedAmountsOrYears(rawSourceText, combinedText.toString());
        if (!unmatched.isEmpty()) {
            uncertaintyNotes.add("Review unmatched amounts/years not found in source: " + String.join(", ", unmatched));
        }
        return new ValidatedDraft(docType, language, title, sections, verifiedRefs, missingInfo, uncertaintyNotes);
    }

    public ValidatedSummary validateSummary(UUID officeId, UUID expectedCaseId, Set<UUID> selectedDocIds,
                                            String rawSourceText, String rawJson) {
        JsonNode root = parseStrict(rawJson);
        verifyCaseId(root, expectedCaseId);
        String summaryType = requireText(root, "summaryType");
        if (!SUMMARY_TYPES.contains(summaryType)) {
            throw invalid("Unsupported summaryType in AI output: " + summaryType);
        }
        String language = requireLanguage(root);
        String title = requireText(root, "title");
        if (title.length() > 300) {
            throw invalid("AI summary title exceeds 300 characters");
        }
        String summary = requireText(root, "summary");
        List<String> keyFacts = readStringList(root.get("keyFacts"));
        List<String> disputedPoints = readStringList(root.get("disputedPoints"));
        List<String> warnings = new ArrayList<>(readStringList(root.get("warnings")));

        List<SourceRefValidator.SourceRef> verifiedRefs =
                parseAndVerifyRefs(officeId, expectedCaseId, selectedDocIds, root.get("sourceRefs"));

        List<String> unmatched = SourceRefValidator.findUnmatchedAmountsOrYears(rawSourceText,
                summary + " " + String.join(" ", keyFacts));
        if (!unmatched.isEmpty()) {
            warnings.add("Review unmatched amounts/years not found in source: " + String.join(", ", unmatched));
        }

        Map<String, Object> content = new LinkedHashMap<>();
        content.put("summary", summary);
        content.put("keyFacts", keyFacts);
        content.put("disputedPoints", disputedPoints);
        Map<String, Object> coverage = Map.of(
                "selectedDocumentCount", selectedDocIds == null ? 0 : selectedDocIds.size(),
                "verifiedCitationCount", verifiedRefs.size());
        return new ValidatedSummary(summaryType, language, title, content, verifiedRefs, coverage, warnings);
    }

    private JsonNode parseStrict(String raw) {
        if (raw == null || raw.isBlank()) {
            throw invalid("AI output is empty");
        }
        if (raw.length() > MAX_OUTPUT_CHARS) {
            throw invalid("AI output exceeds maximum permitted size");
        }
        try {
            JsonNode node = mapper.readTree(raw.trim());
            if (node == null || !node.isObject()) {
                throw invalid("AI output must be a JSON object");
            }
            return node;
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw invalid("AI output is malformed or truncated JSON");
        }
    }

    private void verifyCaseId(JsonNode root, UUID expectedCaseId) {
        String actual = requireText(root, "caseId");
        UUID parsed;
        try {
            parsed = UUID.fromString(actual);
        } catch (IllegalArgumentException ex) {
            throw invalid("AI output caseId is not a valid UUID");
        }
        if (!expectedCaseId.equals(parsed)) {
            throw invalid("AI output caseId does not match the authorized case");
        }
    }

    private String requireLanguage(JsonNode root) {
        String lang = requireText(root, "language").toLowerCase();
        if (!LANGUAGES.contains(lang)) {
            throw invalid("Unsupported language in AI output: " + lang);
        }
        return lang;
    }

    private List<SourceRefValidator.SourceRef> parseAndVerifyRefs(
            UUID officeId, UUID caseId, Set<UUID> selectedDocIds, JsonNode refsNode) {
        if (refsNode == null || refsNode.isNull()) {
            return List.of();
        }
        if (!refsNode.isArray()) {
            throw invalid("AI output sourceRefs must be an array");
        }
        List<SourceRefValidator.SourceRef> parsed = new ArrayList<>();
        for (JsonNode r : refsNode) {
            if (!r.isObject()) {
                throw invalid("Each sourceRef must be a JSON object");
            }
            UUID docId;
            try {
                docId = UUID.fromString(requireText(r, "documentId"));
            } catch (IllegalArgumentException ex) {
                throw invalid("Invalid documentId in AI output sourceRefs");
            }
            if (selectedDocIds != null && !selectedDocIds.isEmpty() && !selectedDocIds.contains(docId)) {
                throw invalid("AI output references a document outside the authorized selection: " + docId);
            }
            String locType = optText(r, "locationType");
            Integer locIdx = r.has("locationIndex") && r.get("locationIndex").isInt()
                    ? r.get("locationIndex").asInt() : null;
            String excerpt = optText(r, "excerpt");
            String claimType = optText(r, "claimType");
            parsed.add(new SourceRefValidator.SourceRef(docId, locType, locIdx, excerpt,
                    claimType, null, null, null, null));
        }
        return sourceRefValidator.validate(officeId, caseId, parsed, selectedDocIds);
    }

    private static String requireText(JsonNode node, String field) {
        JsonNode child = node.get(field);
        if (child == null || !child.isTextual() || child.asText().isBlank()) {
            throw invalid("Missing or empty required AI output field: " + field);
        }
        return child.asText().trim();
    }

    private static String optText(JsonNode node, String field) {
        JsonNode child = node.get(field);
        return (child != null && child.isTextual() && !child.asText().isBlank())
                ? child.asText().trim() : null;
    }

    private static List<String> readStringList(JsonNode node) {
        if (node == null || node.isNull()) {
            return List.of();
        }
        if (!node.isArray()) {
            throw invalid("Expected a JSON array of strings in AI output");
        }
        List<String> out = new ArrayList<>();
        for (JsonNode item : node) {
            if (item.isTextual() && !item.asText().isBlank()) {
                out.add(item.asText().trim());
            }
        }
        return out;
    }

    private static ApiException invalid(String message) {
        return new ApiException(org.springframework.http.HttpStatus.UNPROCESSABLE_ENTITY,
                "invalid_ai_output", message);
    }
}
