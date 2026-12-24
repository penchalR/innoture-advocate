package com.advocate.office.domain.onboarding;

/**
 * Environment-agnostic email delivery abstraction for invitations and password resets.
 * Implementations MUST report honest delivery status and never claim an email was sent
 * when no real mail transport is configured.
 */
public interface EmailDeliveryService {

    enum DeliveryStatus {
        SENT,
        DEV_ONLY,
        FAILED,
        NOT_CONFIGURED
    }

    record DeliveryResult(DeliveryStatus status, String detail) {}

    DeliveryResult sendInvitation(String toEmail, String fullName, String officeName, String role,
                                  String rawToken, String expiresAtIso);

    DeliveryResult sendPasswordReset(String toEmail, String fullName, String rawToken, String expiresAtIso);
}
