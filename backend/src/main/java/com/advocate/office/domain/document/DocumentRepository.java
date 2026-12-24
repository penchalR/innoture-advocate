package com.advocate.office.domain.document;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DocumentRepository extends JpaRepository<DocumentFile, UUID> {

    List<DocumentFile> findByOfficeIdAndCaseIdAndDeletedAtIsNullOrderByUploadedAtDesc(UUID officeId, UUID caseId);

    List<DocumentFile> findByOfficeIdAndDeletedAtIsNotNullOrderByDeletedAtDesc(UUID officeId);

    List<DocumentFile> findByOfficeIdAndDeletedAtIsNotNullAndPurgeAfterLessThanEqual(
            UUID officeId, LocalDateTime cutoff);

    Optional<DocumentFile> findByOfficeIdAndId(UUID officeId, UUID id);

    Optional<DocumentFile> findByOfficeIdAndIdAndDeletedAtIsNull(UUID officeId, UUID id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update DocumentFile d set d.approvedAt = :approvedAt, d.approvedBy = :approvedBy "
            + "where d.officeId = :officeId and d.id = :id and d.deletedAt is null")
    int approveIfActive(@Param("officeId") UUID officeId, @Param("id") UUID id,
                        @Param("approvedAt") LocalDateTime approvedAt, @Param("approvedBy") UUID approvedBy);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update DocumentFile d set d.deletedAt = :deletedAt, d.deletedBy = :deletedBy, d.purgeAfter = :purgeAfter "
            + "where d.officeId = :officeId and d.id = :id and d.deletedAt is null")
    int softDeleteIfActive(@Param("officeId") UUID officeId, @Param("id") UUID id,
                           @Param("deletedAt") LocalDateTime deletedAt, @Param("deletedBy") UUID deletedBy,
                           @Param("purgeAfter") LocalDateTime purgeAfter);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update DocumentFile d set d.deletedAt = null, d.deletedBy = null, d.purgeAfter = null "
            + "where d.officeId = :officeId and d.id = :id and d.deletedAt is not null "
            + "and (d.purgeAfter is null or d.purgeAfter >= :now)")
    int restoreIfEligible(@Param("officeId") UUID officeId, @Param("id") UUID id, @Param("now") LocalDateTime now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from DocumentFile d where d.officeId = :officeId and d.id = :id "
            + "and d.deletedAt is not null and d.purgeAfter <= :cutoff")
    int deleteIfExpired(@Param("officeId") UUID officeId, @Param("id") UUID id, @Param("cutoff") LocalDateTime cutoff);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update DocumentFile d set d.extractionStatus = :status "
            + "where d.officeId = :officeId and d.id = :id and d.deletedAt is null")
    int updateExtractionStatusIfActive(@Param("officeId") UUID officeId, @Param("id") UUID id,
                                       @Param("status") String status);
}
