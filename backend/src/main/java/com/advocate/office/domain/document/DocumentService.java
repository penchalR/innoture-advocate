package com.advocate.office.domain.document;

import com.advocate.office.common.ApiException;
import com.advocate.office.domain.audit.AuditService;
import com.advocate.office.domain.casemgmt.CaseRepository;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DocumentService {

    private final DocumentRepository documents;
    private final CaseRepository cases;
    private final DocumentStorage storage;
    private final LocalDiskStorage localDiskStorage;
    private final AuditService audit;

    public DocumentService(DocumentRepository documents, CaseRepository cases, DocumentStorage storage,
                           LocalDiskStorage localDiskStorage, AuditService audit) {
        this.documents = documents;
        this.cases = cases;
        this.storage = storage;
        this.localDiskStorage = localDiskStorage;
        this.audit = audit;
    }

    public List<DocumentFile> list(UUID officeId, UUID caseId) {
        requireCase(officeId, caseId);
        return documents.findByOfficeIdAndCaseIdOrderByUploadedAtDesc(officeId, caseId);
    }

    @Transactional
    public DocumentFile upload(UUID officeId, UUID caseId, UUID actorId, String docType, MultipartFile file) {
        requireCase(officeId, caseId);
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("A file part is required");
        }
        String storageKey;
        try (InputStream in = file.getInputStream()) {
            storageKey = storage.put(file.getOriginalFilename(), in);
        } catch (IOException ex) {
            throw ApiException.conflict("Could not store the uploaded file");
        }
        DocumentFile entity = new DocumentFile();
        entity.setId(UUID.randomUUID());
        entity.setOfficeId(officeId);
        entity.setCaseId(caseId);
        entity.setDocType(docType);
        entity.setFileName(file.getOriginalFilename());
        entity.setStorageKey(storageKey);
        entity.setContentType(file.getContentType());
        entity.setSizeBytes(file.getSize());
        entity.setUploadedBy(actorId);
        entity.setUploadedAt(LocalDateTime.now());
        DocumentFile saved = documents.save(entity);
        audit.record(officeId, "document", saved.getId().toString(), "upload", actorId,
                Map.of("fileName", saved.getFileName() == null ? "" : saved.getFileName(),
                        "caseId", caseId.toString()));
        return saved;
    }

    public DocumentFile get(UUID officeId, UUID documentId) {
        return documents.findByOfficeIdAndId(officeId, documentId)
                .orElseThrow(() -> ApiException.notFound("Document not found"));
    }

    public String signedDownloadUrl(DocumentFile document) {
        return storage.downloadUrl(document.getId().toString(), document.getStorageKey());
    }

    public InputStream openVerified(UUID officeId, UUID documentId, long exp, String sig) {
        DocumentFile document = get(officeId, documentId);
        if (!localDiskStorage.verify(document.getId().toString(), document.getStorageKey(), exp, sig)) {
            throw ApiException.unauthorized("Download link is invalid or expired");
        }
        try {
            return storage.open(document.getStorageKey());
        } catch (IOException ex) {
            throw ApiException.conflict("Stored file is not available");
        }
    }

    private void requireCase(UUID officeId, UUID caseId) {
        cases.findByOfficeIdAndId(officeId, caseId)
                .orElseThrow(() -> ApiException.notFound("Case not found"));
    }
}
