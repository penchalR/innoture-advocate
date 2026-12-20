package com.advocate.office.domain.reference;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CaseTypeRepository extends JpaRepository<CaseType, UUID> {

    List<CaseType> findByOfficeIdOrderByName(UUID officeId);

    Optional<CaseType> findByOfficeIdAndId(UUID officeId, UUID id);
}
