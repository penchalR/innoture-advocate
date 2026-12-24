package com.advocate.office.common;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * SSRF guard for any future approved outbound HTTP connector (spec section 17, ERR-054).
 * Enforces HTTPS, explicit host allowlist, port 443, and blocks loopback, private,
 * link-local (including cloud metadata 169.254.169.254), multicast, and ULA addresses.
 */
public final class SafeOutboundUrlValidator {

    public record ValidatedTarget(URI uri, List<InetAddress> addresses) {}

    @FunctionalInterface
    public interface HostResolver {
        InetAddress[] resolve(String host) throws UnknownHostException;
    }

    private SafeOutboundUrlValidator() {}

    public static ValidatedTarget validate(String rawUrl, Set<String> allowedHosts) {
        return validate(rawUrl, allowedHosts, InetAddress::getAllByName);
    }

    public static ValidatedTarget validate(String rawUrl, Set<String> allowedHosts, HostResolver resolver) {
        if (allowedHosts == null || allowedHosts.isEmpty()) {
            throw new IllegalArgumentException("Outbound host allowlist is empty");
        }
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new IllegalArgumentException("URL is required");
        }
        URI uri;
        try {
            uri = URI.create(rawUrl.trim());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("URL is malformed");
        }
        if (!"https".equalsIgnoreCase(uri.getScheme())) {
            throw new IllegalArgumentException("Only https URLs are permitted");
        }
        if (uri.getUserInfo() != null) {
            throw new IllegalArgumentException("Embedded credentials in URL are not permitted");
        }
        int port = uri.getPort();
        if (port != -1 && port != 443) {
            throw new IllegalArgumentException("Only standard HTTPS port 443 is permitted");
        }
        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new IllegalArgumentException("URL host is required");
        }
        String canonicalHost = host.toLowerCase(Locale.ROOT);
        Set<String> normalizedAllow = allowedHosts.stream()
                .map(h -> h.trim().toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
        if (!normalizedAllow.contains(canonicalHost)) {
            throw new IllegalArgumentException("Host is not in the approved allowlist");
        }
        InetAddress[] resolved;
        try {
            resolved = resolver.resolve(canonicalHost);
        } catch (UnknownHostException ex) {
            throw new IllegalArgumentException("Host could not be resolved");
        }
        if (resolved == null || resolved.length == 0) {
            throw new IllegalArgumentException("Host resolved to no addresses");
        }
        for (InetAddress addr : resolved) {
            if (isBlockedAddress(addr)) {
                throw new IllegalArgumentException("Resolved destination address is blocked");
            }
        }
        return new ValidatedTarget(uri, List.of(resolved));
    }

    static boolean isBlockedAddress(InetAddress addr) {
        if (addr.isAnyLocalAddress()
                || addr.isLoopbackAddress()
                || addr.isLinkLocalAddress()
                || addr.isSiteLocalAddress()
                || addr.isMulticastAddress()) {
            return true;
        }
        byte[] raw = addr.getAddress();
        if (raw.length == 4) {
            int first = raw[0] & 0xFF;
            int second = raw[1] & 0xFF;
            // Carrier-grade NAT 100.64.0.0/10
            if (first == 100 && second >= 64 && second <= 127) {
                return true;
            }
        } else if (raw.length == 16) {
            // IPv6 Unique Local Address fc00::/7
            int first = raw[0] & 0xFF;
            if ((first & 0xFE) == 0xFC) {
                return true;
            }
        }
        return false;
    }
}
