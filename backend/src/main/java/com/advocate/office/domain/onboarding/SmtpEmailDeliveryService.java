package com.advocate.office.domain.onboarding;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Dependency-free RFC 5321 SMTP email adapter activated only when app.email.smtp.host
 * (env SMTP_HOST) is explicitly configured. Supports SSL (465) and STARTTLS (587) + AUTH LOGIN.
 * Never logs passwords, tokens, or message bodies.
 */
public class SmtpEmailDeliveryService implements EmailDeliveryService {

    private static final Logger log = LoggerFactory.getLogger(SmtpEmailDeliveryService.class);

    private final String host;
    private final int port;
    private final String username;
    private final String password;
    private final String fromAddress;
    private final String publicBaseUrl;
    private final boolean startTls;
    private final boolean ssl;
    private final int timeoutMs;

    public SmtpEmailDeliveryService(
            String host, int port, String username, String password, String fromAddress,
            String publicBaseUrl, boolean startTls, boolean ssl, int timeoutMs) {
        this.host = host;
        this.port = port;
        this.username = username;
        this.password = password;
        this.fromAddress = fromAddress;
        this.publicBaseUrl = publicBaseUrl.replaceAll("/+$", "");
        this.startTls = startTls;
        this.ssl = ssl;
        this.timeoutMs = timeoutMs;
    }

    @Override
    public DeliveryResult sendInvitation(String toEmail, String fullName, String officeName, String role,
                                         String rawToken, String expiresAtIso) {
        String subject = "VakeelDesk invitation to join " + officeName;
        String body = "Hello " + fullName + ",\r\n\r\n"
                + "You have been invited to join " + officeName + " on VakeelDesk with role " + role + ".\r\n"
                + "Accept your invitation at: " + publicBaseUrl + "/accept-invite\r\n"
                + "Invitation token: " + rawToken + "\r\n"
                + "Expires at: " + expiresAtIso + "\r\n\r\n"
                + "If you were not expecting this invitation, you can ignore this message.";
        return send(toEmail, subject, body);
    }

    @Override
    public DeliveryResult sendPasswordReset(String toEmail, String fullName, String rawToken, String expiresAtIso) {
        String subject = "VakeelDesk password reset";
        String body = "Hello " + fullName + ",\r\n\r\n"
                + "A password reset was requested for your VakeelDesk account.\r\n"
                + "Reset token: " + rawToken + "\r\n"
                + "Expires at: " + expiresAtIso + "\r\n\r\n"
                + "If you did not request this, ignore this message.";
        return send(toEmail, subject, body);
    }

    DeliveryResult send(String toEmail, String subject, String body) {
        if (!ssl && !startTls && (!java.util.Set.of("localhost", "127.0.0.1", "::1").contains(host)
                || !username.isBlank() || !password.isBlank())) {
            return new DeliveryResult(DeliveryStatus.NOT_CONFIGURED, "TLS is required for remote SMTP or authenticated SMTP");
        }
        if (!username.isBlank() && password.isBlank()) {
            return new DeliveryResult(DeliveryStatus.NOT_CONFIGURED, "SMTP password is not configured");
        }
        try {
            Socket socket = ssl
                    ? SSLSocketFactory.getDefault().createSocket()
                    : new Socket();
            try (Socket s = socket) {
                s.connect(new InetSocketAddress(host, port), timeoutMs);
                s.setSoTimeout(timeoutMs);
                if (s instanceof SSLSocket tls) configureTls(tls);
                BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                BufferedWriter out = new BufferedWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8));
                expect(in, 220);
                cmd(out, in, "EHLO vakeeldesk.local", 250);
                if (startTls && !ssl) {
                    cmd(out, in, "STARTTLS", 220);
                    SSLSocket tls = (SSLSocket) ((SSLSocketFactory) SSLSocketFactory.getDefault())
                            .createSocket(s, host, port, true);
                    configureTls(tls);
                    in = new BufferedReader(new InputStreamReader(tls.getInputStream(), StandardCharsets.UTF_8));
                    out = new BufferedWriter(new OutputStreamWriter(tls.getOutputStream(), StandardCharsets.UTF_8));
                    cmd(out, in, "EHLO vakeeldesk.local", 250);
                }
                if (username != null && !username.isBlank()) {
                    cmd(out, in, "AUTH LOGIN", 334);
                    cmd(out, in, Base64.getEncoder().encodeToString(username.getBytes(StandardCharsets.UTF_8)), 334);
                    cmd(out, in, Base64.getEncoder().encodeToString(password.getBytes(StandardCharsets.UTF_8)), 235);
                }
                cmd(out, in, "MAIL FROM:<" + sanitizeHeader(fromAddress) + ">", 250);
                cmd(out, in, "RCPT TO:<" + sanitizeHeader(toEmail) + ">", 250);
                cmd(out, in, "DATA", 354);
                out.write("From: " + sanitizeHeader(fromAddress) + "\r\n");
                out.write("To: " + sanitizeHeader(toEmail) + "\r\n");
                out.write("Subject: " + sanitizeHeader(subject) + "\r\n");
                out.write("MIME-Version: 1.0\r\n");
                out.write("Content-Type: text/plain; charset=UTF-8\r\n\r\n");
                out.write(body.replace("\r\n.", "\r\n.."));
                out.write("\r\n.\r\n");
                out.flush();
                expect(in, 250);
                out.write("QUIT\r\n");
                out.flush();
            }
            return new DeliveryResult(DeliveryStatus.SENT, "Accepted by SMTP server");
        } catch (IOException ex) {
            log.warn("SMTP delivery failed: {}", ex.getClass().getSimpleName());
            return new DeliveryResult(DeliveryStatus.FAILED, "SMTP error: " + ex.getClass().getSimpleName());
        }
    }

    private void configureTls(SSLSocket tls) throws IOException {
        tls.setSoTimeout(timeoutMs);
        var parameters = tls.getSSLParameters();
        parameters.setEndpointIdentificationAlgorithm("HTTPS");
        tls.setSSLParameters(parameters);
        tls.startHandshake();
    }

    private static void cmd(BufferedWriter out, BufferedReader in, String line, int expected) throws IOException {
        out.write(line);
        out.write("\r\n");
        out.flush();
        expect(in, expected);
    }

    private static void expect(BufferedReader in, int expected) throws IOException {
        String last = null;
        String line;
        while ((line = in.readLine()) != null) {
            last = line;
            if (line.length() < 4 || line.charAt(3) != '-') {
                break;
            }
        }
        if (last == null || !last.startsWith(String.valueOf(expected))) {
            throw new IOException("Unexpected SMTP response (expected " + expected + ")");
        }
    }

    private static String sanitizeHeader(String v) {
        return v == null ? "" : v.replaceAll("[\\r\\n]", " ").trim();
    }
}
