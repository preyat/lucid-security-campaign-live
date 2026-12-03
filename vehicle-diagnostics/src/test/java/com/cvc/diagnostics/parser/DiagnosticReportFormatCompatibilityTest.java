package com.cvc.diagnostics.parser;

import static org.assertj.core.api.Assertions.assertThat;

import com.cvc.diagnostics.TestReports;
import com.cvc.diagnostics.model.DiagnosticReport;
import com.cvc.diagnostics.model.Severity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The report format (input and export output) must stay byte-for-byte what SnakeYAML 1.33 produced. */
class DiagnosticReportFormatCompatibilityTest {

    private final DiagnosticReportParser parser = new DiagnosticReportParser();

    @ParameterizedTest
    @ValueSource(strings = {"air-touring-critical", "battery-degraded", "healthy"})
    void exportYamlMatchesBaselineOutput(String name) {
        DiagnosticReport report = parser.parse(TestReports.load(name + ".yaml"));

        assertThat(parser.toYaml(report)).isEqualTo(TestReports.loadResource("/exports/" + name + ".yaml"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"air-touring-critical", "battery-degraded", "healthy"})
    void baselineExportsParseBackToTheSameReport(String name) {
        DiagnosticReport original = parser.parse(TestReports.load(name + ".yaml"));
        DiagnosticReport exported = parser.parse(TestReports.loadResource("/exports/" + name + ".yaml"));

        assertThat(exported).usingRecursiveComparison().isEqualTo(original);
    }

    @Test
    void acceptsStandardYamlTags() {
        DiagnosticReport report = parser.parse("reportId: !!str DR-2026-11-000300\n"
                + "vin: SYNEV1AA1RA900101\n"
                + "capturedAt: !!str 2026-11-21T08:14:52Z\n"
                + "odometerKm: !!int 41287\n"
                + "softwareVersion: !!str 2.6\n"
                + "battery:\n  stateOfHealthPct: !!float 94\n"
                + "troubleCodes:\n  - code: P0AA6\n    severity: CRITICAL\n");

        assertThat(report.getReportId()).isEqualTo("DR-2026-11-000300");
        assertThat(report.getCapturedAt()).isEqualTo("2026-11-21T08:14:52Z");
        assertThat(report.getOdometerKm()).isEqualTo(41287L);
        assertThat(report.getSoftwareVersion()).isEqualTo("2.6");
        assertThat(report.getBattery().getStateOfHealthPct()).isEqualTo(94.0);
        assertThat(report.getTroubleCodes().get(0).getSeverity()).isEqualTo(Severity.CRITICAL);
    }

    @Test
    void acceptsAnchorsAndAliasesWithinTheReport() {
        DiagnosticReport report = parser.parse("reportId: DR-2026-11-000301\n"
                + "vin: SYNEV1AA1RA900101\n"
                + "capturedAt: &ts \"2026-11-21T08:14:52Z\"\n"
                + "softwareVersion: *ts\n");

        assertThat(report.getSoftwareVersion()).isEqualTo("2026-11-21T08:14:52Z");
    }
}
