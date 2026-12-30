package com.advocate.office.domain.onboarding;

import com.advocate.office.common.ApiException;
import com.advocate.office.common.CurrentUser;
import com.advocate.office.domain.audit.AuditService;
import com.advocate.office.domain.auth.Office;
import com.advocate.office.domain.auth.OfficeRepository;
import com.advocate.office.domain.auth.User;
import com.advocate.office.domain.auth.UserRepository;
import com.advocate.office.domain.auth.IdentityService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * VakeelDesk Onboarding (Phase 4 / V12):
 * - Public signup submits a PENDING request only.
 * - Platform administrator APPROVE atomically transitions status -> APPROVED, creates the
 *   new offices row, inserts an inactive provisioning admin placeholder (password_hash='INVITED'
 *   — cannot log in!), and creates a single-use hashed ADMIN invitation via OfficeInvitationService.
 * - Zero plaintext passwords are ever generated or returned.
 */
@Service
public class OfficeSignupService {

    private static final Set<String> VALID_STATUSES = Set.of("PENDING", "APPROVED", "REJECTED");

    private final OfficeSignupRequestRepository repository;
    private final OfficeRepository offices;
    private final UserRepository users;
    private final IdentityService identityService;
    private final OfficeInvitationService invitationService;
    private final AuditService audit;
    private final JdbcTemplate jdbc;

    public OfficeSignupService(OfficeSignupRequestRepository repository,
                               OfficeRepository offices,
                               UserRepository users,
                               IdentityService identityService,
                               OfficeInvitationService invitationService,
                               AuditService audit,
                               JdbcTemplate jdbc) {
        this.repository = repository;
        this.offices = offices;
        this.users = users;
        this.identityService = identityService;
        this.invitationService = invitationService;
        this.audit = audit;
        this.jdbc = jdbc;
    }

    public record SubmitCommand(String officeName, String contactName, String contactEmail,
                                String phone, String state, String notes) {}

    public record ReviewOutcome(OfficeSignupRequest request, UUID provisionedOfficeId,
                                OfficeInvitationService.InvitationView initialInvitation) {}

    @Transactional
    public OfficeSignupRequest submit(SubmitCommand command) {
        String email = command.contactEmail().trim().toLowerCase(Locale.ROOT);
        if (repository.existsByContactEmailIgnoreCaseAndStatus(email, "PENDING")) {
            throw ApiException.conflict("A signup request for this email is already awaiting platform approval. An invitation is issued after approval.");
        }
        OfficeSignupRequest req = new OfficeSignupRequest();
        req.setId(UUID.randomUUID());
        req.setOfficeName(command.officeName().trim());
        req.setContactName(command.contactName().trim());
        req.setContactEmail(email);
        req.setPhone(blankToNull(command.phone()));
        req.setState(blankToNull(command.state()));
        req.setNotes(blankToNull(command.notes()));
        req.setStatus("PENDING");
        req.setCreatedAt(LocalDateTime.now());
        return repository.save(req);
    }

    public List<OfficeSignupRequest> list(CurrentUser actor, String status) {
        requirePlatformAdmin(actor);
        if (status == null || status.isBlank()) {
            return repository.findAllByOrderByCreatedAtDesc();
        }
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        if (!VALID_STATUSES.contains(normalized)) {
            throw ApiException.badRequest("status must be one of PENDING, APPROVED, REJECTED");
        }
        return repository.findByStatusOrderByCreatedAtDesc(normalized);
    }

    OfficeInvitationService.InvitationView initialInvitation(UUID requestId) {
        return invitationService.initialInvitation(requestId);
    }

    @Transactional
    public OfficeInvitationService.InvitationView resendInitialInvitation(CurrentUser actor, UUID requestId) {
        requirePlatformAdmin(actor);
        return invitationService.resendInitial(actor, requestId);
    }

