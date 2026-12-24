package com.advocate.office.domain.auth;

import com.advocate.office.common.ApiException;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * PostgreSQL-backed distributed brute-force login protection (spec section 22, DEF-021).
 * Works consistently across multiple backend instances and survives restarts without
 * adding Redis or paid services.
 * Bucket keys are HMAC-SHA256 pseudonymized using the server secret (reduces offline
 * dictionary reversal risk if the database leaks, though this is pseudonymization,
 * not complete anonymization). Never logs credentials or passwords.
 */
@Component
public class LoginRateLimiter {

    static final int MAX_FAILURES = 10;
    static final Duration WINDOW = Duration.ofMinutes(15);
    static final long WINDOW_SECONDS = WINDOW.toSeconds();

    private final JdbcTemplate jdbc;
    private final byte[] hmacKey;

    @Autowired
    public LoginRateLimiter(JdbcTemplate jdbc, @Value("${app.jwt.secret}") String secret) {
        this.jdbc = jdbc;
        this.hmacKey = (secret == null ? "" : secret).getBytes(StandardCharsets.UTF_8);
    }

    /** Convenience constructor for tests that do not supply a separate key. */
    public LoginRateLimiter(JdbcTemplate jdbc) {
        this(jdbc, "test-only-rate-limit-hmac-key-0123456789abcdef");
    }

    public void checkAllowed(String email, String clientIp) {
        String key = bucketKey(email, clientIp);
        Instant now = Instant.now();
        List<Instant> locked = jdbc.query("""
                SELECT locked_until
                  FROM login_rate_limits
                 WHERE bucket_key = ?
                   AND locked_until IS NOT NULL
                   AND locked_until > ?
                """, (rs, i) -> rs.getTimestamp("locked_until").toInstant(),
                key, Timestamp.from(now));
        if (!locked.isEmpty()) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "rate_limited",
                    "Too many failed login attempts. Please wait and try again.");
        }
    }

    public void recordFailure(String email, String clientIp) {
        String key = bucketKey(email, clientIp);
        // Single atomic upsert eliminates check-then-act races across concurrent instances.
        jdbc.update("""
                INSERT INTO login_rate_limits (bucket_key, failure_count, window_started_at, locked_until, updated_at)
                VALUES (?, 1, now(), CASE WHEN 1 >= ? THEN now() + make_interval(secs => ?) ELSE NULL END, now())
                ON CONFLICT (bucket_key) DO UPDATE SET
                  failure_count = CASE
                    WHEN login_rate_limits.window_started_at < now() - make_interval(secs => ?) THEN 1
                    ELSE login_rate_limits.failure_count + 1
                  END,
                  window_started_at = CASE
                    WHEN login_rate_limits.window_started_at < now() - make_interval(secs => ?) THEN now()
                    ELSE login_rate_limits.window_started_at
                  END,
                  locked_until = CASE
                    WHEN (CASE
                            WHEN login_rate_limits.window_started_at < now() - make_interval(secs => ?) THEN 1
                            ELSE login_rate_limits.failure_count + 1
                          END) >= ?
                      THEN now() + make_interval(secs => ?)
                    ELSE NULL
                  END,
                  updated_at = now()
                """,
                key, MAX_FAILURES, WINDOW_SECONDS,
                WINDOW_SECONDS,
                WINDOW_SECONDS,
                WINDOW_SECONDS, MAX_FAILURES, WINDOW_SECONDS);
    }

    public void clear(String email, String clientIp) {
        jdbc.update("DELETE FROM login_rate_limits WHERE bucket_key = ?", bucketKey(email, clientIp));
    }

    public int purgeExpired() {
        return jdbc.update("""
                DELETE FROM login_rate_limits
                 WHERE window_started_at < now() - make_interval(secs => ?)
                   AND (locked_until IS NULL OR locked_until < now())
                """, WINDOW_SECONDS);
    }

    String bucketKey(String email, String clientIp) {
        String e = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        String ip = clientIp == null ? "unknown" : clientIp.trim();
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(hmacKey, "HmacSHA256"));
            byte[] digest = mac.doFinal((e + "|" + ip).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("HmacSHA256 unavailable", ex);
        }
    }
}
