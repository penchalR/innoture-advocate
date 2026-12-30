package com.advocate.office.domain.onboarding;

import com.advocate.office.common.ApiException;
import com.advocate.office.common.CurrentUser;
import com.advocate.office.domain.audit.AuditService;
import com.advocate.office.domain.auth.IdentityService;
import com.advocate.office.domain.auth.User;
import com.advocate.office.domain.auth.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * VakeelDesk Onboarding (Phase 3 / V12):
 * - Single-use CSPRNG tokens stored only as SHA-256 hex digest.
 * - Supports inviting brand-new users OR existing global identities (requires matching password
 *   on accept to prevent account takeover; links into office_memberships with office-specific role).
 * - Tracks honest email delivery status via EmailDeliveryService.
 * - Supports resend (rotates token hash & expiry atomically) and initial admin provisioning
 *   after platform-admin approval of an office signup request.
 */
@Service
public class OfficeInvitationService {

    private static final Set<String> VALID_ROLES = Set.of("ADMIN", "ADVOCATE", "ASSISTANT");
    private static final Set<String> PROD_PROFILES = Set.of("gcp", "prod", "production", "staging");
    private static final SecureRandom RANDOM = new SecureRandom();

    public record InvitationView(
            UUID id,
            UUID officeId,
            String email,
            String fullName,
            String role,
            String status,
            UUID invitedBy,
            OffsetDateTime expiresAt,
            OffsetDateTime acceptedAt,
            OffsetDateTime revokedAt,
            OffsetDateTime createdAt,
            String deliveryStatus,
            String deliveryError,
            int resentCount,
            String devToken) {}

    public record AcceptedUserView(UUID id, UUID officeId, String fullName, String email, String role,
                                   boolean existingIdentityLinked) {}

    private final JdbcTemplate jdbc;
    private final UserRepository users;
    private final IdentityService identityService;
    private final PasswordEncoder passwordEncoder;
    private final AuditService audit;
    private final EmailDeliveryService emailDelivery;
    private final long expiryHours;
    private final boolean exposeDevToken;

    public OfficeInvitationService(
            JdbcTemplate jdbc,
            UserRepository users,
            IdentityService identityService,
            PasswordEncoder passwordEncoder,
            AuditService audit,
            EmailDeliveryService emailDelivery,
            Environment env,
            @Value("${app.invitations.expiry-hours:24}") long expiryHours) {
        this.jdbc = jdbc;
        this.users = users;
        this.identityService = identityService;
        this.passwordEncoder = passwordEncoder;
        this.audit = audit;
        this.emailDelivery = emailDelivery;
        this.expiryHours = Math.max(1, Math.min(expiryHours, 168));
        this.exposeDevToken = Arrays.stream(env.getActiveProfiles())
                .map(p -> p.toLowerCase(Locale.ROOT))
                .noneMatch(PROD_PROFILES::contains);
    }

    @Transactional
    public InvitationView create(CurrentUser actor, String rawEmail, String rawFullName, String rawRole) {
        if (!"ADMIN".equals(actor.role())) {
            throw ApiException.forbidden("Only office administrators may invite users");
        }
        return createInternal(actor.officeId(), actor.id(), null, rawEmail, rawFullName, rawRole);
    }

    /** Called inside OfficeSignupService.review("APPROVE") after creating the new office. */
    @Transactional
    public InvitationView createInitialAdminInvitation(UUID officeId, UUID signupRequestId,
                                                       String email, String fullName, UUID invitedBy) {
        return createInternal(officeId, invitedBy, signupRequestId, email, fullName, "ADMIN");
    }

