package com.advocate.office.domain.document;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentSegmentRepository extends JpaRepository<DocumentSegment, UUID> {

    List<DocumentSegment> findByOfficeIdAndExtractionIdOrderByLocationIndexAsc(UUID officeId, UUID extractionId);
}
