package com.advocate.office.domain.casemgmt;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HearingProceedingsRepository extends JpaRepository<HearingProceedings, UUID> {

    boolean existsByHearingId(UUID hearingId);

    Optional<HearingProceedings> findByHearingId(UUID hearingId);

    List<HearingProceedings> findByHearingIdIn(Collection<UUID> hearingIds);

    List<HearingProceedings> findByOfficeIdAndRecordedAtGreaterThanEqualOrderByRecordedAtDesc(
            UUID officeId, LocalDateTime start);

    List<HearingProceedings> findByOfficeIdAndHearingIdInOrderByRecordedAtDesc(UUID officeId, Collection<UUID> ids);

    long countByOfficeIdAndFilingDeadlineBetween(UUID officeId, LocalDate start, LocalDate end);
}
