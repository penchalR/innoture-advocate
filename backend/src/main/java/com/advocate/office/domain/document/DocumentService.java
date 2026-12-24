package com.advocate.office.domain.document;

import com.advocate.office.common.ApiException;
import com.advocate.office.common.CurrentUser;
import com.advocate.office.domain.audit.AuditService;
import com.advocate.office.domain.casemgmt.CaseEntity;
import com.advocate.office.domain.casemgmt.CaseRepository;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DocumentService {

    static final long MAX_UPLOAD_BYTES = 20L * 1024 * 1024; // 20 MiB

    private final DocumentRepository documents;
    private final CaseRepository cases;
    private final DocumentStorage storage;
    private final LocalDiskStorage localDiskStorage;
    private final AuditService audit;
    private final org.springframework.jdbc.core.JdbcTemplate jdbc;
    private final MalwareScanner malwareScanner;
    private final boolean requireCleanScan;
    @jakarta.persistence.PersistenceContext
    private jakarta.persistence.EntityManager entityManager;

    @org.springframework.beans.factory.annotation.Autowired
    public DocumentService(DocumentRepository documents, CaseRepository cases, DocumentStorage storage,
                           LocalDiskStorage localDiskStorage, AuditService audit,
                           org.springframework.jdbc.core.JdbcTemplate jdbc,
                           MalwareScanner malwareScanner,
                           @org.springframework.beans.factory.annotation.Value("${app.malware.require-clean:false}")
                           boolean requireCleanScan) {
        this.documents = documents;
        this.cases = cases;
        this.storage = storage;
        this.localDiskStorage = localDiskStorage;
        this.audit = audit;
        this.jdbc = jdbc;
        this.malwareScanner = malwareScanner;
        this.requireCleanScan = requireCleanScan;
    }

    /** Convenience constructor for isolated unit tests without JdbcTemplate. */
    DocumentService(DocumentRepository documents, CaseRepository cases, DocumentStorage storage,
                    LocalDiskStorage localDiskStorage, AuditService audit) {
        this(documents, cases, storage, localDiskStorage, audit, null,
                new UnconfiguredMalwareScanner(), false);
    }

    public List<DocumentFile> list(CurrentUser actor, UUID caseId) {
        requireCaseAccess(actor, caseId);
        return documents.findByOfficeIdAndCaseIdAndDeletedAtIsNullOrderByUploadedAtDesc(actor.officeId(), caseId);
    }

    public List<DocumentFile> listTrash(CurrentUser actor) {
        requirePrivilegedDocumentRole(actor, "list trashed documents");
        List<DocumentFile> trashed = documents.findByOfficeIdAndDeletedAtIsNotNullOrderByDeletedAtDesc(actor.officeId());
        if ("ADMIN".equals(actor.role())) {
            return trashed;
        }
        return trashed.stream()
                .filter(d -> cases.findByOfficeIdAndId(actor.officeId(), d.getCaseId())
                        .map(c -> actor.id().equals(c.getAssignedAdvocateId())).orElse(false))
                .toList();
    }

    @Transactional
    public DocumentFile upload(CurrentUser actor, UUID caseId, String docType, MultipartFile file) {
        return upload(actor, caseId, docType, null, file);
    }

    @Transactional
    public DocumentFile upload(CurrentUser actor, UUID caseId, String docType, String sourceUrl, MultipartFile file) {
        requireCaseAccess(actor, caseId);
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("A non-empty file is required");
        }
        if (docType != null && docType.length() > 80) {
            throw ApiException.badRequest("docType must not exceed 80 characters");
        }
        if (file.getSize() > MAX_UPLOAD_BYTES) {
            throw ApiException.payloadTooLarge("File exceeds the 20 MiB upload limit");
        }
        String validatedSourceUrl = validateSourceUrl(sourceUrl);
        String originalName = sanitizeFileName(file.getOriginalFilename());
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw ApiException.badRequest("Could not read the uploaded file");
        }
        if (bytes.length == 0) {
            throw ApiException.badRequest("A non-empty file is required");
        }
        if (bytes.length > MAX_UPLOAD_BYTES) {
            throw ApiException.payloadTooLarge("File exceeds the 20 MiB upload limit");
        }
        String detectedContentType = validateAndDetectType(originalName, bytes);
        String sha256 = sha256Hex(bytes);
        String extractionStatus = detectedContentType.startsWith("image/") ? "OCR_REQUIRED" : "NOT_PROCESSED";

        MalwareScanner.ScanResult scan = malwareScanner.scan(originalName, new ByteArrayInputStream(bytes));
        String scanStatus = switch (scan.verdict()) {
            case CLEAN -> "CLEAN";
            case INFECTED -> "INFECTED";
            case UNAVAILABLE -> "SCANNER_UNAVAILABLE";
            case TIMEOUT, ERROR -> "SCAN_FAILED";
        };
        if (scan.verdict() == MalwareScanner.ScanVerdict.INFECTED) {
            audit.record(actor.officeId(), "document", sha256, "upload_blocked_malware", actor.id(),
                    Map.of("fileName", originalName, "caseId", caseId.toString(),
                            "engine", safeStr(scan.engine()), "reason", safeStr(scan.signatureOrReason())));
            throw new ApiException(org.springframework.http.HttpStatus.UNPROCESSABLE_ENTITY,
                    "malware_detected", "Upload rejected: malware signature detected by scanner");
        }
        if (requireCleanScan && scan.verdict() != MalwareScanner.ScanVerdict.CLEAN) {
            throw new ApiException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                    "scanner_unavailable",
                    "Document upload blocked because malware scanning did not complete cleanly (" + scanStatus + ")");
        }

        String storageKey;
        try {
            storageKey = storage.put(originalName, new ByteArrayInputStream(bytes));
        } catch (IOException ex) {
            throw ApiException.conflict("Could not store the uploaded file");
        }
        try {
            LocalDateTime now = LocalDateTime.now();
            DocumentFile entity = new DocumentFile();
            entity.setId(UUID.randomUUID());
            entity.setOfficeId(actor.officeId());
            entity.setCaseId(caseId);
            entity.setDocType(docType);
            entity.setFileName(originalName);
            entity.setStorageKey(storageKey);
            entity.setContentType(detectedContentType);
            entity.setSizeBytes((long) bytes.length);
            entity.setSha256(sha256);
            entity.setExtractionStatus(extractionStatus);
            entity.setScanStatus(scanStatus);
            entity.setScanEngine(truncate(scan.engine(), 60));
            entity.setScanReason(truncate(scan.signatureOrReason(), 500));
            entity.setScannedAt(now);
            entity.setSourceUrl(validatedSourceUrl);
            entity.setRetrievedAt(validatedSourceUrl == null ? null : now);
            entity.setUploadedBy(actor.id());
            entity.setUploadedAt(now);
            DocumentFile saved = documents.save(entity);
            audit.record(actor.officeId(), "document", saved.getId().toString(), "upload", actor.id(),
                    Map.of("fileName", originalName, "caseId", caseId.toString(),
                            "contentType", detectedContentType, "extractionStatus", extractionStatus,
                            "scanStatus", scanStatus));
            return saved;
        } catch (RuntimeException ex) {
            storage.delete(storageKey);
            throw ex;
        }
    }

    public DocumentFile get(CurrentUser actor, UUID documentId) {
        DocumentFile document = documents.findByOfficeIdAndIdAndDeletedAtIsNull(actor.officeId(), documentId)
                .orElseThrow(() -> ApiException.notFound("Document not found"));
        requireCaseAccess(actor, document.getCaseId());
        return document;
    }

    /** REQ-04-012 / V12: Rescans an existing document (e.g., SCAN_PENDING) with atomic SCANNING lock. */
    @Transactional
    public DocumentFile rescan(CurrentUser actor, UUID documentId) {
        DocumentFile document = get(actor, documentId);
        if (jdbc != null) {
            int claimed = jdbc.update("""
                    UPDATE documents
                       SET scan_status = 'SCANNING'
                     WHERE office_id = ? AND id = ? AND deleted_at IS NULL AND scan_status <> 'SCANNING'
                    """, actor.officeId(), documentId);
            if (claimed == 0) {
                throw ApiException.conflict("Document scan is already in progress");
            }
        }
        byte[] bytes;
        try (InputStream in = storage.open(document.getStorageKey())) {
            bytes = in.readNBytes((int) MAX_UPLOAD_BYTES + 1);
        } catch (IOException ex) {
            if (jdbc != null) {
                jdbc.update("""
                        UPDATE documents
                           SET scan_status = 'SCAN_FAILED', scan_reason = 'stored-file-unreadable', scanned_at = now()
                         WHERE office_id = ? AND id = ?
                        """, actor.officeId(), documentId);
            }
            throw ApiException.conflict("Stored file could not be read for scanning");
        }
        MalwareScanner.ScanResult scan = malwareScanner.scan(document.getFileName(), new ByteArrayInputStream(bytes));
        String scanStatus = switch (scan.verdict()) {
            case CLEAN -> "CLEAN";
            case INFECTED -> "INFECTED";
            case UNAVAILABLE -> "SCANNER_UNAVAILABLE";
            case TIMEOUT, ERROR -> "SCAN_FAILED";
        };
        if (jdbc != null) {
            jdbc.update("""
                    UPDATE documents
                       SET scan_status = ?, scan_engine = ?, scan_reason = ?, scanned_at = now()
                     WHERE office_id = ? AND id = ?
                    """, scanStatus, truncate(scan.engine(), 60), truncate(scan.signatureOrReason(), 500),
                    actor.officeId(), documentId);
        }
        audit.record(actor.officeId(), "document", documentId.toString(), "rescan", actor.id(),
                Map.of("scanStatus", scanStatus, "engine", safeStr(scan.engine())));
        if (entityManager != null) {
            entityManager.flush();
            entityManager.clear();
        }
        return documents.findByOfficeIdAndId(actor.officeId(), documentId).orElse(document);
    }

    /** V12: Replaces a document with a new version without deleting history; old version marked OUTDATED_VERSION. */
    @Transactional
    public DocumentFile replace(CurrentUser actor, UUID documentId, String docType,
                                String sourceUrl, MultipartFile file) {
        requirePrivilegedDocumentRole(actor, "replace documents");
        DocumentFile previous = get(actor, documentId);
        if (previous.getSupersededByDocumentId() != null) {
            throw ApiException.conflict("This document version has already been superseded by a newer version");
        }
        String nextType = (docType == null || docType.isBlank()) ? previous.getDocType() : docType;
        DocumentFile created = upload(actor, previous.getCaseId(), nextType, sourceUrl, file);
        if (entityManager != null) {
            entityManager.flush();
        }
        int nextVersion = (previous.getVersionNumber() == null ? 1 : previous.getVersionNumber()) + 1;
        if (jdbc != null) {
            jdbc.update("UPDATE documents SET version_number = ?, replaces_document_id = ? WHERE office_id = ? AND id = ?",
                    nextVersion, previous.getId(), actor.officeId(), created.getId());
            int linked = jdbc.update("""
                    UPDATE documents SET superseded_by_document_id = ?
                     WHERE office_id = ? AND id = ? AND superseded_by_document_id IS NULL
                    """, created.getId(), actor.officeId(), previous.getId());
            if (linked == 0) {
                throw ApiException.conflict("Concurrent document replacement detected. Reload and retry.");
            }
        }
        audit.record(actor.officeId(), "document", created.getId().toString(), "replace", actor.id(),
                Map.of("replacesDocumentId", previous.getId().toString(), "versionNumber", nextVersion));
        if (entityManager != null) {
            entityManager.flush();
            entityManager.clear();
        }
        return documents.findByOfficeIdAndId(actor.officeId(), created.getId()).orElse(created);
    }

    /** V12: Archives a document while preserving its immutable metadata and retention record. */
    @Transactional
    public DocumentFile archive(CurrentUser actor, UUID documentId) {
        requirePrivilegedDocumentRole(actor, "archive documents");
        get(actor, documentId);
        if (jdbc != null) {
            int updated = jdbc.update("""
                    UPDATE documents SET archived_at = now(), archived_by = ?
                     WHERE office_id = ? AND id = ? AND deleted_at IS NULL AND archived_at IS NULL
                    """, actor.id(), actor.officeId(), documentId);
            if (updated == 0) {
                throw ApiException.conflict("Document is already archived or deleted");
            }
        }
        audit.record(actor.officeId(), "document", documentId.toString(), "archive", actor.id(), Map.of());
        if (entityManager != null) {
            entityManager.flush();
            entityManager.clear();
        }
        return documents.findByOfficeIdAndId(actor.officeId(), documentId).orElseThrow();
    }

    /** REQ-04-012: Only ADMIN and assigned ADVOCATE may export documents. */
    public DocumentFile requireExportable(CurrentUser actor, UUID documentId) {
        requirePrivilegedDocumentRole(actor, "export documents");
        return get(actor, documentId);
    }

    /** REQ-04-012: Only ADMIN and assigned ADVOCATE may approve documents. */
    @Transactional
    public DocumentFile approve(CurrentUser actor, UUID documentId) {
        requirePrivilegedDocumentRole(actor, "approve documents");
        DocumentFile document = get(actor, documentId);
        // DEF-022: Atomic conditional update prevents concurrent approve from clearing soft-delete columns.
        int updated = documents.approveIfActive(actor.officeId(), documentId, LocalDateTime.now(), actor.id());
        if (updated == 0) {
            throw ApiException.notFound("Document not found");
        }
        DocumentFile saved = documents.findByOfficeIdAndId(actor.officeId(), documentId)
                .orElseThrow(() -> ApiException.notFound("Document not found"));
        audit.record(actor.officeId(), "document", saved.getId().toString(), "approve", actor.id(),
                Map.of("caseId", saved.getCaseId().toString()));
        return saved;
    }

    /** REQ-04-012 / REQ-04-013: Soft-delete with 1-month retention window before purge. */
    @Transactional
    public DocumentFile softDelete(CurrentUser actor, UUID documentId) {
        requirePrivilegedDocumentRole(actor, "delete documents");
        get(actor, documentId);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime purgeAfter = now.plusMonths(1);
        // DEF-022: Atomic conditional update prevents duplicate delete overwrite or race with approve.
        int updated = documents.softDeleteIfActive(actor.officeId(), documentId, now, actor.id(), purgeAfter);
        if (updated == 0) {
            throw ApiException.notFound("Document not found");
        }
        DocumentFile saved = documents.findByOfficeIdAndId(actor.officeId(), documentId)
                .orElseThrow(() -> ApiException.notFound("Document not found"));
        audit.record(actor.officeId(), "document", saved.getId().toString(), "soft_delete", actor.id(),
                Map.of("caseId", saved.getCaseId().toString(), "purgeAfter", purgeAfter.toString()));
        return saved;
    }

    @Transactional
    public DocumentFile restore(CurrentUser actor, UUID documentId) {
        requirePrivilegedDocumentRole(actor, "restore documents");
        DocumentFile document = documents.findByOfficeIdAndId(actor.officeId(), documentId)
                .orElseThrow(() -> ApiException.notFound("Document not found"));
        requireCaseAccess(actor, document.getCaseId());
        if (document.getDeletedAt() == null) {
            throw ApiException.conflict("Document is not deleted");
        }
        LocalDateTime now = LocalDateTime.now();
        int updated = documents.restoreIfEligible(actor.officeId(), documentId, now);
        if (updated == 0) {
            DocumentFile current = documents.findByOfficeIdAndId(actor.officeId(), documentId)
                    .orElseThrow(() -> ApiException.notFound("Document not found"));
            if (current.getDeletedAt() == null) {
                throw ApiException.conflict("Document is not deleted");
            }
            throw ApiException.conflict("Document retention window has expired");
        }
        DocumentFile saved = documents.findByOfficeIdAndId(actor.officeId(), documentId)
                .orElseThrow(() -> ApiException.notFound("Document not found"));
        audit.record(actor.officeId(), "document", saved.getId().toString(), "restore", actor.id(),
                Map.of("caseId", saved.getCaseId().toString()));
        return saved;
    }

    /**
     * Permanently removes expired soft-deleted documents for an office (DEF-022 / DEF-023).
     * Explicitly deletes derived confidential text (document_segments, document_extractions)
     * while preserving immutable drafts/summaries/AI jobs and audit history. Enqueues storage
     * keys durably in storage_cleanup_queue inside the same DB transaction so crashes or
     * transient storage errors after commit remain recoverable.
     */
    @Transactional
    public int purgeExpiredTrash(UUID officeId, LocalDateTime asOf) {
        if (jdbc == null) {
            List<DocumentFile> expired = documents.findByOfficeIdAndDeletedAtIsNotNullAndPurgeAfterLessThanEqual(
                    officeId, asOf);
            List<String> keysToDelete = new java.util.ArrayList<>();
            for (DocumentFile doc : expired) {
                if (documents.deleteIfExpired(officeId, doc.getId(), asOf) > 0) {
                    keysToDelete.add(doc.getStorageKey());
                }
            }
            keysToDelete.forEach(storage::delete);
            return keysToDelete.size();
        }

        record ExpiredDoc(UUID id, UUID caseId, String storageKey, String sha256, Long sizeBytes) {}
        List<ExpiredDoc> locked = jdbc.query("""
                SELECT id, case_id, storage_key, sha256, size_bytes
                  FROM documents
                 WHERE office_id = ?
                   AND deleted_at IS NOT NULL
                   AND purge_after <= ?
                 ORDER BY id
                   FOR UPDATE SKIP LOCKED
                """, (rs, rowNum) -> new ExpiredDoc(
                rs.getObject("id", UUID.class),
                rs.getObject("case_id", UUID.class),
                rs.getString("storage_key"),
                rs.getString("sha256"),
                rs.getObject("size_bytes", Long.class)), officeId, asOf);

        int purged = 0;
        for (ExpiredDoc doc : locked) {
            jdbc.update("""
                    DELETE FROM document_segments
                     WHERE office_id = ?
                       AND extraction_id IN (
                           SELECT id FROM document_extractions WHERE office_id = ? AND document_id = ?
                       )
                    """, officeId, officeId, doc.id());
            int extractionsRemoved = jdbc.update(
                    "DELETE FROM document_extractions WHERE office_id = ? AND document_id = ?",
                    officeId, doc.id());
            int deleted = jdbc.update("""
                    DELETE FROM documents
                     WHERE office_id = ? AND id = ? AND deleted_at IS NOT NULL AND purge_after <= ?
                    """, officeId, doc.id(), asOf);
            if (deleted > 0) {
                jdbc.update("""
                        INSERT INTO storage_cleanup_queue (id, office_id, storage_key, reason, attempts, next_attempt_at)
                        VALUES (?, ?, ?, 'TRASH_PURGE', 0, now())
                        """, UUID.randomUUID(), officeId, doc.storageKey());
                audit.record(officeId, "document", doc.id().toString(), "purge", null, Map.of(
                        "caseId", doc.caseId().toString(),
                        "sha256", doc.sha256() == null ? "" : doc.sha256(),
                        "sizeBytes", doc.sizeBytes() == null ? 0L : doc.sizeBytes(),
                        "extractionsRemoved", extractionsRemoved));
                purged++;
            }
        }
        if (purged > 0 && org.springframework.transaction.support.TransactionSynchronizationManager
                .isSynchronizationActive()) {
            // Run afterCompletion(STATUS_COMMITTED) so DB commit is finalized and connection released.
            org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                    new org.springframework.transaction.support.TransactionSynchronization() {
                        @Override
                        public void afterCompletion(int status) {
                            if (status == STATUS_COMMITTED) {
                                processPendingStorageCleanups(officeId, 100);
                            }
                        }
                    });
        }
        return purged;
    }

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(DocumentService.class);

    public record StorageCleanupCounts(long pending, long retrying, long stuck) {}

    /**
     * Atomically claims due entries from storage_cleanup_queue using FOR UPDATE SKIP LOCKED
     * (safe across concurrent cleanup workers), releases the DB lock before performing external
     * storage deletion, and retains failures with bounded backoff (5-60 min).
     */
    public int processPendingStorageCleanups(UUID officeId, int batchSize) {
        if (jdbc == null) {
            return 0;
        }
        record CleanupRow(UUID id, String storageKey, int attempts) {}
        List<CleanupRow> claimed = officeId != null
                ? jdbc.query("""
                        UPDATE storage_cleanup_queue
                           SET attempts = attempts + 1,
                               next_attempt_at = now() + make_interval(mins => LEAST(60, 5 * LEAST(12, attempts + 1)))
                         WHERE id IN (
                             SELECT id FROM storage_cleanup_queue
                              WHERE office_id = ? AND next_attempt_at <= now()
                              ORDER BY created_at
                              LIMIT ?
                                FOR UPDATE SKIP LOCKED
                         )
                        RETURNING id, storage_key, attempts
                        """, (rs, i) -> new CleanupRow(
                        rs.getObject("id", UUID.class), rs.getString("storage_key"), rs.getInt("attempts")),
                        officeId, batchSize)
                : jdbc.query("""
                        UPDATE storage_cleanup_queue
                           SET attempts = attempts + 1,
                               next_attempt_at = now() + make_interval(mins => LEAST(60, 5 * LEAST(12, attempts + 1)))
                         WHERE id IN (
                             SELECT id FROM storage_cleanup_queue
                              WHERE next_attempt_at <= now()
                              ORDER BY created_at
                              LIMIT ?
                                FOR UPDATE SKIP LOCKED
                         )
                        RETURNING id, storage_key, attempts
                        """, (rs, i) -> new CleanupRow(
                        rs.getObject("id", UUID.class), rs.getString("storage_key"), rs.getInt("attempts")),
                        batchSize);

        int cleaned = 0;
        for (CleanupRow row : claimed) {
            try {
                storage.deleteStrict(row.storageKey());
                jdbc.update("DELETE FROM storage_cleanup_queue WHERE id = ?", row.id());
                cleaned++;
            } catch (IOException | RuntimeException ex) {
                String msg = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
                if (msg.length() > 480) {
                    msg = msg.substring(0, 480);
                }
                jdbc.update("UPDATE storage_cleanup_queue SET last_error = ? WHERE id = ?", msg, row.id());
                if (row.attempts() >= 5) {
                    log.warn("Storage cleanup item {} stuck after {} attempts; administrator review required",
                            row.id(), row.attempts());
                }
            }
        }
        return cleaned;
    }

    public StorageCleanupCounts storageCleanupCounts() {
        if (jdbc == null) {
            return new StorageCleanupCounts(0, 0, 0);
        }
        return jdbc.queryForObject("""
                SELECT count(*) AS pending,
                       count(*) FILTER (WHERE attempts > 0) AS retrying,
                       count(*) FILTER (WHERE attempts >= 5) AS stuck
                  FROM storage_cleanup_queue
                """, (rs, i) -> new StorageCleanupCounts(
                rs.getLong("pending"), rs.getLong("retrying"), rs.getLong("stuck")));
    }

    public int processAllPendingStorageCleanups(int batchSize) {
        return processPendingStorageCleanups(null, batchSize);
    }

    public DocumentFile getById(UUID documentId) {
        return documents.findById(documentId)
                .orElseThrow(() -> ApiException.notFound("Document not found"));
    }

    public String signedDownloadUrl(DocumentFile document) {
        ensureScanPermitted(document);
        return storage.downloadUrl(document.getId().toString(), document.getStorageKey());
    }

    /** Opens a short-lived capability URL. The signature is the authorization for this endpoint. */
    public InputStream openVerified(UUID documentId, long exp, String sig) {
        DocumentFile document = getById(documentId);
        if (document.getDeletedAt() != null) {
            throw ApiException.unauthorized("Download link is invalid or expired");
        }
        if ("INFECTED".equals(document.getScanStatus())
                || (requireCleanScan && !"CLEAN".equals(document.getScanStatus()))) {
            throw ApiException.forbidden("Document is quarantined and cannot be downloaded");
        }
        if (!localDiskStorage.verify(document.getId().toString(), document.getStorageKey(), exp, sig)) {
            throw ApiException.unauthorized("Download link is invalid or expired");
        }
        try {
            return storage.open(document.getStorageKey());
        } catch (IOException ex) {
            throw ApiException.conflict("Stored file is not available");
        }
    }

    public void ensureScanPermitted(DocumentFile document) {
        if ("INFECTED".equals(document.getScanStatus())) {
            throw ApiException.forbidden("Document is quarantined due to malware detection");
        }
        if (requireCleanScan && !"CLEAN".equals(document.getScanStatus())) {
            throw new ApiException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                    "scan_required", "Document must pass malware scanning before use (" + document.getScanStatus() + ")");
        }
    }

    private static String safeStr(String s) {
        return s == null ? "" : s;
    }

    private static String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() > max ? s.substring(0, max) : s;
    }

    private void requirePrivilegedDocumentRole(CurrentUser actor, String action) {
        if ("ASSISTANT".equals(actor.role())) {
            throw ApiException.forbidden("Assistants are not permitted to " + action);
        }
    }

    private CaseEntity requireCaseAccess(CurrentUser actor, UUID caseId) {
        CaseEntity entity = cases.findByOfficeIdAndId(actor.officeId(), caseId)
                .orElseThrow(() -> ApiException.notFound("Case not found"));
        // REQ-04-012: ADVOCATE may access documents only on assigned cases.
        if ("ADVOCATE".equals(actor.role()) && !actor.id().equals(entity.getAssignedAdvocateId())) {
            throw ApiException.forbidden("Advocates may access documents only for cases assigned to them");
        }
        return entity;
    }

    private static String validateSourceUrl(String sourceUrl) {
        if (sourceUrl == null || sourceUrl.isBlank()) {
            return null;
        }
        String trimmed = sourceUrl.trim();
        if (trimmed.length() > 1000) {
            throw ApiException.badRequest("sourceUrl exceeds 1000 characters");
        }
        try {
            URI uri = URI.create(trimmed);
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getHost().isBlank()) {
                throw ApiException.badRequest("sourceUrl must be a valid https:// URL");
            }
            return trimmed;
        } catch (IllegalArgumentException ex) {
            throw ApiException.badRequest("sourceUrl must be a valid https:// URL");
        }
    }

    private static String sha256Hex(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    static String sanitizeFileName(String raw) {
        if (raw == null || raw.isBlank()) {
            return "document";
        }
        String base = raw.replace('\\', '/');
        int slash = base.lastIndexOf('/');
        if (slash >= 0) {
            base = base.substring(slash + 1);
        }
        String cleaned = base.replaceAll("[\\r\\n\"\\\\]", "_").trim();
        return cleaned.isEmpty() ? "document" : cleaned.length() > 200 ? cleaned.substring(0, 200) : cleaned;
    }

    private static String validateAndDetectType(String fileName, byte[] bytes) {
        String lower = fileName.toLowerCase(Locale.ROOT);
        int dot = lower.lastIndexOf('.');
        String ext = dot >= 0 ? lower.substring(dot + 1) : "";
        return switch (ext) {
            case "pdf" -> {
                if (!startsWith(bytes, (byte) '%', (byte) 'P', (byte) 'D', (byte) 'F', (byte) '-')) {
                    throw ApiException.unsupportedMediaType("File content does not match a valid PDF signature");
                }
                yield "application/pdf";
            }
            case "docx" -> {
                if (!startsWith(bytes, (byte) 'P', (byte) 'K', (byte) 0x03, (byte) 0x04)) {
                    throw ApiException.unsupportedMediaType("File content does not match a valid DOCX signature");
                }
                yield "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            }
            case "txt" -> {
                if (!isValidUtf8Text(bytes)) {
                    throw ApiException.unsupportedMediaType("Plain text file must be valid UTF-8 without binary bytes");
                }
                yield "text/plain";
            }
            case "png" -> {
                if (!startsWith(bytes, (byte) 0x89, (byte) 'P', (byte) 'N', (byte) 'G',
                        (byte) 0x0D, (byte) 0x0A, (byte) 0x1A, (byte) 0x0A)) {
                    throw ApiException.unsupportedMediaType("File content does not match a valid PNG signature");
                }
                yield "image/png";
            }
            case "jpg", "jpeg" -> {
                if (!startsWith(bytes, (byte) 0xFF, (byte) 0xD8, (byte) 0xFF)) {
                    throw ApiException.unsupportedMediaType("File content does not match a valid JPEG signature");
                }
                yield "image/jpeg";
            }
            default -> throw ApiException.unsupportedMediaType(
                    "Unsupported file type. Allowed formats: PDF, DOCX, TXT, PNG, JPEG");
        };
    }

    private static boolean startsWith(byte[] data, byte... prefix) {
        if (data.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (data[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }

    private static boolean isValidUtf8Text(byte[] bytes) {
        for (byte b : bytes) {
            if (b == 0) {
                return false;
            }
        }
        try {
            StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes));
            return true;
        } catch (CharacterCodingException ex) {
            return false;
        }
    }
}
