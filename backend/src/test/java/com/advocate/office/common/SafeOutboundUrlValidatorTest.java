package com.advocate.office.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.InetAddress;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SafeOutboundUrlValidatorTest {

    private static final Set<String> ALLOW = Set.of("api.example.org");

    @Test
    void allowsPublicHttpsOnAllowlistedHostAndRejectsDisallowedOrInsecureTargets() throws Exception {
        InetAddress publicIp = InetAddress.getByName("93.184.216.34");
        var ok = SafeOutboundUrlValidator.validate("https://api.example.org/v1/orders", ALLOW, h -> new InetAddress[]{publicIp});
        assertThat(ok.uri().getHost()).isEqualTo("api.example.org");
        assertThat(ok.addresses()).containsExactly(publicIp);

        assertThatThrownBy(() -> SafeOutboundUrlValidator.validate(
                "https://api.example.org/v1", Set.of(), h -> new InetAddress[]{publicIp}))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SafeOutboundUrlValidator.validate(
                "http://api.example.org/v1", ALLOW, h -> new InetAddress[]{publicIp}))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SafeOutboundUrlValidator.validate(
                "https://evil.example.org/v1", ALLOW, h -> new InetAddress[]{publicIp}))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SafeOutboundUrlValidator.validate(
                "https://api.example.org:8443/v1", ALLOW, h -> new InetAddress[]{publicIp}))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SafeOutboundUrlValidator.validate(
                "https://user:pass@api.example.org/v1", ALLOW, h -> new InetAddress[]{publicIp}))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void blocksLoopbackPrivateLinkLocalMetadataAndIpv6Ula() throws Exception {
        for (String blocked : new String[]{
                "127.0.0.1", "10.0.0.1", "172.16.0.1", "192.168.1.10",
                "169.254.169.254", "0.0.0.0", "100.64.0.1", "::1", "fc00::1", "fe80::1"}) {
            InetAddress addr = InetAddress.getByName(blocked);
            assertThatThrownBy(() -> SafeOutboundUrlValidator.validate(
                    "https://api.example.org/v1", ALLOW, h -> new InetAddress[]{addr}))
                    .as("Expected %s to be blocked", blocked)
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }
}
