package com.cvc.charging.event;

import java.time.Instant;
import javax.validation.constraints.DecimalMax;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;

/** Charging session event as published by the charging network integration (schema v2). */
public record ChargingSessionEvent(
        @NotBlank String eventId,
        @NotNull ChargingEventType eventType,
        @NotBlank String sessionId,
        @NotBlank @Pattern(regexp = "^[A-HJ-NPR-Z0-9]{17}$") String vin,
        @NotBlank String customerId,
        @NotBlank String stationId,
        String connectorType,
        @NotNull Instant occurredAt,
        @DecimalMin("0.0") Double energyDeliveredKwh,
        @DecimalMin("0.0") @DecimalMax("100.0") Double stateOfChargePct,
        String faultCode) {
}
