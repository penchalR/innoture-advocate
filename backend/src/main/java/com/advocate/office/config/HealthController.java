package com.advocate.office.config;

import com.advocate.office.domain.document.ClamAvMalwareScanner;
import com.advocate.office.domain.document.MalwareScanner;
import com.advocate.office.domain.workspace.LibreOfficePdfRenderer;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Liveness and readiness probes decoupled from optional AI or external source outages (ERR-099).
 * Never exposes connection strings, credentials, or internal errors.
 */
@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    private final JdbcTemplate jdbc;
    private final MalwareScanner malwareScanner;
    private final LibreOfficePdfRenderer pdfRenderer;

    @Autowired
    public HealthController(JdbcTemplate jdbc, MalwareScanner malwareScanner,
                            LibreOfficePdfRenderer pdfRenderer) {
        this.jdbc = jdbc;
        this.malwareScanner = malwareScanner;
        this.pdfRenderer = pdfRenderer;
    }

    @GetMapping("/live")
    public Map<String, String> live() {
        return Map.of("status", "UP");
    }

    @GetMapping("/ready")
    public ResponseEntity<Map<String, String>> ready() {
        String scannerStatus = "UNCONFIGURED";
        if (malwareScanner instanceof ClamAvMalwareScanner clamav) {
            scannerStatus = clamav.ping() ? "UP" : "DOWN";
        } else if (malwareScanner != null
                && malwareScanner.getClass().getSimpleName().contains("Test")) {
            scannerStatus = "TEST_ONLY";
        }
        String pdfStatus = (pdfRenderer != null && pdfRenderer.isAvailable()) ? "UP" : "LATIN_ONLY";
        try {
            Integer ok = jdbc.queryForObject("SELECT 1", Integer.class);
            if (ok != null && ok == 1) {
                return ResponseEntity.ok(Map.of(
                        "status", "READY",
                        "database", "UP",
                        "malwareScanner", scannerStatus,
                        "indicPdfRenderer", pdfStatus));
            }
        } catch (RuntimeException ignored) {
            // Do not leak database details on probe failure.
        }
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "status", "NOT_READY",
                        "database", "DOWN",
                        "malwareScanner", scannerStatus,
                        "indicPdfRenderer", pdfStatus));
    }
}
