package com.advocate.office.domain.auth;

import com.advocate.office.common.ApiException;
import com.advocate.office.common.CurrentUser;
import com.advocate.office.config.JwtService;
import com.advocate.office.domain.audit.AuditService;
import com.advocate.office.domain.onboarding.EmailDeliveryService;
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
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Global identity + office membership management (V12 / DEF-002 long-term solution).
 * - Preserves legacy conflicting duplicate-email accounts strictly isolated (legacy_conflict=true)
 *   until ownership is verified — never merges accounts automatically.
 * - Supports multi-office identities with per-office roles, office selection, office switching,
 *   membership revocation, and instant JWT invalidation via token_version.
 * - Supports single-use hashed password reset tokens with global session invalidation.
 */
@Service
public class IdentityService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Set<String> PROD_PROFILES = Set.of("gcp", "prod", "production", "staging");

    public record MembershipView(UUID membershipId, UUID officeId, String officeName,
                                 UUID userId, String role, boolean active) {}

    public record LoginOutcome(
            String token,
            UUID id,
            UUID officeId,
            String officeName,
            String fullName,
            String email,
            String role,
            boolean officeSelectionRequired,
            String selectionToken,
            List<MembershipView> memberships) {}

    public record LegacyConflictView(UUID id, String email, UUID legacyUserId, UUID officeId,
                                     boolean hashMatchesPeer, String status, OffsetDateTime detectedAt) {}

    public record PasswordResetRequestResult(String status, String message, String devToken) {}

    private final JdbcTemplate jdbc;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService audit;
    private final EmailDeliveryService emailDelivery;
    private final boolean exposeDevToken;

    public IdentityService(JdbcTemplate jdbc, UserRepository users, PasswordEncoder passwordEncoder,
                           JwtService jwtService, AuditService audit, EmailDeliveryService emailDelivery,
                           Environment env) {
        this.jdbc = jdbc;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.audit = audit;
        this.emailDelivery = emailDelivery;
        this.exposeDevToken = Arrays.stream(env.getActiveProfiles())
                .map(p -> p.toLowerCase(Locale.ROOT))
                .noneMatch(PROD_PROFILES::contains);
    }

    public boolean hasGlobalIdentity(String rawEmail) {
        if (rawEmail == null || rawEmail.isBlank()) return false;
        Integer count = jdbc.queryForObject(
                "SELECT count(*) FROM user_identities WHERE lower(email) = ?",
                Integer.class, rawEmail.trim().toLowerCase(Locale.ROOT));
        return count != null && count > 0;
    }

    /** Idempotently ensures a newly created users row has matching identity + membership rows. */
    @Transactional
    public void ensureIdentityAndMembership(User user) {
        Integer exists = jdbc.queryForObject(
                "SELECT count(*) FROM office_memberships WHERE legacy_user_id = ?",
                Integer.class, user.getId());
        if (exists != null && exists > 0) {
            return;
        }
        String email = user.getEmail().trim().toLowerCase(Locale.ROOT);
        List<UUID> existingNonConflict = jdbc.queryForList("""
                SELECT id FROM user_identities
                 WHERE lower(email) = ? AND legacy_conflict = false
                """, UUID.class, email);
        UUID identityId;
        if (!existingNonConflict.isEmpty()) {
            identityId = existingNonConflict.get(0);
        } else {
            Integer anyOther = jdbc.queryForObject(
                    "SELECT count(*) FROM user_identities WHERE lower(email) = ?",
                    Integer.class, email);
            boolean conflict = anyOther != null && anyOther > 0;
            identityId = user.getId();
            jdbc.update("""
                    INSERT INTO user_identities (
                        id, email, full_name, password_hash, active, is_platform_admin,
                        token_version, legacy_conflict
                    ) VALUES (?, ?, ?, ?, ?, ?, 0, ?)
                    ON CONFLICT (id) DO NOTHING
                    """, identityId, email, user.getFullName(), user.getPasswordHash(),
                    Boolean.TRUE.equals(user.getActive()), Boolean.TRUE.equals(user.getPlatformAdmin()),
                    conflict);
        }
        jdbc.update("""
                INSERT INTO office_memberships (
                    id, identity_id, office_id, legacy_user_id, role, active, token_version
                ) VALUES (?, ?, ?, ?, ?, ?, 0)
                ON CONFLICT (legacy_user_id) DO NOTHING
                """, user.getId(), identityId, user.getOfficeId(), user.getId(),
                user.getRole(), Boolean.TRUE.equals(user.getActive()));
    }

    /** Syncs role/active/password updates on legacy users table and bumps token_version immediately. */
    @Transactional
    public void syncUserUpdate(User user) {
        jdbc.update("""
                UPDATE office_memberships
                   SET role = ?,
                       active = ?,
                       token_version = token_version + 1,
                       updated_at = now()
                 WHERE legacy_user_id = ?
                """, user.getRole(), Boolean.TRUE.equals(user.getActive()), user.getId());
    }

    public LoginOutcome login(String rawEmail, String password, UUID requestedOfficeId) {
        String email = rawEmail == null ? "" : rawEmail.trim().toLowerCase(Locale.ROOT);
        record IdentityRow(UUID id, String email, String fullName, String passwordHash,
                           boolean active, int tokenVersion, boolean legacyConflict) {}

        // First look up matching identities by email.
        List<IdentityRow> identities = jdbc.query("""
                SELECT id, email, full_name, password_hash, active, token_version, legacy_conflict
                  FROM user_identities
                 WHERE lower(email) = ?
                """, (rs, i) -> new IdentityRow(
                rs.getObject("id", UUID.class),
                rs.getString("email"),
                rs.getString("full_name"),
                rs.getString("password_hash"),
                rs.getBoolean("active"),
                rs.getInt("token_version"),
                rs.getBoolean("legacy_conflict")), email);

        if (identities.isEmpty()) {
            throw ApiException.unauthorized("Invalid email or password");
        }

        // Case 1: Explicit officeId supplied -> locate exact membership in that office.
        if (requestedOfficeId != null) {
            List<IdentityRow> matched = jdbc.query("""
                    SELECT i.id, i.email, i.full_name, i.password_hash, i.active, i.token_version, i.legacy_conflict
                      FROM user_identities i
                      JOIN office_memberships m ON m.identity_id = i.id
                     WHERE lower(i.email) = ?
                       AND m.office_id = ?
                       AND i.active = true
                       AND m.active = true
                    """, (rs, i) -> new IdentityRow(
                    rs.getObject("id", UUID.class),
                    rs.getString("email"),
                    rs.getString("full_name"),
                    rs.getString("password_hash"),
                    rs.getBoolean("active"),
                    rs.getInt("token_version"),
                    rs.getBoolean("legacy_conflict")), email, requestedOfficeId);
            if (matched.isEmpty()) {
                throw ApiException.unauthorized("Invalid email or password");
            }
            IdentityRow idRow = matched.get(0);
            if (!passwordEncoder.matches(password, idRow.passwordHash())) {
                throw ApiException.unauthorized("Invalid email or password");
            }
            return issueForOffice(idRow.id(), idRow.email(), idRow.fullName(), idRow.tokenVersion(), requestedOfficeId);
        }

        // Case 2: Multiple legacy conflicting identities share this email -> fail closed (DEF-002).
        if (identities.size() > 1) {
            long activeCount = identities.stream().filter(IdentityRow::active).count();
            if (activeCount == 0) {
                throw ApiException.unauthorized("Invalid email or password");
            }
            if (activeCount > 1) {
                throw new ApiException(HttpStatus.CONFLICT, "ambiguous_account",
                        "Multiple offices match this email address. Please specify officeId to sign in.");
            }
            identities = identities.stream().filter(IdentityRow::active).toList();
        }

        // Case 3: Single global identity -> verify password BEFORE revealing office memberships.
        IdentityRow idRow = identities.get(0);
        if (!idRow.active() || !passwordEncoder.matches(password, idRow.passwordHash())) {
            throw ApiException.unauthorized("Invalid email or password");
        }
        List<MembershipView> memberships = activeMembershipsForIdentity(idRow.id());
        if (memberships.isEmpty()) {
            throw ApiException.unauthorized("No active office membership found for this account");
        }
        if (memberships.size() == 1) {
            return issueForOffice(idRow.id(), idRow.email(), idRow.fullName(),
                    idRow.tokenVersion(), memberships.get(0).officeId());
        }
        String selectionToken = jwtService.createSelectionToken(idRow.id(), idRow.email(), idRow.tokenVersion());
        return new LoginOutcome(null, idRow.id(), null, null, idRow.fullName(), idRow.email(),
                null, true, selectionToken, memberships);
    }

    public LoginOutcome selectOffice(String selectionToken, UUID targetOfficeId) {
        if (selectionToken == null || selectionToken.isBlank() || targetOfficeId == null) {
            throw ApiException.badRequest("selectionToken and officeId are required");
        }
        JwtService.ParsedToken parsed = jwtService.parseDetailed(selectionToken);
        if (!"office_select".equals(parsed.purpose()) || parsed.identityId() == null) {
            throw ApiException.unauthorized("Invalid or expired office selection token");
        }
        record IdentityState(UUID id, String email, String fullName, boolean active, int tokenVersion) {}
        List<IdentityState> rows = jdbc.query("""
                SELECT id, email, full_name, active, token_version
                  FROM user_identities WHERE id = ?
                """, (rs, i) -> new IdentityState(
                rs.getObject("id", UUID.class), rs.getString("email"),
                rs.getString("full_name"), rs.getBoolean("active"), rs.getInt("token_version")),
                parsed.identityId());
        if (rows.isEmpty() || !rows.get(0).active()
                || parsed.tokenVersion() == null || rows.get(0).tokenVersion() != parsed.tokenVersion()) {
            throw ApiException.unauthorized("Selection token is no longer valid");
        }
        IdentityState st = rows.get(0);
        return issueForOffice(st.id(), st.email(), st.fullName(), st.tokenVersion(), targetOfficeId);
    }

    public LoginOutcome switchOffice(CurrentUser actor, UUID targetOfficeId) {
        if (targetOfficeId == null) {
            throw ApiException.badRequest("officeId is required");
        }
        record IdentityState(UUID id, String email, String fullName, boolean active, int tokenVersion) {}
        List<IdentityState> rows = jdbc.query("""
                SELECT i.id, i.email, i.full_name, i.active, i.token_version
                  FROM user_identities i
                  JOIN office_memberships m ON m.identity_id = i.id
                 WHERE m.legacy_user_id = ? AND m.office_id = ?
                """, (rs, i) -> new IdentityState(
                rs.getObject("id", UUID.class), rs.getString("email"),
                rs.getString("full_name"), rs.getBoolean("active"), rs.getInt("token_version")),
                actor.id(), actor.officeId());
        if (rows.isEmpty() || !rows.get(0).active()) {
            throw ApiException.unauthorized("Identity is no longer active");
        }
        IdentityState st = rows.get(0);
        LoginOutcome result = issueForOffice(st.id(), st.email(), st.fullName(), st.tokenVersion(), targetOfficeId);
        audit.record(targetOfficeId, "office_membership", result.id().toString(), "office_switch",
                result.id(), Map.of("fromOfficeId", actor.officeId().toString()));
        return result;
    }

    public List<MembershipView> myMemberships(CurrentUser actor) {
        List<UUID> idList = jdbc.queryForList(
                "SELECT identity_id FROM office_memberships WHERE legacy_user_id = ? AND office_id = ?",
                UUID.class, actor.id(), actor.officeId());
        if (idList.isEmpty()) {
            return List.of();
        }
        return activeMembershipsForIdentity(idList.get(0));
    }

    public List<LegacyConflictView> legacyConflicts(CurrentUser actor) {
        var user = users.findByOfficeIdAndId(actor.officeId(), actor.id())
                .orElseThrow(() -> ApiException.forbidden("Platform administrator access required"));
        if (!Boolean.TRUE.equals(user.getPlatformAdmin()) || !Boolean.TRUE.equals(user.getActive())) {
            throw ApiException.forbidden("Platform administrator access required");
        }
        return jdbc.query("""
                SELECT id, email, legacy_user_id, office_id, hash_matches_peer, status, detected_at
                  FROM legacy_identity_conflicts
                 ORDER BY detected_at DESC
                """, (rs, i) -> new LegacyConflictView(
                rs.getObject("id", UUID.class),
                rs.getString("email"),
                rs.getObject("legacy_user_id", UUID.class),
                rs.getObject("office_id", UUID.class),
                rs.getBoolean("hash_matches_peer"),
                rs.getString("status"),
                rs.getObject("detected_at", OffsetDateTime.class)));
    }

    @Transactional
    public PasswordResetRequestResult requestPasswordReset(String rawEmail) {
        String genericMsg = "If an eligible account exists for this email, reset instructions have been issued.";
        if (rawEmail == null || rawEmail.isBlank()) {
            return new PasswordResetRequestResult("ACCEPTED", genericMsg, null);
        }
        String email = rawEmail.trim().toLowerCase(Locale.ROOT);
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT id, full_name FROM user_identities
                 WHERE lower(email) = ? AND active = true AND legacy_conflict = false
                """, email);
        if (rows.size() != 1) {
            // Do not enumerate accounts or merge conflicting legacy identities.
            return new PasswordResetRequestResult("ACCEPTED", genericMsg, null);
        }
        UUID identityId = (UUID) rows.get(0).get("id");
        String fullName = String.valueOf(rows.get(0).get("full_name"));
        String rawToken = generateToken();
        String tokenHash = sha256Hex(rawToken);
        OffsetDateTime expiresAt = OffsetDateTime.now().plusHours(1);
        jdbc.update("""
                INSERT INTO password_reset_tokens (id, identity_id, token_hash, expires_at)
                VALUES (?, ?, ?, ?)
                """, UUID.randomUUID(), identityId, tokenHash, expiresAt);
        emailDelivery.sendPasswordReset(email, fullName, rawToken, expiresAt.toString());
        return new PasswordResetRequestResult("ACCEPTED", genericMsg, exposeDevToken ? rawToken : null);
    }

    @Transactional
    public void confirmPasswordReset(String rawToken, String newPassword) {
        if (rawToken == null || rawToken.isBlank() || newPassword == null
                || newPassword.length() < 8 || newPassword.length() > 128) {
            throw ApiException.badRequest("Valid reset token and password (8-128 chars) are required");
        }
        String tokenHash = sha256Hex(rawToken.trim());
        List<UUID> updatedIds = jdbc.query("""
                UPDATE password_reset_tokens
                   SET used_at = now()
                 WHERE token_hash = ?
                   AND used_at IS NULL
                   AND expires_at > now()
                RETURNING identity_id
                """, (rs, i) -> rs.getObject("identity_id", UUID.class), tokenHash);
        if (updatedIds.isEmpty()) {
            throw ApiException.badRequest("Reset token is invalid or expired");
        }
        UUID identityId = updatedIds.get(0);
        String newHash = passwordEncoder.encode(newPassword);
        jdbc.update("""
                UPDATE user_identities
                   SET password_hash = ?,
                       token_version = token_version + 1,
                       updated_at = now()
                 WHERE id = ?
                """, newHash, identityId);
        // Sync password hash to all linked legacy users rows belonging to this global identity.
        jdbc.update("""
                UPDATE users
                   SET password_hash = ?,
                       updated_at = now()
                 WHERE id IN (SELECT legacy_user_id FROM office_memberships WHERE identity_id = ?)
                """, newHash, identityId);
    }

    private LoginOutcome issueForOffice(UUID identityId, String email, String fullName,
                                        int identityTokenVersion, UUID targetOfficeId) {
        record TargetRow(UUID userId, String officeName, String role, int membershipVersion) {}
        List<TargetRow> targets = jdbc.query("""
                SELECT m.legacy_user_id, o.name AS office_name, m.role, m.token_version
                  FROM office_memberships m
                  JOIN offices o ON o.id = m.office_id
                 WHERE m.identity_id = ?
                   AND m.office_id = ?
                   AND m.active = true
                """, (rs, i) -> new TargetRow(
                rs.getObject("legacy_user_id", UUID.class),
                rs.getString("office_name"),
                rs.getString("role"),
                rs.getInt("token_version")), identityId, targetOfficeId);
        if (targets.isEmpty()) {
            throw ApiException.forbidden("You do not have an active membership in that office");
        }
        TargetRow t = targets.get(0);
        int combinedVersion = identityTokenVersion + t.membershipVersion();
        String token = jwtService.createToken(t.userId(), targetOfficeId, email, t.role(),
                identityId, combinedVersion);
        return new LoginOutcome(token, t.userId(), targetOfficeId, t.officeName(), fullName, email,
                t.role(), false, null, activeMembershipsForIdentity(identityId));
    }

    private List<MembershipView> activeMembershipsForIdentity(UUID identityId) {
        return jdbc.query("""
                SELECT m.id, m.office_id, o.name AS office_name, m.legacy_user_id, m.role, m.active
                  FROM office_memberships m
                  JOIN offices o ON o.id = m.office_id
                 WHERE m.identity_id = ? AND m.active = true
                 ORDER BY o.name, m.office_id
                """, (rs, i) -> new MembershipView(
                rs.getObject("id", UUID.class),
                rs.getObject("office_id", UUID.class),
                rs.getString("office_name"),
                rs.getObject("legacy_user_id", UUID.class),
                rs.getString("role"),
                rs.getBoolean("active")), identityId);
    }

    private static String generateToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String sha256Hex(String value) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
