package com.cvc.diagnostics.parser;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.cvc.diagnostics.security.CallbackServer;
import com.cvc.diagnostics.security.ConstructionCanary;
import com.cvc.diagnostics.security.UnsafeYamlPayloads;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** SEC-101 / CVE-2022-1471: report YAML must not be able to name Java classes to construct. */
class DiagnosticReportParserSecurityTest {

    private final DiagnosticReportParser parser = new DiagnosticReportParser();

    @BeforeEach
    void resetCanary() {
        ConstructionCanary.INSTANCES.set(0);
    }

    static Stream<String> canaryPayloads() {
        return Stream.of(
                UnsafeYamlPayloads.canaryInSoftwareVersion(),
                UnsafeYamlPayloads.canaryInTroubleCode(),
                UnsafeYamlPayloads.canaryInBattery(),
                UnsafeYamlPayloads.canaryAsRoot());
    }

    @ParameterizedTest
    @MethodSource("canaryPayloads")
    void rejectsGlobalTagsWithoutConstructingTheNamedClass(String yaml) {
        Throwable thrown = catchThrowable(() -> parser.parse(yaml));

        assertThat(ConstructionCanary.INSTANCES).as("instances built from the YAML tag").hasValue(0);
        assertThat(thrown).isInstanceOf(InvalidReportException.class);
    }

    @Test
    void rejectsJavaNetUrlTagOnNestedField() {
        Throwable thrown = catchThrowable(() -> parser.parse(UnsafeYamlPayloads.urlInSoftwareVersion("http://127.0.0.1:9/")));

        assertThat(thrown).isInstanceOf(InvalidReportException.class).hasMessageContaining("Global tag is not allowed");
    }

    @Test
    void scriptEngineManagerGadgetNeverReachesAttackerHost() throws Exception {
        try (CallbackServer attacker = new CallbackServer()) {
            String yaml = UnsafeYamlPayloads.scriptEngineManager(attacker.url("/sec101-probe/"));

            Throwable thrown = catchThrowable(() -> parser.parse(yaml));

            assertThat(attacker.requests()).as("requests to the attacker's jar host").isEmpty();
            assertThat(thrown).isInstanceOf(InvalidReportException.class);
        }
    }
}
