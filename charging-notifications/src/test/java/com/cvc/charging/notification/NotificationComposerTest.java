package com.cvc.charging.notification;

import static org.assertj.core.api.Assertions.assertThat;

import com.cvc.charging.event.ChargingEventType;
import com.cvc.charging.event.ChargingSessionEvent;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class NotificationComposerTest {

    private final NotificationComposer composer =
            new NotificationComposer(Clock.fixed(Instant.parse("2026-11-24T19:05:00Z"), ZoneOffset.UTC));

    @Test
    void composesCompletedNotification() {
        ChargingSessionEvent event = new ChargingSessionEvent("EVT-7f3a91", ChargingEventType.SESSION_COMPLETED,
                "CS-2026-1124-00981", "SYNEV1AA1RA900101", "CUST-100231", "STN-SFO-0142", "CCS1",
                Instant.parse("2026-11-24T19:04:31Z"), 61.4, 80.0, null);
        CustomerPreferences prefs = new CustomerPreferences("CUST-100231", "Avery", Set.of(NotificationChannel.PUSH), false);

        List<Notification> notifications = composer.compose(event, prefs);

        assertThat(notifications).hasSize(1);
        assertThat(notifications.get(0).templateId()).isEqualTo("charging.completed.v2");
        assertThat(notifications.get(0).body()).isEqualTo("Hi Avery, charging is complete: 61.4 kWh delivered, battery at 80%.");
    }
}
