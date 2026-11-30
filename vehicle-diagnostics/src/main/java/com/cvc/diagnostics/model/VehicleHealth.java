package com.cvc.diagnostics.model;

import java.util.List;

public record VehicleHealth(
        String vin,
        HealthStatus status,
        String lastReportId,
        String lastCapturedAt,
        double batteryStateOfHealthPct,
        List<String> activeCriticalCodes) {

    public enum HealthStatus {
        OK,
        ATTENTION,
        BATTERY_DEGRADED,
        SERVICE_REQUIRED
    }
}
