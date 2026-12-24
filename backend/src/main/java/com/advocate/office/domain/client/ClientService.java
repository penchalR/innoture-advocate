package com.advocate.office.domain.client;

import com.advocate.office.common.ApiException;
import com.advocate.office.domain.audit.AuditService;
import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClientService {

    private final ClientRepository clients;
    private final AuditService audit;

    public ClientService(ClientRepository clients, AuditService audit) {
        this.clients = clients;
        this.audit = audit;
    }

    public java.util.List<Client> search(UUID officeId, String q, int page, int size) {
        if (page < 0 || size < 1 || size > 500) {
            throw ApiException.badRequest("page must be non-negative and size must be between 1 and 500");
        }
        String pattern = (q == null || q.isBlank()) ? null : "%" + q.trim().toLowerCase() + "%";
        return clients.search(officeId, pattern, PageRequest.of(page, size)).getContent();
    }

    public Client get(UUID officeId, UUID id) {
        return clients.findByOfficeIdAndId(officeId, id)
                .orElseThrow(() -> ApiException.notFound("Client not found"));
    }

    @Transactional
    public Client create(UUID officeId, String fullName, String mobile, String email, String address,
                         String notes, UUID actorId) {
        if (fullName == null || fullName.isBlank()) {
            throw ApiException.badRequest("fullName is required");
        }
        Client client = new Client();
        client.setId(UUID.randomUUID());
        client.setOfficeId(officeId);
        client.setFullName(fullName.trim());
        client.setMobile(mobile);
        client.setEmail(email);
        client.setAddress(address);
        client.setNotes(notes);
        LocalDateTime now = LocalDateTime.now();
        client.setCreatedAt(now);
        client.setUpdatedAt(now);
        Client saved = clients.save(client);
        audit.record(officeId, "client", saved.getId().toString(), "create", actorId,
                java.util.Map.of("fullName", saved.getFullName()));
        return saved;
    }

    @Transactional
    public Client update(UUID officeId, UUID id, String fullName, String mobile, String email, String address,
                         String notes, UUID actorId) {
        if (fullName == null || fullName.isBlank()) {
            throw ApiException.badRequest("fullName is required");
        }
        Client client = get(officeId, id);
        client.setFullName(fullName.trim());
        client.setMobile(mobile);
        client.setEmail(email);
        client.setAddress(address);
        client.setNotes(notes);
        client.setUpdatedAt(LocalDateTime.now());
        Client saved = clients.save(client);
        audit.record(officeId, "client", saved.getId().toString(), "update", actorId,
                java.util.Map.of("fullName", saved.getFullName()));
        return saved;
    }
}
