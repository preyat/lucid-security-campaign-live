package com.cvc.diagnostics.web;

import com.cvc.diagnostics.model.DiagnosticReport;
import com.cvc.diagnostics.model.VehicleHealth;
import com.cvc.diagnostics.service.DiagnosticService;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class DiagnosticController {

    private final DiagnosticService service;

    public DiagnosticController(DiagnosticService service) {
        this.service = service;
    }

    @PostMapping(path = "/diagnostics/reports", consumes = {"application/x-yaml", "text/yaml"})
    public ResponseEntity<Map<String, String>> ingest(@RequestBody String body) {
        DiagnosticReport report = service.ingest(body);
        return ResponseEntity
                .created(URI.create("/api/v1/vehicles/" + report.getVin() + "/diagnostics"))
                .body(Map.of("reportId", report.getReportId(), "vin", report.getVin()));
    }

    @GetMapping("/vehicles/{vin}/diagnostics")
    public List<DiagnosticReport> reports(@PathVariable String vin) {
        return service.reportsFor(vin);
    }

    @GetMapping("/vehicles/{vin}/health")
    public ResponseEntity<VehicleHealth> health(@PathVariable String vin) {
        return ResponseEntity.of(service.healthFor(vin));
    }

    @PostMapping("/vehicles/{vin}/diagnostics/export")
    public Map<String, String> export(@PathVariable String vin) throws IOException {
        return Map.of("name", service.exportLatest(vin));
    }
}
