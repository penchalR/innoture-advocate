package com.advocate.office.domain.document;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "documents")
public class DocumentFile {

    @Id
    private UUID id;

    @Column(name = "office_id", nullable = false)
    private UUID officeId;

    @Column(name = "case_id", nullable = false)
    private UUID caseId;

    @Column(name = "doc_type")
    private String docType;

    @Column(name = "file_name", nullable = false)
    private String fileName;

    @Column(name = "storage_key", nullable = false)
    private String storageKey;

    @Column(name = "content_type")
    private String contentType;

    @Column(name = "size_bytes")
    private Long sizeBytes;

    @Column(name = "uploaded_by")
    private UUID uploadedBy;

    @Column(name = "uploaded_at", nullable = false)
    private LocalDateTime uploadedAt;

    @Column(name = "sha256", length = 64)
    private String sha256;

    @Column(name = "extraction_status", nullable = false, length = 30)
    private String extractionStatus = "NOT_PROCESSED";

    @Column(name = "scan_status", nullable = false, length = 30)
    private String scanStatus = "SCAN_PENDING";

    @Column(name = "scan_engine", length = 60)
    private String scanEngine;

    @Column(name = "scan_reason", length = 500)
    private String scanReason;

    @Column(name = "scanned_at")
    private LocalDateTime scannedAt;

    @Column(name = "version_number", nullable = false)
    private Integer versionNumber = 1;

    @Column(name = "replaces_document_id")
    private UUID replacesDocumentId;

    @Column(name = "superseded_by_document_id")
    private UUID supersededByDocumentId;

    @Column(name = "archived_at")
    private LocalDateTime archivedAt;

    @Column(name = "archived_by")
    private UUID archivedBy;

    @Column(name = "retention_policy_days", nullable = false)
    private Integer retentionPolicyDays = 30;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @Column(name = "approved_by")
    private UUID approvedBy;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @Column(name = "deleted_by")
    private UUID deletedBy;

    @Column(name = "purge_after")
    private LocalDateTime purgeAfter;

    @Column(name = "source_url", length = 1000)
    private String sourceUrl;

    @Column(name = "retrieved_at")
    private LocalDateTime retrievedAt;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getOfficeId() {
        return officeId;
    }

    public void setOfficeId(UUID officeId) {
        this.officeId = officeId;
    }

    public UUID getCaseId() {
        return caseId;
    }

    public void setCaseId(UUID caseId) {
        this.caseId = caseId;
    }

    public String getDocType() {
        return docType;
    }

    public void setDocType(String docType) {
        this.docType = docType;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getStorageKey() {
        return storageKey;
    }

    public void setStorageKey(String storageKey) {
        this.storageKey = storageKey;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public Long getSizeBytes() {
        return sizeBytes;
    }

    public void setSizeBytes(Long sizeBytes) {
        this.sizeBytes = sizeBytes;
    }

    public UUID getUploadedBy() {
        return uploadedBy;
    }

    public void setUploadedBy(UUID uploadedBy) {
        this.uploadedBy = uploadedBy;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }

    public void setUploadedAt(LocalDateTime uploadedAt) {
        this.uploadedAt = uploadedAt;
    }

    public String getSha256() { return sha256; }
    public void setSha256(String sha256) { this.sha256 = sha256; }

    public String getExtractionStatus() { return extractionStatus; }
    public void setExtractionStatus(String extractionStatus) { this.extractionStatus = extractionStatus; }

    public String getScanStatus() { return scanStatus; }
    public void setScanStatus(String scanStatus) { this.scanStatus = scanStatus; }

    public String getScanEngine() { return scanEngine; }
    public void setScanEngine(String scanEngine) { this.scanEngine = scanEngine; }

    public String getScanReason() { return scanReason; }
    public void setScanReason(String scanReason) { this.scanReason = scanReason; }

    public LocalDateTime getScannedAt() { return scannedAt; }
    public void setScannedAt(LocalDateTime scannedAt) { this.scannedAt = scannedAt; }

    public Integer getVersionNumber() { return versionNumber; }
    public void setVersionNumber(Integer versionNumber) { this.versionNumber = versionNumber; }

    public UUID getReplacesDocumentId() { return replacesDocumentId; }
    public void setReplacesDocumentId(UUID replacesDocumentId) { this.replacesDocumentId = replacesDocumentId; }

    public UUID getSupersededByDocumentId() { return supersededByDocumentId; }
    public void setSupersededByDocumentId(UUID supersededByDocumentId) { this.supersededByDocumentId = supersededByDocumentId; }

    public LocalDateTime getArchivedAt() { return archivedAt; }
    public void setArchivedAt(LocalDateTime archivedAt) { this.archivedAt = archivedAt; }

    public UUID getArchivedBy() { return archivedBy; }
    public void setArchivedBy(UUID archivedBy) { this.archivedBy = archivedBy; }

    public Integer getRetentionPolicyDays() { return retentionPolicyDays; }
    public void setRetentionPolicyDays(Integer retentionPolicyDays) { this.retentionPolicyDays = retentionPolicyDays; }

    public LocalDateTime getApprovedAt() { return approvedAt; }
    public void setApprovedAt(LocalDateTime approvedAt) { this.approvedAt = approvedAt; }

    public UUID getApprovedBy() { return approvedBy; }
    public void setApprovedBy(UUID approvedBy) { this.approvedBy = approvedBy; }

    public LocalDateTime getDeletedAt() { return deletedAt; }
    public void setDeletedAt(LocalDateTime deletedAt) { this.deletedAt = deletedAt; }

    public UUID getDeletedBy() { return deletedBy; }
    public void setDeletedBy(UUID deletedBy) { this.deletedBy = deletedBy; }

    public LocalDateTime getPurgeAfter() { return purgeAfter; }
    public void setPurgeAfter(LocalDateTime purgeAfter) { this.purgeAfter = purgeAfter; }

    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }

    public LocalDateTime getRetrievedAt() { return retrievedAt; }
    public void setRetrievedAt(LocalDateTime retrievedAt) { this.retrievedAt = retrievedAt; }
}
