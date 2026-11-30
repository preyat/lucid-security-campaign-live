package com.cvc.diagnostics.service;

import com.cvc.diagnostics.config.DiagnosticsProperties;
import com.cvc.diagnostics.model.DiagnosticReport;
import com.cvc.diagnostics.model.DiagnosticTroubleCode;
import com.cvc.diagnostics.model.Severity;
import com.cvc.diagnostics.model.VehicleHealth;
import com.cvc.diagnostics.model.VehicleHealth.HealthStatus;
import com.cvc.diagnostics.parser.DiagnosticReportParser;
import com.cvc.diagnostics.parser.InvalidReportException;
import com.cvc.diagnostics.vin.VinValidator;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class DiagnosticService {

    private final DiagnosticReportParser parser;
    private final DiagnosticsProperties properties;
    private final Map<String, List<DiagnosticReport>> reportsByVin = new ConcurrentHashMap<>();

    public DiagnosticService(DiagnosticReportParser parser, DiagnosticsProperties properties) {
        this.parser = parser;
        this.properties = properties;
    }

    public DiagnosticReport ingest(String yaml) {
        DiagnosticReport report = parser.parse(yaml);
        if (!VinValidator.isValid(report.getVin())) {
            throw new InvalidReportException("Invalid VIN: " + report.getVin());
        }
        if (report.getReportId() == null || report.getReportId().isBlank()) {
            throw new InvalidReportException("reportId is required");
        }
        reportsByVin.computeIfAbsent(report.getVin(), k -> new ArrayList<>()).add(report);
        return report;
    }

    public List<DiagnosticReport> reportsFor(String vin) {
        return reportsByVin.getOrDefault(vin, List.of()).stream()
                .sorted(Comparator.comparing(DiagnosticReport::getCapturedAt).reversed())
                .toList();
    }

    public Optional<VehicleHealth> healthFor(String vin) {
        List<DiagnosticReport> reports = reportsFor(vin);
        if (reports.isEmpty()) {
            return Optional.empty();
        }
        DiagnosticReport latest = reports.get(0);
        List<String> critical = latest.getTroubleCodes().stream()
                .filter(dtc -> dtc.getSeverity() == Severity.CRITICAL)
                .map(DiagnosticTroubleCode::getCode)
                .toList();
        double soh = latest.getBattery() == null ? 100.0 : latest.getBattery().getStateOfHealthPct();

        HealthStatus status;
        if (!critical.isEmpty()) {
            status = HealthStatus.SERVICE_REQUIRED;
        } else if (soh < properties.getBatterySohDegradedThresholdPct()) {
            status = HealthStatus.BATTERY_DEGRADED;
        } else if (!latest.getTroubleCodes().isEmpty()) {
            status = HealthStatus.ATTENTION;
        } else {
            status = HealthStatus.OK;
        }
        return Optional.of(new VehicleHealth(vin, status, latest.getReportId(), latest.getCapturedAt(), soh, critical));
    }

    /** Writes the latest report for a vehicle to the export directory and returns the file name. */
    public String exportLatest(String vin) throws IOException {
        DiagnosticReport latest = reportsFor(vin).stream().findFirst()
                .orElseThrow(() -> new InvalidReportException("No reports for VIN " + vin));
        Path dir = Path.of(properties.getReportDir());
        Files.createDirectories(dir);
        String fileName = vin + "-" + latest.getReportId() + ".yaml";
        Files.writeString(dir.resolve(fileName), parser.toYaml(latest), StandardCharsets.UTF_8);
        return fileName;
    }
}
