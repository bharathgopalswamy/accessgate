package io.github.bharathgopalswamy.accessgate.web;

import io.github.bharathgopalswamy.accessgate.service.ExpiryService;
import io.github.bharathgopalswamy.accessgate.service.ReportService;
import io.github.bharathgopalswamy.accessgate.service.Views.AuditView;
import io.github.bharathgopalswamy.accessgate.service.Views.SodViolationView;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Auditor-only: audit trail, reports and the on-demand expiry run. */
@RestController
@RequestMapping("/api")
@PreAuthorize("hasRole('AUDITOR')")
public class AuditController {

    private static final MediaType CSV = new MediaType("text", "csv");

    private final ReportService reports;
    private final ExpiryService expiry;

    public AuditController(ReportService reports, ExpiryService expiry) {
        this.reports = reports;
        this.expiry = expiry;
    }

    @GetMapping("/audit")
    public List<AuditView> recent() {
        return reports.recentAudit();
    }

    @GetMapping("/audit/{entityType}/{entityId}")
    public List<AuditView> forRecord(@PathVariable String entityType, @PathVariable Long entityId) {
        return reports.auditFor(entityType.toUpperCase(), entityId);
    }

    @GetMapping("/reports/sod-violations")
    public List<SodViolationView> sodViolations() {
        return reports.sodViolations();
    }

    @GetMapping("/reports/active-access.csv")
    public ResponseEntity<String> activeAccess() {
        return csv("active-access.csv", reports.activeAccessCsv());
    }

    @GetMapping("/reports/audit.csv")
    public ResponseEntity<String> auditCsv() {
        return csv("audit-trail.csv", reports.auditCsv());
    }

    @PostMapping("/admin/expire-now")
    public Map<String, Integer> expireNow() {
        return Map.of("expired", expiry.expireDue());
    }

    private static ResponseEntity<String> csv(String filename, String body) {
        return ResponseEntity.ok()
                .contentType(CSV)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(body);
    }
}
