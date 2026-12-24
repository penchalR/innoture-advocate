package com.advocate.office.domain.document;

import java.util.List;

/**
 * Isolated document text extraction boundary (spec sections 15 & 19).
 * Adding Apache PDFBox or an approved OCR adapter only plugs in here.
 */
public interface DocumentExtractor {

    record Segment(String locationType, int locationIndex, String text) {}

    record ExtractionResult(String status, List<Segment> segments, String warningCode, String warningMessage) {}

    ExtractionResult extract(String contentType, byte[] bytes);
}
