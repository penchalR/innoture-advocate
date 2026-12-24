package com.advocate.office.domain.document;

import com.advocate.office.common.AuthContext;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1")
public class DocumentController {

    public record DocumentView(UUID id, UUID caseId, String docType, String fileName, String contentType,
                              Long sizeBytes, String sha256, String extractionStatus,
                              String scanStatus, String scanEngine, String scanReason, LocalDateTime scannedAt,
                              Integer versionNumber, UUID replacesDocumentId, UUID supersededByDocumentId,
                              LocalDateTime archivedAt, Integer retentionPolicyDays,
                              LocalDateTime approvedAt, UUID approvedBy,
                              String sourceUrl, LocalDateTime retrievedAt,
                              LocalDateTime deletedAt, LocalDateTime purgeAfter,
                              LocalDateTime uploadedAt) {}

    private final DocumentService documentService;
    private final DocumentExtractionService extractionService;
    private final AuthContext authContext;

    public DocumentController(DocumentService documentService, DocumentExtractionService extractionService,
                              AuthContext authContext) {
        this.documentService = documentService;
        this.extractionService = extractionService;
        this.authContext = authContext;
    }

    @GetMapping("/cases/{caseId}/documents")
    public List<DocumentView> list(@PathVariable UUID caseId) {
        return documentService.list(authContext.currentUser(), caseId).stream()
                .map(DocumentController::view).toList();
    }

    @PostMapping("/cases/{caseId}/documents")
    public DocumentView upload(@PathVariable UUID caseId,
                               @RequestParam("file") MultipartFile file,
                               @RequestParam(value = "docType", required = false) String docType,
                               @RequestParam(value = "sourceUrl", required = false) String sourceUrl) {
        return view(documentService.upload(authContext.currentUser(), caseId, docType, sourceUrl, file));
    }

    @GetMapping("/documents/{id}/download")
    public ResponseEntity<Void> download(@PathVariable UUID id) {
        DocumentFile document = documentService.get(authContext.currentUser(), id);
        return ResponseEntity.status(302)
                .header(HttpHeaders.LOCATION, documentService.signedDownloadUrl(document))
                .build();
    }

    public record DownloadLink(String url) {}

    @GetMapping("/documents/{id}/download-link")
    public ResponseEntity<DownloadLink> downloadLink(@PathVariable UUID id) {
        DocumentFile document = documentService.get(authContext.currentUser(), id);
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(new DownloadLink(documentService.signedDownloadUrl(document)));
    }

    @GetMapping("/documents/{id}/export-link")
    public ResponseEntity<DownloadLink> exportLink(@PathVariable UUID id) {
        DocumentFile document = documentService.requireExportable(authContext.currentUser(), id);
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(new DownloadLink(documentService.signedDownloadUrl(document)));
    }

    @PostMapping("/documents/{id}/approve")
    public DocumentView approve(@PathVariable UUID id) {
        return view(documentService.approve(authContext.currentUser(), id));
    }

    @PostMapping("/documents/{id}/rescan")
    public DocumentView rescan(@PathVariable UUID id) {
        return view(documentService.rescan(authContext.currentUser(), id));
    }

    @PostMapping("/documents/{id}/replace")
    public DocumentView replace(@PathVariable UUID id,
                                @RequestParam("file") MultipartFile file,
                                @RequestParam(value = "docType", required = false) String docType,
                                @RequestParam(value = "sourceUrl", required = false) String sourceUrl) {
        return view(documentService.replace(authContext.currentUser(), id, docType, sourceUrl, file));
    }

    @PostMapping("/documents/{id}/archive")
    public DocumentView archive(@PathVariable UUID id) {
        return view(documentService.archive(authContext.currentUser(), id));
    }

    @DeleteMapping("/documents/{id}")
    public DocumentView softDelete(@PathVariable UUID id) {
        return view(documentService.softDelete(authContext.currentUser(), id));
    }

    @PostMapping("/documents/{id}/restore")
    public DocumentView restore(@PathVariable UUID id) {
        return view(documentService.restore(authContext.currentUser(), id));
    }

    @PostMapping("/documents/{id}/extract")
    public DocumentExtractionService.ExtractionView extract(@PathVariable UUID id) {
        return extractionService.extract(authContext.currentUser(), id);
    }

    @GetMapping("/documents/{id}/extraction")
    public DocumentExtractionService.ExtractionView extraction(@PathVariable UUID id) {
        return extractionService.latest(authContext.currentUser(), id);
    }

    @GetMapping("/documents/trash")
    public List<DocumentView> trash() {
        return documentService.listTrash(authContext.currentUser()).stream()
                .map(DocumentController::view).toList();
    }

    @GetMapping("/documents/{id}/file")
    public ResponseEntity<InputStreamResource> file(@PathVariable UUID id, @RequestParam long exp,
                                                    @RequestParam String sig) throws Exception {
        InputStream in = documentService.openVerified(id, exp, sig);
        DocumentFile document = documentService.getById(id);
        String safeName = DocumentService.sanitizeFileName(document.getFileName());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + safeName + "\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(new InputStreamResource(in));
    }

    private static DocumentView view(DocumentFile d) {
        return new DocumentView(d.getId(), d.getCaseId(), d.getDocType(), d.getFileName(), d.getContentType(),
                d.getSizeBytes(), d.getSha256(), d.getExtractionStatus(),
                d.getScanStatus(), d.getScanEngine(), d.getScanReason(), d.getScannedAt(),
                d.getVersionNumber(), d.getReplacesDocumentId(), d.getSupersededByDocumentId(),
                d.getArchivedAt(), d.getRetentionPolicyDays(),
                d.getApprovedAt(), d.getApprovedBy(),
                d.getSourceUrl(), d.getRetrievedAt(), d.getDeletedAt(), d.getPurgeAfter(), d.getUploadedAt());
    }
}
