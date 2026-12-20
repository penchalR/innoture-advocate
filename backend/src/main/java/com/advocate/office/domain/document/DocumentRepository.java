package com.advocate.office.domain.document;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentRepository extends JpaRepository<DocumentFile, UUID> {

    List<DocumentFile> findByOfficeIdAndCaseIdOrderByUploadedAtDesc(UUID officeId, UUID caseId);

    Optional<DocumentFile> findByOfficeIdAndId(UUID officeId, UUID id);
}
