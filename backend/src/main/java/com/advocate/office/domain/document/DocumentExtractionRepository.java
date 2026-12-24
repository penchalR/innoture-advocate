package com.advocate.office.domain.document;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentExtractionRepository extends JpaRepository<DocumentExtraction, UUID> {

    Optional<DocumentExtraction> findByOfficeIdAndDocumentIdAndDocumentSha256(
            UUID officeId, UUID documentId, String documentSha256);

    Optional<DocumentExtraction> findFirstByOfficeIdAndDocumentIdOrderByExtractedAtDesc(
            UUID officeId, UUID documentId);
}
