package com.advocate.office.domain.audit;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {
    long countByOfficeId(UUID officeId);
}
