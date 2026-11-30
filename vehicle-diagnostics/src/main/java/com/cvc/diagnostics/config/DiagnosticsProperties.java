package com.cvc.diagnostics.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "diagnostics")
public class DiagnosticsProperties {

    /** Directory where exported diagnostic reports are written and served from. */
    private String reportDir = "/var/lib/vehicle-diagnostics/reports";

    /** Battery state-of-health percentage below which a vehicle is flagged as degraded. */
    private double batterySohDegradedThresholdPct = 80.0;

    public String getReportDir() {
        return reportDir;
    }

    public void setReportDir(String reportDir) {
        this.reportDir = reportDir;
    }

    public double getBatterySohDegradedThresholdPct() {
        return batterySohDegradedThresholdPct;
    }

    public void setBatterySohDegradedThresholdPct(double batterySohDegradedThresholdPct) {
        this.batterySohDegradedThresholdPct = batterySohDegradedThresholdPct;
    }
}