    @Transactional
    public OfficeSignupRequest review(CurrentUser admin, UUID requestId, String decision, String reason) {
        return reviewWithProvisioning(admin, requestId, decision, reason).request();
    }

    @Transactional
    public ReviewOutcome reviewWithProvisioning(CurrentUser admin, UUID requestId, String decision, String reason) {
        requirePlatformAdmin(admin);
        String normalized = decision == null ? "" : decision.trim().toUpperCase(Locale.ROOT);
        if (!"APPROVE".equals(normalized) && !"REJECT".equals(normalized)) {
            throw ApiException.badRequest("decision must be APPROVE or REJECT");
        }
        String newStatus = "APPROVE".equals(normalized) ? "APPROVED" : "REJECTED";
        String rejectionReason = "REJECTED".equals(newStatus) ? blankToNull(reason) : null;
        // DEF-013: Atomic conditional state transition eliminates check-then-act race on concurrent reviews.
        int updated = jdbc.update("""
                UPDATE office_signup_requests
                   SET status = ?,
                       reviewed_by = ?,
                       reviewed_at = now(),
                       rejection_reason = ?
                 WHERE id = ? AND status = 'PENDING'
                """, newStatus, admin.id(), rejectionReason, requestId);
        if (updated == 0) {
            if (!repository.existsById(requestId)) {
                throw ApiException.notFound("Signup request not found");
            }
            throw ApiException.conflict("Signup request has already been reviewed");
        }

        OfficeSignupRequest req = repository.findById(requestId).orElseThrow();
        UUID provisionedOfficeId = null;
        OfficeInvitationService.InvitationView initialInvitation = null;
        if ("APPROVED".equals(newStatus)) {
            LocalDateTime now = LocalDateTime.now();
            Office office = new Office();
            office.setId(UUID.randomUUID());
            office.setName(req.getOfficeName());
            office.setCreatedAt(now);
            offices.saveAndFlush(office);
            provisionedOfficeId = office.getId();

            // Inactive placeholder (cannot authenticate: password_hash is non-BCrypt sentinel 'INVITED').
            User placeholder = new User();
            placeholder.setId(UUID.randomUUID());
            placeholder.setOfficeId(provisionedOfficeId);
            placeholder.setFullName(req.getContactName());
            placeholder.setEmail(req.getContactEmail().toLowerCase(Locale.ROOT));
            placeholder.setPasswordHash("INVITED");
            placeholder.setRole("ADMIN");
            placeholder.setActive(false);
            placeholder.setCreatedAt(now);
            placeholder.setUpdatedAt(now);
            users.saveAndFlush(placeholder);
            identityService.ensureIdentityAndMembership(placeholder);

            jdbc.update("UPDATE office_signup_requests SET provisioned_office_id = ? WHERE id = ?",
                    provisionedOfficeId, requestId);

            initialInvitation = invitationService.createInitialAdminInvitation(
                    provisionedOfficeId, requestId, req.getContactEmail(), req.getContactName(), placeholder.getId());
            // Note: createInitialAdminInvitation found inactive placeholder in office? Let's verify!
        }

        audit.record(admin.officeId(), "office_signup_request", requestId.toString(),
                "review_" + newStatus.toLowerCase(Locale.ROOT), admin.id(),
                provisionedOfficeId == null
                        ? Map.of("status", newStatus)
                        : Map.of("status", newStatus, "provisionedOfficeId", provisionedOfficeId.toString()));
        return new ReviewOutcome(req, provisionedOfficeId, initialInvitation);
    }

    private void requirePlatformAdmin(CurrentUser actor) {
        var user = users.findByOfficeIdAndId(actor.officeId(), actor.id())
                .orElseThrow(() -> ApiException.forbidden("Platform administrator access required"));
        if (!Boolean.TRUE.equals(user.getPlatformAdmin()) || !Boolean.TRUE.equals(user.getActive())) {
            throw ApiException.forbidden("Platform administrator access required");
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
