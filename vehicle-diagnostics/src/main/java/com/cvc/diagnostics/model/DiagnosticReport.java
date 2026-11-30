package com.cvc.diagnostics.model;

import java.util.ArrayList;
import java.util.List;

/** A diagnostic snapshot uploaded by the vehicle telematics gateway. */
public class DiagnosticReport {

    private String reportId;
    private String vin;
    private String capturedAt;
    private long odometerKm;
    private String softwareVersion;
    private BatteryHealth battery;
    private List<DiagnosticTroubleCode> troubleCodes = new ArrayList<>();

    public String getReportId() {
        return reportId;
    }

    public void setReportId(String reportId) {
        this.reportId = reportId;
    }

    public String getVin() {
        return vin;
    }

    public void setVin(String vin) {
        this.vin = vin;
    }

    public String getCapturedAt() {
        return capturedAt;
    }

    public void setCapturedAt(String capturedAt) {
        this.capturedAt = capturedAt;
    }

    public long getOdometerKm() {
        return odometerKm;
    }

    public void setOdometerKm(long odometerKm) {
        this.odometerKm = odometerKm;
    }

    public String getSoftwareVersion() {
        return softwareVersion;
    }

    public void setSoftwareVersion(String softwareVersion) {
        this.softwareVersion = softwareVersion;
    }

    public BatteryHealth getBattery() {
        return battery;
    }

    public void setBattery(BatteryHealth battery) {
        this.battery = battery;
    }

    public List<DiagnosticTroubleCode> getTroubleCodes() {
        return troubleCodes;
    }

    public void setTroubleCodes(List<DiagnosticTroubleCode> troubleCodes) {
        this.troubleCodes = troubleCodes;
    }
}
