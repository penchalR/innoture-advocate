package com.advocate.office.domain.workspace;

import com.advocate.office.common.ApiException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Isolated, resource-bounded LibreOffice headless DOCX->PDF renderer (Phase 7 / DEF-020).
 * Supports complex Indic shaping (Telugu, Hindi, Tamil, Kannada, Malayalam) when LibreOffice
 * and SIL OFL Noto fonts are installed in the host/container image.
 * Security controls:
 * - Zero shell execution (ProcessBuilder argv list only).
 * - Isolated per-request temp directory + dedicated UserInstallation profile.
 * - Concurrency Semaphore + execution timeout + max output byte limit + guaranteed cleanup.
 */
@Service
public class LibreOfficePdfRenderer {

    private static final Logger log = LoggerFactory.getLogger(LibreOfficePdfRenderer.class);
    static final long MAX_PDF_BYTES = 20L * 1024 * 1024;

    private final String configuredBinary;
    private final long timeoutSeconds;
    private final Semaphore permits;

    public LibreOfficePdfRenderer(
            @Value("${app.pdf.libreoffice.binary:}") String configuredBinary,
            @Value("${app.pdf.libreoffice.timeout-seconds:30}") long timeoutSeconds,
            @Value("${app.pdf.libreoffice.max-concurrent:2}") int maxConcurrent) {
        this.configuredBinary = configuredBinary == null ? "" : configuredBinary.trim();
        this.timeoutSeconds = Math.max(5, Math.min(timeoutSeconds, 120));
        this.permits = new Semaphore(Math.max(1, Math.min(maxConcurrent, 8)), true);
    }

    public String resolveBinary() {
        if (!configuredBinary.isEmpty()) {
            Path p = Path.of(configuredBinary);
            return Files.isExecutable(p) ? p.toAbsolutePath().toString() : null;
        }
        for (String candidate : List.of("/usr/bin/soffice", "/usr/bin/libreoffice",
                "/Applications/LibreOffice.app/Contents/MacOS/soffice",
                "/opt/homebrew/bin/soffice", "/opt/homebrew/bin/libreoffice")) {
            Path p = Path.of(candidate);
            if (Files.isExecutable(p)) {
                return p.toString();
            }
        }
        String pathEnv = System.getenv("PATH");
        if (pathEnv != null) {
            for (String dir : pathEnv.split(java.io.File.pathSeparator)) {
                for (String name : List.of("soffice", "libreoffice")) {
                    Path p = Path.of(dir, name);
                    if (Files.isExecutable(p)) {
                        return p.toString();
                    }
                }
            }
        }
        return null;
    }

    public boolean isAvailable() {
        return resolveBinary() != null;
    }

    public byte[] convertDocxToPdf(byte[] docxBytes) {
        String binary = resolveBinary();
        if (binary == null) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "indic_pdf_renderer_unavailable",
                    "Multilingual PDF rendering requires LibreOffice + Noto fonts in the runtime image "
                            + "(tracked under DEF-020). Please download .docx, .md, or .txt.");
        }
        if (docxBytes == null || docxBytes.length == 0 || docxBytes.length > MAX_PDF_BYTES) {
            throw ApiException.badRequest("Invalid DOCX payload for PDF conversion");
        }
        boolean acquired = false;
        Path workDir = null;
        Process process = null;
        try {
            acquired = permits.tryAcquire(5, TimeUnit.SECONDS);
            if (!acquired) {
                throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "pdf_renderer_busy",
                        "PDF renderer is busy. Please retry shortly.");
            }
            workDir = Files.createTempDirectory("vakeeldesk-pdf-");
            Path profileDir = Files.createDirectories(workDir.resolve("profile"));
            Path inFile = workDir.resolve("document.docx");
            Path outFile = workDir.resolve("document.pdf");
            Files.write(inFile, docxBytes);

            List<String> cmd = List.of(
                    binary,
                    "--headless",
                    "--norestore",
                    "--nolockcheck",
                    "-env:UserInstallation=" + profileDir.toUri(),
                    "--convert-to", "pdf",
                    "--outdir", workDir.toAbsolutePath().toString(),
                    inFile.toAbsolutePath().toString()
            );
            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.directory(workDir.toFile());
            pb.redirectErrorStream(true);
            pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);
            process = pb.start();
            boolean finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new ApiException(HttpStatus.GATEWAY_TIMEOUT, "pdf_render_timeout",
                        "PDF rendering timed out after " + timeoutSeconds + "s");
            }
            if (process.exitValue() != 0 || !Files.isRegularFile(outFile)) {
                log.warn("LibreOffice conversion failed with exit={}", process.exitValue());
                throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "pdf_render_failed",
                        "PDF conversion failed");
            }
            long size = Files.size(outFile);
            if (size == 0 || size > MAX_PDF_BYTES) {
                throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "pdf_render_invalid_size",
                        "Rendered PDF size is outside allowed bounds");
            }
            return Files.readAllBytes(outFile);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            if (process != null) process.destroyForcibly();
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "pdf_render_interrupted",
                    "PDF rendering was interrupted");
        } catch (IOException ex) {
            log.warn("LibreOffice IO failure: {}", ex.getClass().getSimpleName());
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "pdf_render_io_error",
                    "PDF rendering failed due to temporary storage error");
        } finally {
            if (workDir != null) {
                deleteRecursively(workDir);
            }
            if (acquired) {
                permits.release();
            }
        }
    }

    private static void deleteRecursively(Path dir) {
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) {
                    // best effort cleanup
                }
            });
        } catch (IOException ignored) {
            // best effort cleanup
        }
    }
}
