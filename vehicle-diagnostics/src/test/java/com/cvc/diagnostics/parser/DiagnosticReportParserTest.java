package com.cvc.diagnostics.parser;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cvc.diagnostics.TestReports;
import com.cvc.diagnostics.model.DiagnosticReport;
import com.cvc.diagnostics.model.DiagnosticTroubleCode;
import com.cvc.diagnostics.model.Severity;
import org.junit.jupiter.api.Test;

class DiagnosticReportParserTest {

    private final DiagnosticReportParser parser = new DiagnosticReportParser();

    @Test
    void parsesReportHeaderFields() {
        DiagnosticReport report = parser.parse(TestReports.load("air-touring-critical.yaml"));

        assertThat(report.getReportId()).isEqualTo("DR-2026-11-000184");
        assertThat(report.getVin()).isEqualTo("SYNEV1AA1RA900101");
        assertThat(report.getCapturedAt()).isEqualTo("2026-11-21T08:14:52Z");
        assertThat(report.getOdometerKm()).isEqualTo(41287L);
        assertThat(report.getSoftwareVersion()).isEqualTo("2.6.4");
    }

    @Test
    void parsesBatteryHealth() {
        DiagnosticReport report = parser.parse(TestReports.load("air-touring-critical.yaml"));

        assertThat(report.getBattery().getStateOfChargePct()).isEqualTo(63.5);
        assertThat(report.getBattery().getStateOfHealthPct()).isEqualTo(94.2);
        assertThat(report.getBattery().getPackVoltage()).isEqualTo(884.1);
        assertThat(report.getBattery().getCellTempMaxC()).isEqualTo(31.8);
        assertThat(report.getBattery().getCellTempMinC()).isEqualTo(27.4);
    }

    @Test
    void parsesTroubleCodesAsTypedList() {
        DiagnosticReport report = parser.parse(TestReports.load("air-touring-critical.yaml"));

        assertThat(report.getTroubleCodes()).hasSize(2);
        DiagnosticTroubleCode first = report.getTroubleCodes().get(0);
        assertThat(first).isInstanceOf(DiagnosticTroubleCode.class);
        assertThat(first.getCode()).isEqualTo("P0AA6");
        assertThat(first.getEcu()).isEqualTo("BMS");
        assertThat(first.getSeverity()).isEqualTo(Severity.CRITICAL);
        assertThat(report.getTroubleCodes().get(1).getSeverity()).isEqualTo(Severity.WARNING);
    }

    @Test
    void parsesEmptyTroubleCodeList() {
        DiagnosticReport report = parser.parse(TestReports.load("healthy.yaml"));

        assertThat(report.getTroubleCodes()).isEmpty();
    }

    @Test
    void roundTripsThroughYaml() {
        DiagnosticReport original = parser.parse(TestReports.load("air-touring-critical.yaml"));

        String yaml = parser.toYaml(original);
        DiagnosticReport reparsed = parser.parse(yaml);

        assertThat(yaml).doesNotContain("!!com.cvc");
        assertThat(reparsed).usingRecursiveComparison().isEqualTo(original);
    }

    @Test
    void rejectsEmptyDocument() {
        assertThatThrownBy(() -> parser.parse(""))
                .isInstanceOf(InvalidReportException.class);
    }
}
