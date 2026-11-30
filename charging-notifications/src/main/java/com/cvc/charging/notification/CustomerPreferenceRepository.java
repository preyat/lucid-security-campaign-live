package com.cvc.charging.notification;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Repository;

/** Stand-in for the customer profile service; seeded with synthetic customers. */
@Repository
public class CustomerPreferenceRepository {

    private final Map<String, CustomerPreferences> preferences = Map.of(
            "CUST-100231", new CustomerPreferences("CUST-100231", "Avery", Set.of(NotificationChannel.PUSH), false),
            "CUST-100457", new CustomerPreferences("CUST-100457", "Jordan", Set.of(NotificationChannel.PUSH, NotificationChannel.EMAIL), true),
            "CUST-100902", new CustomerPreferences("CUST-100902", "Sam", Set.of(NotificationChannel.EMAIL), false));

    public Optional<CustomerPreferences> find(String customerId) {
        return Optional.ofNullable(preferences.get(customerId));
    }
}
