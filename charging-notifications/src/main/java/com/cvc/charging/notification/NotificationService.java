package com.cvc.charging.notification;

import com.cvc.charging.event.ChargingSessionEvent;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private final CustomerPreferenceRepository preferences;
    private final NotificationComposer composer;
    private final Set<String> processedEventIds = ConcurrentHashMap.newKeySet();
    private final Map<String, List<Notification>> outbox = new ConcurrentHashMap<>();

    public NotificationService(CustomerPreferenceRepository preferences, NotificationComposer composer) {
        this.preferences = preferences;
        this.composer = composer;
    }

    /** Idempotent on eventId: redelivered events produce no additional notifications. */
    public List<Notification> handle(ChargingSessionEvent event) {
        if (!processedEventIds.add(event.eventId())) {
            return List.of();
        }
        List<Notification> created = preferences.find(event.customerId())
                .map(prefs -> composer.compose(event, prefs))
                .orElse(List.of());
        outbox.computeIfAbsent(event.customerId(), k -> new CopyOnWriteArrayList<>()).addAll(created);
        return created;
    }

    public List<Notification> notificationsFor(String customerId) {
        return outbox.getOrDefault(customerId, List.of());
    }

    @Configuration
    static class ClockConfig {
        @Bean
        Clock clock() {
            return Clock.systemUTC();
        }
    }
}
