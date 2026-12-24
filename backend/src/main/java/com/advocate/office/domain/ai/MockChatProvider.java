package com.advocate.office.domain.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Deterministic mock AI provider for development and end-to-end integration tests.
 * Never enabled in production profiles (enforced by AiRoute).
 */
@Component
public class MockChatProvider implements ChatProvider {

    public enum Mode {
        VALID_DRAFT,
        VALID_SUMMARY,
        INVALID_JSON,
        MISSING_CASE_ID,
        FABRICATED_DOC_REF,
        INCOMPLETE,
        TIMEOUT,
        RATE_LIMIT,
        AUTH_ERROR,
        TRANSIENT_ERROR
    }

    private final ObjectMapper mapper = new ObjectMapper();
    private final AtomicReference<Mode> mode = new AtomicReference<>(Mode.VALID_DRAFT);
    private final AtomicReference<String> customResponse = new AtomicReference<>(null);

    public void setMode(Mode next) {
        this.mode.set(next == null ? Mode.VALID_DRAFT : next);
        this.customResponse.set(null);
    }

    public void setCustomResponse(String json) {
        this.customResponse.set(json);
    }

    public void reset() {
        this.mode.set(Mode.VALID_DRAFT);
        this.customResponse.set(null);
    }

    public Mode currentMode() {
        return mode.get();
    }

    @Override
    public Completion generate(AiRoute route, String instructions, String source, int outputLimit)
            throws IOException, ProviderFailure {
        String override = customResponse.get();
        if (override != null) {
            return new Completion(override, 120, Math.min(outputLimit, 250));
        }
        Mode m = mode.get();
        return switch (m) {
            case TIMEOUT -> throw new SocketTimeoutException("Mock provider timeout");
            case RATE_LIMIT -> throw new ProviderFailure("ai_rate_limited", HttpStatus.TOO_MANY_REQUESTS, 0L);
            case AUTH_ERROR -> throw new ProviderFailure("ai_auth_failed", HttpStatus.BAD_GATEWAY, -1L);
            case TRANSIENT_ERROR -> throw new ProviderFailure("ai_provider_unavailable", HttpStatus.SERVICE_UNAVAILABLE, 0L);
            case INVALID_JSON -> new Completion("{not-valid-json", 100, 15);
            case INCOMPLETE -> new Completion("{\"title\":\"Cut off", 100, 10);
            case MISSING_CASE_ID -> new Completion(toJson(Map.of(
                    "docType", "AFFIDAVIT", "language", "en", "title", "Missing Case Id",
                    "sections", List.of(Map.of("key", "facts", "heading", "Facts", "content", "Draft body")),
                    "sourceRefs", List.of(), "missingInfo", List.of(), "uncertaintyNotes", List.of())),
                    100, 80);
            case FABRICATED_DOC_REF -> new Completion(toJson(Map.of(
                    "caseId", extractToken(source, "CASE_ID="),
                    "docType", "AFFIDAVIT", "language", "en", "title", "Fabricated Citation Draft",
                    "sections", List.of(Map.of("key", "facts", "heading", "Facts", "content", "Based on fake doc.")),
                    "sourceRefs", List.of(Map.of(
                            "documentId", UUID.randomUUID().toString(),
                            "locationType", "PARAGRAPH", "locationIndex", 1,
                            "excerpt", "Fabricated excerpt", "claimType", "VERIFIED_QUOTE")),
                    "missingInfo", List.of(), "uncertaintyNotes", List.of())),
                    100, 90);
            case VALID_SUMMARY -> buildValidSummary(source);
            case VALID_DRAFT -> {
                if (instructions != null && instructions.toUpperCase().contains("MODE=SUMMARY")) {
                    yield buildValidSummary(source);
                }
                yield buildValidDraft(source);
            }
        };
    }

