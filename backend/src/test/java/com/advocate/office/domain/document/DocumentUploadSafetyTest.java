package com.advocate.office.domain.document;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.advocate.office.common.ApiException;
import com.advocate.office.common.CurrentUser;
import com.advocate.office.domain.audit.AuditService;
import com.advocate.office.domain.casemgmt.CaseEntity;
import com.advocate.office.domain.casemgmt.CaseRepository;
import java.io.ByteArrayInputStream;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class DocumentUploadSafetyTest {

    @Test
    void deletesStoredObjectWhenDatabaseSaveFails() throws Exception {
        DocumentRepository documents = mock(DocumentRepository.class);
        CaseRepository cases = mock(CaseRepository.class);
        DocumentStorage storage = mock(DocumentStorage.class);
        LocalDiskStorage localDisk = mock(LocalDiskStorage.class);
        AuditService audit = mock(AuditService.class);

        UUID officeId = UUID.randomUUID();
        UUID caseId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        CurrentUser actor = new CurrentUser(actorId, officeId, "admin@example.test", "ADMIN");

        CaseEntity entity = new CaseEntity();
        entity.setId(caseId);
        entity.setOfficeId(officeId);
        when(cases.findByOfficeIdAndId(officeId, caseId)).thenReturn(Optional.of(entity));
        when(storage.put(anyString(), any(ByteArrayInputStream.class))).thenReturn("orphan-key-123");
        when(documents.save(any(DocumentFile.class))).thenThrow(new IllegalStateException("DB down"));

        DocumentService service = new DocumentService(documents, cases, storage, localDisk, audit);
        MockMultipartFile file = new MockMultipartFile("file", "note.txt", "text/plain", "hello".getBytes());

        assertThatThrownBy(() -> service.upload(actor, caseId, "NOTE", file))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("DB down");
        verify(storage).delete("orphan-key-123");
    }

    @Test
    void rejectsOversizedUploadWith413AndSanitizesPathTraversalFilename() {
        DocumentRepository documents = mock(DocumentRepository.class);
        CaseRepository cases = mock(CaseRepository.class);
        DocumentStorage storage = mock(DocumentStorage.class);
        LocalDiskStorage localDisk = mock(LocalDiskStorage.class);
        AuditService audit = mock(AuditService.class);

        UUID officeId = UUID.randomUUID();
        UUID caseId = UUID.randomUUID();
        CurrentUser actor = new CurrentUser(UUID.randomUUID(), officeId, "admin@example.test", "ADMIN");
        CaseEntity entity = new CaseEntity();
        entity.setId(caseId);
        entity.setOfficeId(officeId);
        when(cases.findByOfficeIdAndId(officeId, caseId)).thenReturn(Optional.of(entity));

        DocumentService service = new DocumentService(documents, cases, storage, localDisk, audit);
        byte[] tooBig = new byte[(int) DocumentService.MAX_UPLOAD_BYTES + 1];
        MockMultipartFile oversized = new MockMultipartFile("file", "huge.pdf", "application/pdf", tooBig);

        assertThatThrownBy(() -> service.upload(actor, caseId, "ORDER", oversized))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).status().value()).isEqualTo(413));

        assertThat(DocumentService.sanitizeFileName("../../evil\"\r\nname.txt")).isEqualTo("evil___name.txt");
    }

    @Test
    void purgeExpiredTrashDeletesStorageObjectAndDatabaseRow() {
        DocumentRepository documents = mock(DocumentRepository.class);
        CaseRepository cases = mock(CaseRepository.class);
        DocumentStorage storage = mock(DocumentStorage.class);
        LocalDiskStorage localDisk = mock(LocalDiskStorage.class);
        AuditService audit = mock(AuditService.class);

        UUID officeId = UUID.randomUUID();
        java.time.LocalDateTime cutoff = java.time.LocalDateTime.now().plusMonths(2);
        DocumentFile expired = new DocumentFile();
        expired.setId(UUID.randomUUID());
        expired.setOfficeId(officeId);
        expired.setStorageKey("expired-key");
        when(documents.findByOfficeIdAndDeletedAtIsNotNullAndPurgeAfterLessThanEqual(officeId, cutoff))
                .thenReturn(java.util.List.of(expired));
        when(documents.deleteIfExpired(officeId, expired.getId(), cutoff)).thenReturn(1);

        DocumentService service = new DocumentService(documents, cases, storage, localDisk, audit);
        int count = service.purgeExpiredTrash(officeId, cutoff);

        assertThat(count).isEqualTo(1);
        verify(storage).delete("expired-key");
        verify(documents).deleteIfExpired(officeId, expired.getId(), cutoff);
    }
}
