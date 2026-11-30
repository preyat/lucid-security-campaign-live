package com.cvc.charging.web;

import com.cvc.charging.event.ChargingSessionEvent;
import com.cvc.charging.notification.Notification;
import com.cvc.charging.notification.NotificationService;
import java.util.List;
import java.util.Map;
import javax.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class ChargingEventController {

    private final NotificationService service;

    public ChargingEventController(NotificationService service) {
        this.service = service;
    }

    @PostMapping("/charging-events")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Map<String, Object> receive(@Valid @RequestBody ChargingSessionEvent event) {
        List<Notification> created = service.handle(event);
        return Map.of("eventId", event.eventId(), "notificationsCreated", created.size());
    }

    @GetMapping("/customers/{customerId}/notifications")
    public List<Notification> notifications(@PathVariable String customerId) {
        return service.notificationsFor(customerId);
    }
}