    private Completion buildValidDraft(String source) {
        String caseId = extractToken(source, "CASE_ID=");
        String docId = extractToken(source, "DOC_ID=");
        String locType = extractToken(source, "LOC_TYPE=");
        String locIdxStr = extractToken(source, "LOC_INDEX=");
        String excerpt = extractToken(source, "SAMPLE_QUOTE=");
        int locIdx = 1;
        try { locIdx = Integer.parseInt(locIdxStr); } catch (NumberFormatException ignored) {}
        List<Map<String, Object>> refs = docId.isBlank() ? List.of() : List.of(Map.of(
                "documentId", docId,
                "locationType", locType.isBlank() ? "PARAGRAPH" : locType,
                "locationIndex", locIdx,
                "excerpt", excerpt,
                "claimType", excerpt.isBlank() ? "PARAPHRASE" : "VERIFIED_QUOTE"));
        String caseNum = extractToken(source, "CASE_NUMBER=");
        String cleanExcerpt = excerpt.endsWith(".") ? excerpt.substring(0, excerpt.length() - 1) : excerpt;
        String body = "Draft prepared for advocate review for case " + (caseNum.isBlank() ? caseId : caseNum)
                + ". Referenced evidence: " + (cleanExcerpt.isBlank() ? "[no excerpt supplied]" : cleanExcerpt)
                + ". Missing details require advocate confirmation before filing.";
        return new Completion(toJson(Map.of(
                "caseId", caseId,
                "docType", extractTokenOrDefault(source, "DOC_TYPE=", "AFFIDAVIT"),
                "language", extractTokenOrDefault(source, "LANGUAGE=", "en"),
                "title", "Draft for " + (caseNum.isBlank() ? caseId : caseNum),
                "sections", List.of(
                        Map.of("key", "heading", "heading", "Case Heading",
                                "content", "Case No: " + (caseNum.isBlank() ? caseId : caseNum)),
                        Map.of("key", "facts", "heading", "Factual Statement (Unapproved Draft)",
                                "content", body)),
                "sourceRefs", refs,
                "missingInfo", List.of("Advocate verification required before use"),
                "uncertaintyNotes", List.of("Generated by deterministic mock provider for workflow verification"))),
                150, 220);
    }

    private Completion buildValidSummary(String source) {
        String caseId = extractToken(source, "CASE_ID=");
        String docId = extractToken(source, "DOC_ID=");
        String locType = extractToken(source, "LOC_TYPE=");
        String locIdxStr = extractToken(source, "LOC_INDEX=");
        String excerpt = extractToken(source, "SAMPLE_QUOTE=");
        int locIdx = 1;
        try { locIdx = Integer.parseInt(locIdxStr); } catch (NumberFormatException ignored) {}
        List<Map<String, Object>> refs = docId.isBlank() ? List.of() : List.of(Map.of(
                "documentId", docId,
                "locationType", locType.isBlank() ? "PARAGRAPH" : locType,
                "locationIndex", locIdx,
                "excerpt", excerpt,
                "claimType", excerpt.isBlank() ? "PARAPHRASE" : "VERIFIED_QUOTE"));
        String caseNum = extractToken(source, "CASE_NUMBER=");
        return new Completion(toJson(Map.of(
                "caseId", caseId,
                "summaryType", extractTokenOrDefault(source, "SUMMARY_TYPE=", "BRIEF"),
                "language", extractTokenOrDefault(source, "LANGUAGE=", "en"),
                "title", "Summary for " + (caseNum.isBlank() ? caseId : caseNum),
                "summary", "Case summary prepared for advocate review. Source quote: "
                        + (excerpt.isBlank() ? "[none]" : excerpt),
                "keyFacts", List.of("Case reference: " + (caseNum.isBlank() ? caseId : caseNum)),
                "disputedPoints", List.of("Disputed issues require advocate verification"),
                "sourceRefs", refs,
                "warnings", List.of("Unapproved AI-generated summary; verify against original record"))),
                140, 180);
    }

    private String toJson(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (Exception ex) {
            throw new IllegalStateException("Mock serialization failed", ex);
        }
    }

    private static String extractToken(String source, String key) {
        if (source == null) return "";
        int idx = source.indexOf(key);
        if (idx < 0) return "";
        int start = idx + key.length();
        int end = source.indexOf('\n', start);
        return (end < 0 ? source.substring(start) : source.substring(start, end)).trim();
    }

    private static String extractTokenOrDefault(String source, String key, String fallback) {
        String v = extractToken(source, key);
        return v.isBlank() ? fallback : v;
    }
}
