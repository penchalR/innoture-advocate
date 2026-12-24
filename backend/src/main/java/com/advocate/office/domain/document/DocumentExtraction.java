package com.advocate.office.domain.document;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "document_extractions")
public class DocumentExtraction {

    @Id
    private UUID id;

    @Column(name = "office_id", nullable = false)
    private UUID officeId;

    @Column(name = "document_id", nullable = false)
    private UUID documentId;

    @Column(name = "document_sha256", length = 64)
    private String documentSha256;

    @Column(name = "status", nullable = false, length = 30)
    private String status;

    @Column(name = "segment_count", nullable = false)
    private int segmentCount;

    @Column(name = "char_count", nullable = false)
    private int charCount;

    @Column(name = "warning_code", length = 60)
    private String warningCode;

    @Column(name = "warning_message", length = 500)
    private String warningMessage;

    @Column(name = "extracted_at", nullable = false)
    private OffsetDateTime extractedAt;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getOfficeId() { return officeId; }
    public void setOfficeId(UUID officeId) { this.officeId = officeId; }

    public UUID getDocumentId() { return documentId; }
    public void setDocumentId(UUID documentId) { this.documentId = documentId; }

    public String getDocumentSha256() { return documentSha256; }
    public void setDocumentSha256(String documentSha256) { this.documentSha256 = documentSha256; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public int getSegmentCount() { return segmentCount; }
    public void setSegmentCount(int segmentCount) { this.segmentCount = segmentCount; }

    public int getCharCount() { return charCount; }
    public void setCharCount(int charCount) { this.charCount = charCount; }

    public String getWarningCode() { return warningCode; }
    public void setWarningCode(String warningCode) { this.warningCode = warningCode; }

    public String getWarningMessage() { return warningMessage; }
    public void setWarningMessage(String warningMessage) { this.warningMessage = warningMessage; }

    public OffsetDateTime getExtractedAt() { return extractedAt; }
    public void setExtractedAt(OffsetDateTime extractedAt) { this.extractedAt = extractedAt; }
}
