package com.advocate.office.domain.document;

import com.advocate.office.common.AuthContext;
import java.io.InputStream;
import java.util.List;
import java.util.UUID;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
                              Long sizeBytes, java.time.LocalDateTime uploadedAt) {}

    private final DocumentService documentService;
    private final AuthContext authContext;

    public DocumentController(DocumentService documentService, AuthContext authContext) {
        this.documentService = documentService;
        this.authContext = authContext;
    }

    @GetMapping("/cases/{caseId}/documents")
    public List<DocumentView> list(@PathVariable UUID caseId) {
        UUID officeId = authContext.currentUser().officeId();
        return documentService.list(officeId, caseId).stream().map(DocumentController::view).toList();
    }

    @PostMapping("/cases/{caseId}/documents")
    public DocumentView upload(@PathVariable UUID caseId,
                               @RequestParam("file") MultipartFile file,
                               @RequestParam(value = "docType", required = false) String docType) {
        var cu = authContext.currentUser();
        return view(documentService.upload(cu.officeId(), caseId, cu.id(), docType, file));
    }

    @GetMapping("/documents/{id}/download")
    public ResponseEntity<Void> download(@PathVariable UUID id) {
        UUID officeId = authContext.currentUser().officeId();
        DocumentFile document = documentService.get(officeId, id);
        return ResponseEntity.status(302)
                .header(HttpHeaders.LOCATION, documentService.signedDownloadUrl(document))
                .build();
    }

    @GetMapping("/documents/{id}/file")
    public ResponseEntity<InputStreamResource> file(@PathVariable UUID id, @RequestParam long exp,
                                                    @RequestParam String sig) throws Exception {
        UUID officeId = authContext.currentUser().officeId();
        InputStream in = documentService.openVerified(officeId, id, exp, sig);
        DocumentFile document = documentService.get(officeId, id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + document.getFileName() + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(new InputStreamResource(in));
    }

    private static DocumentView view(DocumentFile d) {
        return new DocumentView(d.getId(), d.getCaseId(), d.getDocType(), d.getFileName(), d.getContentType(),
                d.getSizeBytes(), d.getUploadedAt());
    }
}
