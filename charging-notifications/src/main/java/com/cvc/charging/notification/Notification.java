package com.cvc.charging.notification;

import java.time.Instant;

public record Notification(
        String notificationId,
        String customerId,
        String sessionId,
        NotificationChannel channel,
        String templateId,
        String title,
        String body,
        Instant createdAt) {
}
