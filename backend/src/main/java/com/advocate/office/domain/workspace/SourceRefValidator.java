package com.advocate.office.domain.workspace;

import com.advocate.office.common.ApiException;
import com.advocate.office.domain.document.DocumentExtractionRepository;
import com.advocate.office.domain.document.DocumentRepository;
import com.advocate.office.domain.document.DocumentSegment;
import com.advocate.office.domain.document.DocumentSegmentRepository;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Real evidence validation for source citations (ERR-063) and basic amount/year
 * discrepancy detection between source text and generated text (ERR-066).
 *
 * Validates office ownership, case association, document existence, extraction status,
 * page/paragraph segment existence, optional text offsets, and controlled normalized
 * excerpt matching against actual stored segment text.
 */
@Component
public class SourceRefValidator {

    private static final Set<String> LOCATION_TYPES = Set.of("PAGE", "PARAGRAPH");
    private static final Set<String> CLAIM_TYPES = Set.of(
            "VERIFIED_QUOTE", "PARAPHRASE", "USER_PROVIDED", "UNSUPPORTED", "MISSING_INFO");
    private static final Pattern NUMBER_OR_YEAR = Pattern.compile(
            "(?:₹|INR|Rs\\.?\\s*)?\\d[\\d,]*(?:\\.\\d{1,2})?", Pattern.CASE_INSENSITIVE);
    private static final Pattern CONTEXT_NEGATION = Pattern.compile(
            "\\b(not|never|no|none|without|denies|denied|disputes|disputed|allegedly|cannot|can't|didn't|doesn't|unverified)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    public record SourceRef(
            UUID documentId,
            String locationType,
            Integer locationIndex,
            String excerpt,
            String claimType,
            UUID extractionId,
            Integer startOffset,
            Integer endOffset,
            String verificationStatus) {

        /** Backward-compatible 4-arg constructor for existing callers/tests. */
        public SourceRef(UUID documentId, String locationType, Integer locationIndex, String excerpt) {
            this(documentId, locationType, locationIndex, excerpt, null, null, null, null, null);
        }
    }

    private final DocumentRepository documents;
    private final DocumentExtractionRepository extractions;
    private final DocumentSegmentRepository segments;

    @Autowired
    public SourceRefValidator(DocumentRepository documents,
                              DocumentExtractionRepository extractions,
                              DocumentSegmentRepository segments) {
        this.documents = documents;
        this.extractions = extractions;
        this.segments = segments;
    }

    public List<SourceRef> validate(UUID officeId, UUID caseId, List<SourceRef> refs) {
        return validate(officeId, caseId, refs, null);
    }

