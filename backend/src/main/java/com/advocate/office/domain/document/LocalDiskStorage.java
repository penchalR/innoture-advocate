package com.advocate.office.domain.document;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Local-disk profile of {@link DocumentStorage}. Files live under app.storage.local-dir.
 * Downloads are served through a signed, time-limited URL generated with the same
 * secret used for JWTs, so switching to S3 presigned URLs only changes this class.
 */
@Component
public class LocalDiskStorage implements DocumentStorage {

    private static final long URL_TTL_SECONDS = 600;

    private final Path root;
    private final String signingSecret;

    public LocalDiskStorage(@Value("${app.storage.local-dir:./uploads}") String dir,
                             @Value("${app.jwt.secret}") String signingSecret) {
        this.root = Path.of(dir).toAbsolutePath().normalize();
        this.signingSecret = signingSecret;
    }

    @PostConstruct
    void ensureRoot() throws IOException {
        Files.createDirectories(root);
    }

    @Override
    public String put(String fileName, InputStream content) throws IOException {
        String key = UUID.randomUUID() + "-" + sanitize(fileName);
        Path target = root.resolve(key).normalize();
        if (!target.startsWith(root)) {
            throw new IOException("Invalid storage key");
        }
        Files.copy(content, target, StandardCopyOption.REPLACE_EXISTING);
        return key;
    }

    @Override
    public void delete(String storageKey) {
        try {
            deleteStrict(storageKey);
        } catch (IOException ignored) {
            // Best-effort cleanup; durable purge path uses deleteStrict().
        }
    }

    @Override
    public void deleteStrict(String storageKey) throws IOException {
        if (storageKey == null || storageKey.isBlank()) {
            return;
        }
        Path target = root.resolve(storageKey).normalize();
        if (!target.startsWith(root)) {
            throw new IOException("Invalid storage key");
        }
        Files.deleteIfExists(target);
    }

    @Override
    public InputStream open(String storageKey) throws IOException {
        Path target = root.resolve(storageKey).normalize();
        if (!target.startsWith(root)) {
            throw new IOException("Invalid storage key");
        }
        return Files.newInputStream(target);
    }

    @Override
    public String downloadUrl(String documentId, String storageKey) {
        long exp = Instant.now().getEpochSecond() + URL_TTL_SECONDS;
        String sig = sign(documentId, storageKey, exp);
        return String.format("/api/v1/documents/%s/file?exp=%d&sig=%s", documentId, exp, sig);
    }

    public boolean verify(String documentId, String storageKey, long exp, String sig) {
        if (sig == null || exp < Instant.now().getEpochSecond()) {
            return false;
        }
        return MessageDigest.isEqual(sig.getBytes(StandardCharsets.UTF_8),
                sign(documentId, storageKey, exp).getBytes(StandardCharsets.UTF_8));
    }

    private String sign(String documentId, String storageKey, long exp) {
        try {
            // DEF-006: Use proper HMAC-SHA256 instead of raw SHA-256 concatenation.
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(signingSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] tag = mac.doFinal((documentId + "|" + storageKey + "|" + exp).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(tag).substring(0, 32);
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to sign download URL", ex);
        }
    }

    private String sanitize(String fileName) {
        return fileName == null ? "document" : fileName.replaceAll("[^A-Za-z0-9._-]", "_");
    }
}
