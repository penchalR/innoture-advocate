package com.advocate.office.domain.onboarding;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

/**
 * Default email delivery when SMTP is not configured.
 * - Outside production profiles: reports DEV_ONLY (logs metadata only, never secrets/tokens).
 * - Inside production/staging profiles: reports NOT_CONFIGURED (never fakes delivery).
 */
@Service
@ConditionalOnMissingBean(name = "smtpEmailDeliveryService")
public class FallbackEmailDeliveryService implements EmailDeliveryService {

    private static final Logger log = LoggerFactory.getLogger(FallbackEmailDeliveryService.class);
    private static final Set<String> PROD_PROFILES = Set.of("gcp", "prod", "production", "staging");

    private final boolean isProd;

    public FallbackEmailDeliveryService(Environment env) {
        this.isProd = Arrays.stream(env.getActiveProfiles())
                .map(p -> p.toLowerCase(Locale.ROOT))
                .anyMatch(PROD_PROFILES::contains);
    }

    @Override
    public DeliveryResult sendInvitation(String toEmail, String fullName, String officeName, String role,
                                         String rawToken, String expiresAtIso) {
        if (isProd) {
            log.warn("Invitation email not sent: SMTP_HOST is not configured");
            return new DeliveryResult(DeliveryStatus.NOT_CONFIGURED,
                    "SMTP email transport not configured (set SMTP_HOST)");
        }
        log.info("DEV_ONLY invitation delivery recorded for role={} office={} expiresAt={}",
                role, officeName, expiresAtIso);
        return new DeliveryResult(DeliveryStatus.DEV_ONLY,
                "Development mode: email not sent externally; use devToken to test acceptance");
    }

    @Override
    public DeliveryResult sendPasswordReset(String toEmail, String fullName, String rawToken, String expiresAtIso) {
        if (isProd) {
            log.warn("Password reset email not sent: SMTP_HOST is not configured");
            return new DeliveryResult(DeliveryStatus.NOT_CONFIGURED,
                    "SMTP email transport not configured (set SMTP_HOST)");
        }
        log.info("DEV_ONLY password reset delivery recorded expiresAt={}", expiresAtIso);
        return new DeliveryResult(DeliveryStatus.DEV_ONLY,
                "Development mode: email not sent externally; use devToken to test reset");
    }
}
