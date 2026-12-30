package com.advocate.office.domain.onboarding;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class EmailDeliveryConfigurationTest {
    @Test void absentTransportIsReportedHonestly() {
        var env = new MockEnvironment();
        env.setActiveProfiles("gcp");
        assertThat(new EmailDeliveryConfiguration().emailDeliveryService(env)
                .sendInvitation("fiction@example.test", "Fiction", "Test Office", "ADMIN", "fake-token", "tomorrow")
                .status()).isEqualTo(EmailDeliveryService.DeliveryStatus.NOT_CONFIGURED);
    }

    @Test void documentedSmtpVariablesSendThroughLocalCaptureTransport() throws Exception {
        try (var capture = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            capture.setSoTimeout(5000);
            var message = CompletableFuture.supplyAsync(() -> {
                try (var socket = capture.accept();
                     var in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                     var out = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8)) {
                    socket.setSoTimeout(5000);
                    out.println("220 fictional SMTP");
                    assertThat(in.readLine()).startsWith("EHLO ");
                    out.println("250 OK");
                    assertThat(in.readLine()).isEqualTo("MAIL FROM:<sender@example.test>");
                    out.println("250 OK");
                    assertThat(in.readLine()).isEqualTo("RCPT TO:<recipient@example.test>");
                    out.println("250 OK");
                    assertThat(in.readLine()).isEqualTo("DATA");
                    out.println("354 end with dot");
                    var body = new StringBuilder();
                    String line;
                    while ((line = in.readLine()) != null && !line.equals(".")) body.append(line).append('\n');
                    out.println("250 accepted");
                    return body.toString();
                } catch (Exception e) { throw new IllegalStateException(e); }
            });
            var env = new MockEnvironment().withProperty("SMTP_HOST", "127.0.0.1")
                    .withProperty("SMTP_PORT", Integer.toString(capture.getLocalPort()))
                    .withProperty("SMTP_STARTTLS", "false")
                    .withProperty("APP_EMAIL_FROM", "sender@example.test")
                    .withProperty("APP_PUBLIC_BASE_URL", "http://localhost:8081");
            var result = new EmailDeliveryConfiguration().emailDeliveryService(env)
                    .sendInvitation("recipient@example.test", "Fiction", "Test Office", "ADMIN", "fixture-token", "tomorrow");
            assertThat(result.status()).isEqualTo(EmailDeliveryService.DeliveryStatus.SENT);
            assertThat(message.get(5, TimeUnit.SECONDS)).contains("http://localhost:8081/accept-invite", "fixture-token", "Test Office");
        }
    }

    @Test void productionRejectsMissingPublicHttpsUrl() {
        var env = new MockEnvironment().withProperty("SMTP_HOST", "mail.example.test");
        env.setActiveProfiles("gcp");
        var result = new EmailDeliveryConfiguration().emailDeliveryService(env)
                .sendInvitation("fiction@example.test", "Fiction", "Test Office", "ADMIN", "fake", "tomorrow");
        assertThat(result.status()).isEqualTo(EmailDeliveryService.DeliveryStatus.NOT_CONFIGURED);
        assertThat(result.detail()).contains("APP_PUBLIC_BASE_URL");
    }
}
