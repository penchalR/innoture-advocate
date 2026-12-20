package com.advocate.office.domain.reference;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourtRepository extends JpaRepository<Court, UUID> {

    List<Court> findByOfficeIdOrderByName(UUID officeId);

    Optional<Court> findByOfficeIdAndId(UUID officeId, UUID id);
}