    public List<SourceRef> validate(UUID officeId, UUID caseId, List<SourceRef> refs,
                                    Set<UUID> allowedDocumentIds) {
        if (refs == null || refs.isEmpty()) {
            return List.of();
        }
        if (refs.size() > 100) {
            throw ApiException.badRequest("At most 100 source references are permitted per version");
        }
        List<SourceRef> verified = new ArrayList<>(refs.size());
        for (SourceRef ref : refs) {
            if (ref == null || ref.documentId() == null) {
                throw ApiException.badRequest("Each source reference must include a documentId");
            }
            if (allowedDocumentIds != null && !allowedDocumentIds.isEmpty()
                    && !allowedDocumentIds.contains(ref.documentId())) {
                throw ApiException.badRequest(
                        "Source reference is not among the selected documents: " + ref.documentId());
            }
            var doc = documents.findByOfficeIdAndIdAndDeletedAtIsNull(officeId, ref.documentId())
                    .orElseThrow(() -> ApiException.badRequest(
                            "Unknown or unavailable source reference: " + ref.documentId()));
            if (caseId != null && !caseId.equals(doc.getCaseId())) {
                throw ApiException.badRequest(
                        "Source reference does not belong to the selected case: " + ref.documentId());
            }
            String claimType = ref.claimType() == null || ref.claimType().isBlank()
                    ? (ref.excerpt() != null && !ref.excerpt().isBlank() ? "VERIFIED_QUOTE" : "PARAPHRASE")
                    : ref.claimType().trim().toUpperCase();
            if (!CLAIM_TYPES.contains(claimType)) {
                throw ApiException.badRequest("Invalid claimType: " + ref.claimType());
            }
            // DEF-030: Never permit claimType=VERIFIED_QUOTE without an actual quotation excerpt.
            if ("VERIFIED_QUOTE".equals(claimType) && (ref.excerpt() == null || ref.excerpt().isBlank())) {
                throw ApiException.badRequest(
                        "VERIFIED_QUOTE requires a non-empty excerpt to verify against extracted text");
            }

            UUID extractionId = ref.extractionId();
            String verificationStatus = "UNVERIFIED";

            if (ref.locationType() != null) {
                if (!LOCATION_TYPES.contains(ref.locationType())) {
                    throw ApiException.badRequest("locationType must be PAGE or PARAGRAPH");
                }
                if (ref.locationIndex() == null || ref.locationIndex() < 1) {
                    throw ApiException.badRequest("locationIndex must be at least 1");
                }
                var latestOpt = extractions.findFirstByOfficeIdAndDocumentIdOrderByExtractedAtDesc(
                        officeId, doc.getId());
                if (latestOpt.isPresent()) {
                    var latest = latestOpt.get();
                    if (ref.extractionId() != null && !ref.extractionId().equals(latest.getId())) {
                        throw ApiException.badRequest(
                                "Extraction version does not match the current extraction for document: "
                                        + ref.documentId());
                    }
                    extractionId = latest.getId();
                    List<DocumentSegment> docSegs = segments
                            .findByOfficeIdAndExtractionIdOrderByLocationIndexAsc(officeId, latest.getId());
                    Optional<DocumentSegment> match = docSegs.stream()
                            .filter(s -> s.getLocationIndex() == ref.locationIndex()
                                    && ref.locationType().equals(s.getLocationType()))
                            .findFirst();
                    if (match.isEmpty()) {
                        throw ApiException.badRequest(
                                "Source location " + ref.locationType() + " " + ref.locationIndex()
                                        + " not found for document: " + ref.documentId());
                    }
                    String segText = match.get().getTextContent();
                    if (ref.startOffset() != null || ref.endOffset() != null) {
                        int start = ref.startOffset() == null ? -1 : ref.startOffset();
                        int end = ref.endOffset() == null ? -1 : ref.endOffset();
                        if (start < 0 || end <= start || end > segText.length()) {
                            throw ApiException.badRequest(
                                    "Invalid text offsets for document segment: " + ref.documentId());
                        }
                        if (ref.excerpt() != null && !ref.excerpt().isBlank()) {
                            String slice = normalizeText(segText.substring(start, end));
                            if (!slice.equals(normalizeText(ref.excerpt()))) {
                                throw ApiException.badRequest(
                                        "Referenced excerpt does not match text at the specified offsets");
                            }
                        }
                    }
                    if (ref.excerpt() != null && !ref.excerpt().isBlank()) {
                        String normExcerpt = normalizeText(ref.excerpt());
                        String normSeg = normalizeText(segText);
                        int matchPos = normSeg.indexOf(normExcerpt);
                        if (matchPos < 0) {
                            throw ApiException.badRequest(
                                    "Referenced excerpt could not be verified in extracted text for document: "
                                            + ref.documentId());
                        }
                        verificationStatus = hasPrecedingNegationContext(normSeg, matchPos)
                                ? "VERIFIED_WITH_CONTEXT_WARNING" : "VERIFIED_QUOTE";
                    } else {
                        verificationStatus = "SEGMENT_LOCATED";
                    }
                } else if (ref.excerpt() != null && !ref.excerpt().isBlank()) {
                    throw ApiException.badRequest(
                            "Document has no extracted text to verify excerpt: " + ref.documentId());
                }
            } else if ("VERIFIED_QUOTE".equals(claimType) && ref.excerpt() != null && !ref.excerpt().isBlank()) {
                // Verify quotation exists anywhere in the latest extraction of this document.
                var latest = extractions.findFirstByOfficeIdAndDocumentIdOrderByExtractedAtDesc(
                                officeId, doc.getId())
                        .orElseThrow(() -> ApiException.badRequest(
                                "Document has no extracted text to verify quotation: " + ref.documentId()));
                extractionId = latest.getId();
                String normExcerpt = normalizeText(ref.excerpt());
                Optional<String> matchedSeg = segments
                        .findByOfficeIdAndExtractionIdOrderByLocationIndexAsc(officeId, latest.getId())
                        .stream()
                        .map(s -> normalizeText(s.getTextContent()))
                        .filter(ns -> ns.contains(normExcerpt))
                        .findFirst();
                if (matchedSeg.isEmpty()) {
                    throw ApiException.badRequest(
                            "Referenced quotation could not be verified in document: " + ref.documentId());
                }
                int pos = matchedSeg.get().indexOf(normExcerpt);
                verificationStatus = hasPrecedingNegationContext(matchedSeg.get(), pos)
                        ? "VERIFIED_WITH_CONTEXT_WARNING" : "VERIFIED_QUOTE";
            }

            verified.add(new SourceRef(
                    ref.documentId(), ref.locationType(), ref.locationIndex(),
                    ref.excerpt(), claimType, extractionId,
                    ref.startOffset(), ref.endOffset(), verificationStatus));
        }
        return verified;
    }

