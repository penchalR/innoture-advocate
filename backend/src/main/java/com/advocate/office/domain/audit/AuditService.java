package com.advocate.office.domain.audit;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Append-only audit trail; every mutation goes through here. */
@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    private final AuditLogRepository repository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    public void record(UUID officeId, String entity, String entityId, String action,
                       UUID actorId, Map<String, Object> details) {
        AuditLog entry = new AuditLog();
        entry.setId(UUID.randomUUID());
        entry.setOfficeId(officeId);
        entry.setEntity(entity);
        entry.setEntityId(entityId);
        entry.setAction(action);
        entry.setActorId(actorId);
        entry.setCreatedAt(LocalDateTime.now());
        try {
            entry.setDetails(objectMapper.writeValueAsString(details == null ? Map.of() : details));
        } catch (Exception ex) {
            log.warn("Could not serialize audit details", ex);
        }
        repository.save(entry);
    }
}
