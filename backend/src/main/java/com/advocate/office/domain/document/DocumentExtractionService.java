package com.advocate.office.domain.document;

import com.advocate.office.common.ApiException;
import com.advocate.office.common.CurrentUser;
import com.advocate.office.domain.audit.AuditService;
import java.io.IOException;
import java.io.InputStream;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Extracts and persists text segments with paragraph locations for an authorized document.
 * Reuses existing extraction for identical (office, document, sha256).
 */
@Service
public class DocumentExtractionService {

    public record SegmentView(String locationType, int locationIndex, String text) {}

    public record ExtractionView(UUID id, UUID documentId, String documentSha256, String status,
                                 int segmentCount, int charCount, String warningCode, String warningMessage,
                                 OffsetDateTime extractedAt, List<SegmentView> segments) {}

    private final DocumentService documentService;
    private final DocumentRepository documents;
    private final DocumentStorage storage;
    private final DocumentExtractor extractor;
    private final DocumentExtractionRepository extractions;
    private final DocumentSegmentRepository segments;
    private final AuditService audit;

    public DocumentExtractionService(DocumentService documentService, DocumentRepository documents,
                                     DocumentStorage storage, DocumentExtractor extractor,
                                     DocumentExtractionRepository extractions,
                                     DocumentSegmentRepository segments, AuditService audit) {
        this.documentService = documentService;
        this.documents = documents;
        this.storage = storage;
        this.extractor = extractor;
        this.extractions = extractions;
        this.segments = segments;
        this.audit = audit;
    }

    @Transactional
    public ExtractionView extract(CurrentUser actor, UUID documentId) {
        DocumentFile document = documentService.get(actor, documentId);
        documentService.ensureScanPermitted(document);
        if (document.getSha256() != null) {
            var cached = extractions.findByOfficeIdAndDocumentIdAndDocumentSha256(
                    actor.officeId(), document.getId(), document.getSha256());
            if (cached.isPresent()) {
                // DEF-028: Never lock a document into a stale PARSER_UNAVAILABLE cache entry
                // once a parser (e.g., Apache PDFBox 3.0.8) becomes available.
                if (!"PARSER_UNAVAILABLE".equals(cached.get().getStatus())) {
                    return view(actor.officeId(), cached.get());
                }
                extractions.delete(cached.get());
                extractions.flush();
            }
        }
        byte[] bytes;
        try (InputStream in = storage.open(document.getStorageKey())) {
            bytes = in.readNBytes((int) DocumentService.MAX_UPLOAD_BYTES + 1);
            if (bytes.length > DocumentService.MAX_UPLOAD_BYTES) {
                throw ApiException.payloadTooLarge("Stored file exceeds the 20 MiB extraction limit");
            }
        } catch (IOException ex) {
            throw ApiException.conflict("Stored file could not be read for extraction");
        }

        DocumentExtractor.ExtractionResult result = extractor.extract(document.getContentType(), bytes);
        int totalChars = result.segments().stream().mapToInt(s -> s.text().length()).sum();

        DocumentExtraction extraction = new DocumentExtraction();
        extraction.setId(UUID.randomUUID());
        extraction.setOfficeId(actor.officeId());
        extraction.setDocumentId(document.getId());
        extraction.setDocumentSha256(document.getSha256());
        extraction.setStatus(result.status());
        extraction.setSegmentCount(result.segments().size());
        extraction.setCharCount(totalChars);
        extraction.setWarningCode(result.warningCode());
        extraction.setWarningMessage(result.warningMessage());
        extraction.setExtractedAt(OffsetDateTime.now());
        DocumentExtraction saved = extractions.save(extraction);

        List<DocumentSegment> rows = new ArrayList<>(result.segments().size());
        for (DocumentExtractor.Segment seg : result.segments()) {
            DocumentSegment row = new DocumentSegment();
            row.setId(UUID.randomUUID());
            row.setOfficeId(actor.officeId());
            row.setExtractionId(saved.getId());
            row.setLocationType(seg.locationType());
            row.setLocationIndex(seg.locationIndex());
            row.setTextContent(seg.text());
            rows.add(row);
        }
        if (!rows.isEmpty()) {
            segments.saveAll(rows);
        }

        // Map PARSER_UNAVAILABLE to NOT_PROCESSED on documents.extraction_status (V3 CHECK constraint).
        String docStatus = switch (result.status()) {
            case "EXTRACTED" -> "EXTRACTED";
            case "OCR_REQUIRED" -> "OCR_REQUIRED";
            case "FAILED" -> "FAILED";
            default -> "NOT_PROCESSED";
        };
        // DEF-022: Atomic conditional update prevents concurrent extract from clearing soft-delete columns.
        // Throwing rolls back the newly inserted extraction and segments if the document was deleted/purged.
        int updated = documents.updateExtractionStatusIfActive(actor.officeId(), document.getId(), docStatus);
        if (updated == 0) {
            throw ApiException.notFound("Document not found");
        }

        audit.record(actor.officeId(), "document_extraction", saved.getId().toString(), "extract", actor.id(),
                Map.of("documentId", document.getId().toString(), "status", result.status(),
                        "segmentCount", result.segments().size()));
        return new ExtractionView(saved.getId(), saved.getDocumentId(), saved.getDocumentSha256(),
                saved.getStatus(), saved.getSegmentCount(), saved.getCharCount(),
                saved.getWarningCode(), saved.getWarningMessage(), saved.getExtractedAt(),
                result.segments().stream()
                        .map(s -> new SegmentView(s.locationType(), s.locationIndex(), s.text()))
                        .toList());
    }

    public ExtractionView latest(CurrentUser actor, UUID documentId) {
        DocumentFile document = documentService.get(actor, documentId);
        DocumentExtraction extraction = extractions
                .findFirstByOfficeIdAndDocumentIdOrderByExtractedAtDesc(actor.officeId(), document.getId())
                .orElseThrow(() -> ApiException.notFound("No extraction recorded for this document"));
        return view(actor.officeId(), extraction);
    }

    private ExtractionView view(UUID officeId, DocumentExtraction e) {
        List<SegmentView> segs = segments
                .findByOfficeIdAndExtractionIdOrderByLocationIndexAsc(officeId, e.getId()).stream()
                .map(s -> new SegmentView(s.getLocationType(), s.getLocationIndex(), s.getTextContent()))
                .toList();
        return new ExtractionView(e.getId(), e.getDocumentId(), e.getDocumentSha256(),
                e.getStatus(), e.getSegmentCount(), e.getCharCount(),
                e.getWarningCode(), e.getWarningMessage(), e.getExtractedAt(), segs);
    }
}
