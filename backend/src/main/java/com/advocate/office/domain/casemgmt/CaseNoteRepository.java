package com.advocate.office.domain.casemgmt;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CaseNoteRepository extends JpaRepository<CaseNote, UUID> {

    List<CaseNote> findByOfficeIdAndCaseIdOrderByCreatedAtAsc(UUID officeId, UUID caseId);
}