    private InvitationView createInternal(UUID officeId, UUID invitedBy, UUID signupRequestId,
                                          String rawEmail, String rawFullName, String rawRole) {
        String email = normalizeEmail(rawEmail);
        String fullName = rawFullName == null ? "" : rawFullName.trim();
        if (fullName.isEmpty() || fullName.length() > 200) {
            throw ApiException.badRequest("fullName must be between 1 and 200 characters");
        }
        String role = rawRole == null ? "" : rawRole.trim().toUpperCase(Locale.ROOT);
        if (!VALID_ROLES.contains(role)) {
            throw ApiException.badRequest("role must be one of ADMIN, ADVOCATE, ASSISTANT");
        }
        if (users.findByOfficeIdAndEmailIgnoreCase(officeId, email)
                .filter(u -> Boolean.TRUE.equals(u.getActive())).isPresent()) {
            throw ApiException.conflict("A user with this email already exists in this office");
        }

        jdbc.update("""
                UPDATE office_invitations
                   SET status = 'EXPIRED'
                 WHERE office_id = ?
                   AND lower(email) = ?
                   AND status = 'PENDING'
                   AND expires_at <= now()
                """, officeId, email);

        Integer activePending = jdbc.queryForObject("""
                SELECT count(*) FROM office_invitations
                 WHERE office_id = ? AND lower(email) = ? AND status = 'PENDING'
                """, Integer.class, officeId, email);
        if (activePending != null && activePending > 0) {
            throw ApiException.conflict("A pending invitation already exists for this email in this office");
        }

        String rawToken = generateToken();
        String tokenHash = sha256Hex(rawToken);
        UUID id = UUID.randomUUID();
        OffsetDateTime expiresAt = OffsetDateTime.now().plusHours(expiryHours);

        // If signupRequestId is provided, invited_by references the platform admin (who may belong to another office);
        // ensure a bootstrap office membership exists OR keep FK satisfied by inserting invited_by as null-safe placeholder?
        // V11 has FK (office_id, invited_by) REFERENCES users(office_id, id). Callers provisioning a new office create a
        // disabled bootstrap placeholder user or pass an office user ID.
        jdbc.update("""
                INSERT INTO office_invitations (
                    id, office_id, email, full_name, role, token_hash, status, invited_by, expires_at,
                    signup_request_id, delivery_status
                ) VALUES (?, ?, ?, ?, ?, ?, 'PENDING', ?, ?, ?, 'PENDING')
                """, id, officeId, email, fullName, role, tokenHash, invitedBy, expiresAt, signupRequestId);

        String officeName = lookupOfficeName(officeId);
        EmailDeliveryService.DeliveryResult delivery = emailDelivery.sendInvitation(
                email, fullName, officeName, role, rawToken, expiresAt.toString());
        recordDelivery(id, delivery, false);

        audit.record(officeId, "office_invitation", id.toString(), "invite_create", invitedBy,
                Map.of("role", role, "expiresAt", expiresAt.toString(),
                        "deliveryStatus", delivery.status().name()));

        return findOne(officeId, id, exposeDevToken ? rawToken : null);
    }

    public List<InvitationView> list(CurrentUser actor) {
        if (!"ADMIN".equals(actor.role())) {
            throw ApiException.forbidden("Only office administrators may view invitations");
        }
        return jdbc.query("""
                SELECT id, office_id, email, full_name, role,
                       CASE WHEN status = 'PENDING' AND expires_at <= now() THEN 'EXPIRED' ELSE status END AS status,
                       invited_by, expires_at, accepted_at, revoked_at, created_at,
                       delivery_status, delivery_error, resent_count
                  FROM office_invitations
                 WHERE office_id = ?
                 ORDER BY created_at DESC
                 LIMIT 200
                """, (rs, i) -> new InvitationView(
                rs.getObject("id", UUID.class),
                rs.getObject("office_id", UUID.class),
                rs.getString("email"),
                rs.getString("full_name"),
                rs.getString("role"),
                rs.getString("status"),
                rs.getObject("invited_by", UUID.class),
                rs.getObject("expires_at", OffsetDateTime.class),
                rs.getObject("accepted_at", OffsetDateTime.class),
                rs.getObject("revoked_at", OffsetDateTime.class),
                rs.getObject("created_at", OffsetDateTime.class),
                rs.getString("delivery_status"),
                rs.getString("delivery_error"),
                rs.getInt("resent_count"),
                null), actor.officeId());
    }

