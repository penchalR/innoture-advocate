package com.advocate.office.domain.auth;

import com.advocate.office.config.AdminBootstrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;

/** Synchronize direct, unconditional web access only for the development office. */
@Service
public class WebAccess {
    public enum Status { GRANTED, REVOKED, PENDING, UNAVAILABLE, MANUAL }
    private static final Logger log = LoggerFactory.getLogger(WebAccess.class);
    private static final String ROLE = "roles/iap.httpsResourceAccessor";
    private final IapPolicyClient client;
    private final boolean enabled;

    WebAccess(IapPolicyClient client, @Value("${app.iap.enabled:false}") boolean enabled) {
        this.client = client;
        this.enabled = enabled;
    }

    private boolean eligible(User user) {
        return enabled && AdminBootstrapper.OFFICE_ID.equals(user.getOfficeId())
                && user.getEmail().matches("(?i)[a-z0-9._+-]+@innoture\\.co\\.in");
    }

    private static String member(User user) {
        return "user:" + user.getEmail().toLowerCase(Locale.ROOT);
    }

    private static boolean direct(JsonNode binding) {
        return ROLE.equals(binding.path("role").asText()) && !binding.has("condition");
    }

    Function<User, Status> snapshot(List<User> users) {
        if (users.stream().noneMatch(this::eligible)) return u -> Status.MANUAL;
        Set<String> grants = new HashSet<>();
        try {
            for (JsonNode binding : client.read(client.token()).path("bindings")) {
                if (direct(binding)) binding.path("members").forEach(m -> grants.add(m.asText().toLowerCase(Locale.ROOT)));
            }
        } catch (Exception e) {
            failure(e);
            return u -> eligible(u) ? Status.UNAVAILABLE : Status.MANUAL;
        }
        return u -> {
            if (!eligible(u)) return Status.MANUAL;
            boolean granted = grants.contains(member(u));
            if (granted != Boolean.TRUE.equals(u.getActive())) return Status.PENDING;
            return granted ? Status.GRANTED : Status.REVOKED;
        };
    }

    Status sync(User user) {
        if (!eligible(user)) return Status.MANUAL;
        boolean active = Boolean.TRUE.equals(user.getActive());
        try {
            String token = client.token();
            for (int attempt = 0; attempt < 3; attempt++) {
                ObjectNode policy = client.read(token);
                if (change(policy, member(user), active)) {
                    try {
                        client.write(token, policy);
                    } catch (HttpClientErrorException.Conflict conflict) {
                        if (attempt < 2) continue;
                        throw conflict;
                    }
                }
                log.info("Direct IAP access reconciled for user {} active={}", user.getId(), active);
                return active ? Status.GRANTED : Status.REVOKED;
            }
        } catch (Exception e) {
            failure(e);
        }
        return Status.UNAVAILABLE;
    }

    private static void failure(Exception e) {
        if (e instanceof InterruptedException) Thread.currentThread().interrupt();
        log.warn("IAP sync failed: {}", e instanceof HttpClientErrorException error
                ? error.getStatusCode() : e.getClass().getSimpleName());
    }

    static boolean change(ObjectNode policy, String member, boolean grant) {
        ArrayNode bindings = policy.withArray("bindings");
        ArrayNode target = null;
        boolean changed = false;
        for (int i = bindings.size() - 1; i >= 0; i--) {
            JsonNode binding = bindings.get(i);
            if (!direct(binding)) continue;
            target = (ArrayNode) binding.get("members");
            for (int j = target.size() - 1; j >= 0; j--) {
                if (!member.equalsIgnoreCase(target.get(j).asText())) continue;
                if (grant) return false;
                target.remove(j);
                changed = true;
            }
            if (target.isEmpty()) bindings.remove(i);
        }
        if (!grant) return changed;
        if (target == null || target.isEmpty()) target = bindings.addObject().put("role", ROLE).putArray("members");
        target.add(member);
        return true;
    }
}
