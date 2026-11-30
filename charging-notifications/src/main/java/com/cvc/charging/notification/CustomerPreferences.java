package com.cvc.charging.notification;

import java.util.Set;

public record CustomerPreferences(String customerId, String firstName, Set<NotificationChannel> channels, boolean startNotifications) {
}
