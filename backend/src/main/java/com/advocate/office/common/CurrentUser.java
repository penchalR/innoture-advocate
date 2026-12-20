package com.advocate.office.common;

import java.util.UUID;

/** Principal resolved from the JWT on every request. */
public record CurrentUser(UUID id, UUID officeId, String email, String role) {
    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }

    public boolean isAssistant() {
        return "ASSISTANT".equals(role);
    }
}
