package com.cvc.charging.notification;

import com.cvc.charging.event.ChargingSessionEvent;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class NotificationComposer {

    private final Clock clock;

    public NotificationComposer(Clock clock) {
        this.clock = clock;
    }

    public List<Notification> compose(ChargingSessionEvent event, CustomerPreferences prefs) {
        Template template = switch (event.eventType()) {
            case SESSION_STARTED -> prefs.startNotifications()
                    ? new Template("charging.started.v1", "Charging started",
                            "Hi %s, your vehicle has started charging at station %s.".formatted(prefs.firstName(), event.stationId()))
                    : null;
            case SESSION_COMPLETED -> new Template("charging.completed.v2", "Charging complete",
                    String.format(Locale.ROOT, "Hi %s, charging is complete: %.1f kWh delivered, battery at %.0f%%.",
                            prefs.firstName(), nullToZero(event.energyDeliveredKwh()), nullToZero(event.stateOfChargePct())));
            case SESSION_INTERRUPTED -> new Template("charging.interrupted.v1", "Charging interrupted",
                    String.format(Locale.ROOT, "Hi %s, charging stopped early at %.0f%%. Check the station or your vehicle.",
                            prefs.firstName(), nullToZero(event.stateOfChargePct())));
            case SESSION_FAULTED -> new Template("charging.faulted.v1", "Charging fault",
                    "Hi %s, the station reported a fault (%s). No further energy will be delivered for this session."
                            .formatted(prefs.firstName(), event.faultCode() == null ? "unknown" : event.faultCode()));
        };
        if (template == null) {
            return List.of();
        }
        List<Notification> notifications = new ArrayList<>();
        for (NotificationChannel channel : prefs.channels()) {
            notifications.add(new Notification(UUID.randomUUID().toString(), prefs.customerId(), event.sessionId(),
                    channel, template.id(), template.title(), template.body(), clock.instant()));
        }
        return notifications;
    }

    private static double nullToZero(Double value) {
        return value == null ? 0.0 : value;
    }

    private record Template(String id, String title, String body) {
    }
}
