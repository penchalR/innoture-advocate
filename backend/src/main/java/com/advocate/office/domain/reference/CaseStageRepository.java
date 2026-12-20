package com.advocate.office.domain.reference;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CaseStageRepository extends JpaRepository<CaseStage, UUID> {

    List<CaseStage> findByOfficeIdOrderBySortOrder(UUID officeId);

    Optional<CaseStage> findByOfficeIdAndId(UUID officeId, UUID id);
}
