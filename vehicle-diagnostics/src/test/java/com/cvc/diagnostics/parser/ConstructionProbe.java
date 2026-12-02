package com.cvc.diagnostics.parser;

import java.util.concurrent.atomic.AtomicInteger;

/** Stand-in for a deserialization gadget: records whether YAML input managed to instantiate it. */
public class ConstructionProbe {

    public static final AtomicInteger INSTANCES = new AtomicInteger();

    public ConstructionProbe() {
        INSTANCES.incrementAndGet();
    }
}
