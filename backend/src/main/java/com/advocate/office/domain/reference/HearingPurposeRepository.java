package com.advocate.office.domain.reference;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HearingPurposeRepository extends JpaRepository<HearingPurpose, UUID> {

    List<HearingPurpose> findByOfficeIdOrderByName(UUID officeId);

    Optional<HearingPurpose> findByOfficeIdAndId(UUID officeId, UUID id);
}
