package com.advocate.office.config;

import com.advocate.office.common.CurrentUser;
import com.advocate.office.common.ApiException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final SecretKey key;
    private final long ttlMinutes;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.ttl-minutes:720}") long ttlMinutes,
                      org.springframework.core.env.Environment env) {
        byte[] secretBytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < 32) {
            throw new IllegalStateException("app.jwt.secret must be at least 32 bytes for HS256 signing");
        }
        for (String profile : env.getActiveProfiles()) {
            if ("gcp".equalsIgnoreCase(profile) || "staging".equalsIgnoreCase(profile)
                    || "prod".equalsIgnoreCase(profile) || "production".equalsIgnoreCase(profile)) {
                String lower = secret.toLowerCase(java.util.Locale.ROOT);
                long distinctChars = secret.chars().distinct().count();
                if (secret.isBlank() || lower.contains("change-me") || lower.contains("default")
                        || lower.contains("secret") || lower.contains("password") || distinctChars < 10) {
                    throw new IllegalStateException("Production/staging requires an explicit high-entropy non-default JWT_SECRET");
                }
            }
        }
        this.key = Keys.hmacShaKeyFor(secretBytes);
        this.ttlMinutes = ttlMinutes;
    }

    public record ParsedToken(CurrentUser user, UUID identityId, Integer tokenVersion, String purpose) {}

    public String createToken(UUID userId, UUID officeId, String email, String role) {
        return createToken(userId, officeId, email, role, null, null);
    }

    public String createToken(UUID userId, UUID officeId, String email, String role,
                              UUID identityId, Integer tokenVersion) {
        Instant now = Instant.now();
        var builder = Jwts.builder()
                .subject(email)
                .claim("uid", userId.toString())
                .claim("oid", officeId.toString())
                .claim("role", role)
                .claim("purpose", "access")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(ttlMinutes * 60)));
        if (identityId != null) {
            builder.claim("iid", identityId.toString());
        }
        if (tokenVersion != null) {
            builder.claim("ver", tokenVersion);
        }
        return builder.signWith(key).compact();
    }

    /** Short-lived (5 min) token restricted strictly to POST /api/v1/auth/select-office. */
    public String createSelectionToken(UUID identityId, String email, int tokenVersion) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(email)
                .claim("iid", identityId.toString())
                .claim("ver", tokenVersion)
                .claim("purpose", "office_select")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(300)))
                .signWith(key)
                .compact();
    }

    public ParsedToken parseDetailed(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            String purpose = claims.get("purpose", String.class);
            if (purpose == null) {
                purpose = "access";
            }
            String iidRaw = claims.get("iid", String.class);
            UUID identityId = iidRaw == null ? null : UUID.fromString(iidRaw);
            Number verNum = claims.get("ver", Number.class);
            Integer ver = verNum == null ? null : verNum.intValue();
            if ("office_select".equals(purpose)) {
                return new ParsedToken(null, identityId, ver, purpose);
            }
            CurrentUser cu = new CurrentUser(
                    UUID.fromString(claims.get("uid", String.class)),
                    UUID.fromString(claims.get("oid", String.class)),
                    claims.getSubject(),
                    claims.get("role", String.class));
            return new ParsedToken(cu, identityId, ver, purpose);
        } catch (JwtException | IllegalArgumentException ex) {
            throw ApiException.unauthorized("Invalid or expired token");
        }
    }

    public CurrentUser parse(String token) {
        ParsedToken parsed = parseDetailed(token);
        if (!"access".equals(parsed.purpose()) || parsed.user() == null) {
            throw ApiException.unauthorized("Invalid or expired token");
        }
        return parsed.user();
    }
}
