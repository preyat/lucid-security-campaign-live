package com.cvc.diagnostics.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cvc.diagnostics.security.CallbackServer;
import com.cvc.diagnostics.security.ConstructionCanary;
import com.cvc.diagnostics.security.UnsafeYamlPayloads;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/** SEC-101 / CVE-2022-1471 through the HTTP entry point: global tags get a 400 and nothing is built. */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext
class UnsafeYamlUploadIntegrationTest {

    private static final Path REPORT_DIR = createTempDir();

    @Autowired
    private MockMvc mvc;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("diagnostics.report-dir", REPORT_DIR::toString);
    }

    @BeforeEach
    void resetCanary() {
        ConstructionCanary.INSTANCES.set(0);
    }

    @ParameterizedTest
    @ValueSource(strings = {"application/x-yaml", "text/yaml"})
    void nestedGlobalTagIsRejectedWithoutConstruction(String contentType) throws Exception {
        var result = mvc.perform(post("/api/v1/diagnostics/reports")
                        .contentType(contentType)
                        .content(UnsafeYamlPayloads.canaryInSoftwareVersion()))
                .andReturn();

        assertThat(ConstructionCanary.INSTANCES).as("instances built from the YAML tag").hasValue(0);
        assertThat(result.getResponse().getStatus()).isEqualTo(400);
        assertThat(result.getResponse().getContentAsString()).contains("Global tag is not allowed");
        mvc.perform(get("/api/v1/vehicles/" + UnsafeYamlPayloads.VIN + "/diagnostics"))
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void javaNetUrlTagIsRejected() throws Exception {
        mvc.perform(post("/api/v1/diagnostics/reports")
                        .contentType("application/x-yaml")
                        .content(UnsafeYamlPayloads.urlInSoftwareVersion("http://127.0.0.1:9/")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.startsWith("Global tag is not allowed")));
    }

    @Test
    void scriptEngineManagerGadgetIsRejectedBeforeAnyRemoteClassLoading() throws Exception {
        try (CallbackServer attacker = new CallbackServer()) {
            var result = mvc.perform(post("/api/v1/diagnostics/reports")
                            .contentType("application/x-yaml")
                            .content(UnsafeYamlPayloads.scriptEngineManager(attacker.url("/sec101-probe/"))))
                    .andReturn();

            assertThat(attacker.requests()).as("requests to the attacker's jar host").isEmpty();
            assertThat(result.getResponse().getStatus()).isEqualTo(400);
        }
    }

    private static Path createTempDir() {
        try {
            return Files.createTempDirectory("vd-reports");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
