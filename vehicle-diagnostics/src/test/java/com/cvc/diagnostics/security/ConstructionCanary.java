package com.cvc.diagnostics.security;

import java.util.concurrent.atomic.AtomicInteger;

/** Test-only class that records whether a YAML document managed to instantiate it. */
public class ConstructionCanary {

    public static final AtomicInteger INSTANCES = new AtomicInteger();

    public ConstructionCanary() {
        INSTANCES.incrementAndGet();
    }

    public ConstructionCanary(String ignored) {
        this();
    }
}