    private static boolean hasPrecedingNegationContext(String normalizedSegment, int matchPos) {
        if (matchPos <= 0) {
            return false;
        }
        int windowStart = Math.max(0, matchPos - 30);
        String prefix = normalizedSegment.substring(windowStart, matchPos);
        // Ignore negation in a previous sentence separated by terminal punctuation.
        int lastSentence = Math.max(prefix.lastIndexOf('.'), Math.max(prefix.lastIndexOf(';'), prefix.lastIndexOf('\n')));
        if (lastSentence >= 0) {
            prefix = prefix.substring(lastSentence + 1);
        }
        return CONTEXT_NEGATION.matcher(prefix).find();
    }

    /**
     * Controlled normalization for legitimate Unicode/whitespace/punctuation differences.
     * Preserves words, numbers, dates, and negations so materially altered quotations fail.
     */
    public static String normalizeText(String input) {
        if (input == null) {
            return "";
        }
        String nfc = Normalizer.normalize(input, Normalizer.Form.NFC);
        String unified = nfc
                .replace('\u2018', '\'').replace('\u2019', '\'')
                .replace('\u201C', '"').replace('\u201D', '"')
                .replace('\u2013', '-').replace('\u2014', '-')
                .replace('\u00A0', ' ');
        return WHITESPACE.matcher(unified.trim()).replaceAll(" ");
    }

    /**
     * Flags monetary amounts or 4-digit years appearing in generated text that are
     * absent from supplied source text (ERR-066). Review warning only, not legal proof.
     */
    public static List<String> findUnmatchedAmountsOrYears(String sourceText, String generatedText) {
        if (generatedText == null || generatedText.isBlank()) {
            return List.of();
        }
        Set<String> sourceTokens = extractSignificantTokens(sourceText == null ? "" : sourceText);
        List<String> unmatched = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String token : extractSignificantTokens(generatedText)) {
            if (!sourceTokens.contains(token) && seen.add(token)) {
                unmatched.add(token);
            }
        }
        return unmatched;
    }

    private static Set<String> extractSignificantTokens(String text) {
        Set<String> tokens = new HashSet<>();
        Matcher m = NUMBER_OR_YEAR.matcher(text);
        while (m.find()) {
            String raw = m.group().trim();
            String digits = raw.replaceAll("[^0-9.]", "");
            boolean hasCurrency = raw.toLowerCase().matches(".*(₹|inr|rs).*");
            boolean isFourDigitYear = digits.matches("(18|19|20)\\d{2}");
            boolean isLargeNumber = digits.replace(",", "").length() >= 4;
            if (hasCurrency || isFourDigitYear || isLargeNumber) {
                tokens.add(digits);
            }
        }
        return tokens;
    }
}
