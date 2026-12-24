package com.advocate.office.domain.casemgmt;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CaseRepository extends JpaRepository<CaseEntity, UUID> {

    @Query("select c from CaseEntity c where c.officeId = :officeId and c.archived = false "
            + "and (:pattern is null or lower(c.caseNumber) like :pattern or lower(c.cnrNo) like :pattern "
            + "or lower(c.internalRef) like :pattern or lower(c.title) like :pattern "
            + "or lower(c.oppositeParty) like :pattern "
            + "or exists (select cl.id from Client cl where cl.officeId = :officeId and cl.id = c.clientId "
            + "and (lower(cl.fullName) like :pattern or lower(cl.mobile) like :pattern "
            + "or lower(cl.email) like :pattern))) "
            + "and (:status is null or c.status = :status) "
            + "and (:courtId is null or c.courtId = :courtId) "
            + "and (:caseTypeId is null or c.caseTypeId = :caseTypeId) "
            + "and (:advocateId is null or c.assignedAdvocateId = :advocateId) "
            + "and (:stageId is null or c.stageId = :stageId) "
            + "and (:priority is null or c.priority = :priority) "
            + "order by c.createdAt desc, c.id desc")
    Page<CaseEntity> search(@Param("officeId") UUID officeId, @Param("pattern") String pattern,
                            @Param("status") String status,
                            @Param("courtId") UUID courtId, @Param("caseTypeId") UUID caseTypeId,
                            @Param("advocateId") UUID advocateId, @Param("stageId") UUID stageId,
                            @Param("priority") String priority, Pageable pageable);

    Optional<CaseEntity> findByOfficeIdAndId(UUID officeId, UUID id);

    List<CaseEntity> findByOfficeIdAndIdIn(UUID officeId, List<UUID> ids);

    List<CaseEntity> findByOfficeIdAndClientIdAndArchivedFalse(UUID officeId, UUID clientId);

    List<CaseEntity> findByOfficeIdAndArchivedFalse(UUID officeId);

    List<CaseEntity> findByOfficeIdAndStatusAndArchivedFalse(UUID officeId, String status);

    List<CaseEntity> findByOfficeIdAndAssignedAdvocateIdAndArchivedFalse(UUID officeId, UUID advocateId);

    List<CaseEntity> findByOfficeIdAndInternalRefStartingWithOrderByInternalRefDesc(UUID officeId, String prefix);

    long countByOfficeId(UUID officeId);

    long countByOfficeIdAndStatusAndArchivedFalse(UUID officeId, String status);

    long countByOfficeIdAndStatusAndUpdatedAtGreaterThanEqual(UUID officeId, String status, LocalDateTime start);
}
