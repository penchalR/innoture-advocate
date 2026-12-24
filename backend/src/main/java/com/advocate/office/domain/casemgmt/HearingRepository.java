package com.advocate.office.domain.casemgmt;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HearingRepository extends JpaRepository<Hearing, UUID> {

    List<Hearing> findByOfficeIdAndHearingDateOrderByHearingTimeAsc(UUID officeId, LocalDate date);

    List<Hearing> findByOfficeIdAndCaseIdOrderByHearingDateAsc(UUID officeId, UUID caseId);

    List<Hearing> findByOfficeIdAndCaseIdInOrderByHearingDateAsc(UUID officeId, List<UUID> caseIds);

    List<Hearing> findByOfficeIdAndCaseIdOrderByHearingDateDesc(UUID officeId, UUID caseId);

    Optional<Hearing> findByOfficeIdAndId(UUID officeId, UUID id);

    boolean existsByCaseIdAndHearingDateAndStatusNot(UUID caseId, LocalDate hearingDate, String status);

    Optional<Hearing> findFirstByOfficeIdAndCaseIdAndHearingDateLessThanOrderByHearingDateDesc(
            UUID officeId, UUID caseId, LocalDate date);

    List<Hearing> findByOfficeIdAndStatusAndHearingDateLessThanEqualOrderByHearingDateAsc(
            UUID officeId, String status, LocalDate date);

    List<Hearing> findByOfficeIdAndHearingDateGreaterThanEqualAndStatusOrderByHearingDateAsc(
            UUID officeId, LocalDate date, String status);

    Optional<Hearing> findFirstByOfficeIdAndCaseIdAndStatusAndHearingDateGreaterThanEqualOrderByHearingDateAsc(
            UUID officeId, UUID caseId, String status, LocalDate date);

    long countByOfficeIdAndHearingDateAndStatusNot(UUID officeId, LocalDate date, String status);

    long countByOfficeIdAndHearingDateAndStatus(UUID officeId, LocalDate date, String status);

    long countByOfficeIdAndHearingDateBetweenAndStatus(UUID officeId, LocalDate start, LocalDate end, String status);

    long countByOfficeIdAndCaseIdAndStatusAndHearingDateGreaterThanEqual(
            UUID officeId, UUID caseId, String status, LocalDate date);
}