    @Transactional
    public InvitationView resend(CurrentUser actor, UUID invitationId) {
        if (!"ADMIN".equals(actor.role())) {
            throw ApiException.forbidden("Only office administrators may resend invitations");
        }
        return resendForOffice(actor, actor.officeId(), invitationId);
    }

    // Called only after OfficeSignupService checks platform administrator privileges.
    InvitationView resendInitial(CurrentUser actor, UUID signupRequestId) {
        InvitationView existing = initialInvitation(signupRequestId);
        if (existing == null) throw ApiException.notFound("Initial invitation not found");
        return resendForOffice(actor, existing.officeId(), existing.id());
    }

    InvitationView initialInvitation(UUID signupRequestId) {
        var rows = jdbc.query("""
                SELECT office_id, id FROM office_invitations
                WHERE signup_request_id = ? ORDER BY created_at DESC LIMIT 1
                """, (rs, i) -> findOne(rs.getObject("office_id", UUID.class),
                rs.getObject("id", UUID.class), null), signupRequestId);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private InvitationView resendForOffice(CurrentUser actor, UUID officeId, UUID invitationId) {
        String rawToken = generateToken();
        String tokenHash = sha256Hex(rawToken);
        OffsetDateTime newExpiry = OffsetDateTime.now().plusHours(expiryHours);
        int updated = jdbc.update("""
                UPDATE office_invitations
                   SET token_hash = ?,
                       expires_at = ?,
                       status = 'PENDING',
                       resent_count = resent_count + 1
                 WHERE office_id = ? AND id = ? AND status IN ('PENDING', 'EXPIRED')
                """, tokenHash, newExpiry, officeId, invitationId);
        if (updated == 0) {
            Integer exists = jdbc.queryForObject(
                    "SELECT count(*) FROM office_invitations WHERE office_id = ? AND id = ?",
                    Integer.class, officeId, invitationId);
            if (exists == null || exists == 0) {
                throw ApiException.notFound("Invitation not found");
            }
            throw ApiException.conflict("Accepted or revoked invitations cannot be resent");
        }
        InvitationView row = findOne(officeId, invitationId, null);
        String officeName = lookupOfficeName(officeId);
        EmailDeliveryService.DeliveryResult delivery = emailDelivery.sendInvitation(
                row.email(), row.fullName(), officeName, row.role(), rawToken, newExpiry.toString());
        recordDelivery(invitationId, delivery, true);
        audit.record(actor.officeId(), "office_invitation", invitationId.toString(), "invite_resend", actor.id(),
                Map.of("deliveryStatus", delivery.status().name()));
        return findOne(officeId, invitationId, exposeDevToken ? rawToken : null);
    }

    @Transactional
    public InvitationView revoke(CurrentUser actor, UUID invitationId) {
        if (!"ADMIN".equals(actor.role())) {
            throw ApiException.forbidden("Only office administrators may revoke invitations");
        }
        int updated = jdbc.update("""
                UPDATE office_invitations
                   SET status = 'REVOKED', revoked_at = now()
                 WHERE office_id = ? AND id = ? AND status = 'PENDING'
                """, actor.officeId(), invitationId);
        if (updated == 0) {
            Integer exists = jdbc.queryForObject(
                    "SELECT count(*) FROM office_invitations WHERE office_id = ? AND id = ?",
                    Integer.class, actor.officeId(), invitationId);
            if (exists == null || exists == 0) {
                throw ApiException.notFound("Invitation not found");
            }
            throw ApiException.conflict("Invitation is no longer pending");
        }
        audit.record(actor.officeId(), "office_invitation", invitationId.toString(), "invite_revoke", actor.id(),
                Map.of());
        return findOne(actor.officeId(), invitationId, null);
    }

    @Transactional
    public AcceptedUserView accept(String rawToken, String password) {
        if (rawToken == null || rawToken.isBlank() || rawToken.length() > 200) {
            throw ApiException.badRequest("A valid invitation token is required");
        }
        if (password == null || password.length() < 8 || password.length() > 128) {
            throw ApiException.badRequest("Password must be between 8 and 128 characters");
        }
        String tokenHash = sha256Hex(rawToken.trim());

        record InviteRow(UUID id, UUID officeId, String email, String fullName, String role,
                         String status, OffsetDateTime expiresAt) {}
        List<InviteRow> rows = jdbc.query("""
                SELECT id, office_id, email, full_name, role, status, expires_at
                  FROM office_invitations
                 WHERE token_hash = ?
                   FOR UPDATE
                """, (rs, i) -> new InviteRow(
                rs.getObject("id", UUID.class),
                rs.getObject("office_id", UUID.class),
                rs.getString("email"),
                rs.getString("full_name"),
                rs.getString("role"),
                rs.getString("status"),
                rs.getObject("expires_at", OffsetDateTime.class)), tokenHash);
        if (rows.isEmpty()) {
            throw ApiException.notFound("Invitation token is invalid");
        }
        InviteRow inv = rows.get(0);
        if ("ACCEPTED".equals(inv.status())) {
            throw ApiException.conflict("Invitation has already been accepted");
        }
        if ("REVOKED".equals(inv.status())) {
            throw new ApiException(HttpStatus.GONE, "invitation_revoked", "Invitation has been revoked");
        }
        if ("EXPIRED".equals(inv.status()) || !inv.expiresAt().isAfter(OffsetDateTime.now())) {
            jdbc.update("UPDATE office_invitations SET status = 'EXPIRED' WHERE id = ? AND status = 'PENDING'",
                    inv.id());
            throw new ApiException(HttpStatus.GONE, "invitation_expired", "Invitation has expired");
        }

        int claimed = jdbc.update("""
                UPDATE office_invitations
                   SET status = 'ACCEPTED', accepted_at = now()
                 WHERE id = ? AND status = 'PENDING' AND expires_at > now()
                """, inv.id());
        if (claimed == 0) {
            throw ApiException.conflict("Invitation is no longer valid");
        }

        // Check if this email already has a non-conflicting global identity in another office.
        List<Map<String, Object>> existingGlobal = jdbc.queryForList("""
                SELECT id, password_hash FROM user_identities
                 WHERE lower(email) = ? AND legacy_conflict = false AND password_hash <> 'INVITED'
                """, inv.email().toLowerCase(Locale.ROOT));
        boolean existingLinked = false;
        String storedPasswordHash;
        if (!existingGlobal.isEmpty()) {
            String existingHash = String.valueOf(existingGlobal.get(0).get("password_hash"));
            if (!passwordEncoder.matches(password, existingHash)) {
                // Prevent account takeover or silently overwriting an existing global identity's password.
                throw new ApiException(HttpStatus.UNAUTHORIZED, "existing_account_password_mismatch",
                        "An account with this email already exists on VakeelDesk. Enter your existing password to join this office.");
            }
            storedPasswordHash = existingHash;
            existingLinked = true;
        } else {
            storedPasswordHash = passwordEncoder.encode(password);
        }

        // If a disabled provisioning placeholder exists in this office with the exact email (from signup approval),
        // or a regular active user already exists, handle strictly without duplicating.
        var existingOfficeUser = users.findByOfficeIdAndEmailIgnoreCase(inv.officeId(), inv.email());
        User saved;
        if (existingOfficeUser.isPresent()) {
            User existing = existingOfficeUser.get();
            if (Boolean.TRUE.equals(existing.getActive())) {
                throw ApiException.conflict("An account with this email already exists in this office");
            }
            existing.setFullName(inv.fullName());
            existing.setRole(inv.role());
            existing.setPasswordHash(storedPasswordHash);
            existing.setActive(true);
            existing.setUpdatedAt(LocalDateTime.now());
            saved = users.saveAndFlush(existing);
            jdbc.update("""
                    UPDATE user_identities SET password_hash = ?, active = true, updated_at = now()
                     WHERE id = (SELECT identity_id FROM office_memberships WHERE legacy_user_id = ?)
                    """, storedPasswordHash, saved.getId());
            identityService.syncUserUpdate(saved);
        } else {
            LocalDateTime now = LocalDateTime.now();
            User user = new User();
            user.setId(UUID.randomUUID());
            user.setOfficeId(inv.officeId());
            user.setFullName(inv.fullName());
            user.setEmail(inv.email());
            user.setPasswordHash(storedPasswordHash);
            user.setRole(inv.role());
            user.setActive(true);
            user.setCreatedAt(now);
            user.setUpdatedAt(now);
            saved = users.saveAndFlush(user);
            identityService.ensureIdentityAndMembership(saved);
        }

        audit.record(inv.officeId(), "office_invitation", inv.id().toString(), "invite_accept", saved.getId(),
                Map.of("role", saved.getRole(), "existingIdentityLinked", existingLinked));

        return new AcceptedUserView(saved.getId(), saved.getOfficeId(), saved.getFullName(),
                saved.getEmail(), saved.getRole(), existingLinked);
    }

    private void recordDelivery(UUID id, EmailDeliveryService.DeliveryResult result, boolean ignoreError) {
        String err = result.status() == EmailDeliveryService.DeliveryStatus.SENT ? null : result.detail();
        if (err != null && err.length() > 490) err = err.substring(0, 490);
        jdbc.update("""
                UPDATE office_invitations
                   SET delivery_status = ?,
                       delivery_error = ?,
                       sent_at = CASE WHEN ? = 'SENT' THEN now() ELSE sent_at END
                 WHERE id = ?
                """, result.status().name(), err, result.status().name(), id);
    }

    private String lookupOfficeName(UUID officeId) {
        List<String> names = jdbc.queryForList("SELECT name FROM offices WHERE id = ?", String.class, officeId);
        return names.isEmpty() ? "VakeelDesk Office" : names.get(0);
    }

    private InvitationView findOne(UUID officeId, UUID id, String devToken) {
        return jdbc.queryForObject("""
                SELECT id, office_id, email, full_name, role, status, invited_by,
                       expires_at, accepted_at, revoked_at, created_at,
                       delivery_status, delivery_error, resent_count
                  FROM office_invitations
                 WHERE office_id = ? AND id = ?
                """, (rs, i) -> new InvitationView(
                rs.getObject("id", UUID.class),
                rs.getObject("office_id", UUID.class),
                rs.getString("email"),
                rs.getString("full_name"),
                rs.getString("role"),
                rs.getString("status"),
                rs.getObject("invited_by", UUID.class),
                rs.getObject("expires_at", OffsetDateTime.class),
                rs.getObject("accepted_at", OffsetDateTime.class),
                rs.getObject("revoked_at", OffsetDateTime.class),
                rs.getObject("created_at", OffsetDateTime.class),
                rs.getString("delivery_status"),
                rs.getString("delivery_error"),
                rs.getInt("resent_count"),
                devToken), officeId, id);
    }

    private static String normalizeEmail(String raw) {
        if (raw == null || raw.isBlank()) {
            throw ApiException.badRequest("email is required");
        }
        String trimmed = raw.trim().toLowerCase(Locale.ROOT);
        if (trimmed.length() > 255 || !trimmed.contains("@") || trimmed.startsWith("@") || trimmed.endsWith("@")) {
            throw ApiException.badRequest("A valid email address is required");
        }
        return trimmed;
    }

    static String generateToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String sha256Hex(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
