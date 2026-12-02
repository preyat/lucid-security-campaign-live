package com.cvc.diagnostics.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cvc.diagnostics.TestReports;
import com.cvc.diagnostics.parser.ConstructionProbe;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext
class DiagnosticApiIntegrationTest {

    private static final Path REPORT_DIR = createTempDir();

    @Autowired
    private MockMvc mvc;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("diagnostics.report-dir", REPORT_DIR::toString);
    }

    @Test
    void ingestsReportAndReportsServiceRequired() throws Exception {
        mvc.perform(post("/api/v1/diagnostics/reports")
                        .contentType("application/x-yaml")
                        .content(TestReports.load("air-touring-critical.yaml")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reportId").value("DR-2026-11-000184"));

        mvc.perform(get("/api/v1/vehicles/SYNEV1AA1RA900101/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SERVICE_REQUIRED"))
                .andExpect(jsonPath("$.activeCriticalCodes[0]").value("P0AA6"));

        mvc.perform(get("/api/v1/vehicles/SYNEV1AA1RA900101/diagnostics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].troubleCodes", hasSize(2)));
    }

    @Test
    void flagsDegradedBattery() throws Exception {
        mvc.perform(post("/api/v1/diagnostics/reports")
                        .contentType("application/x-yaml")
                        .content(TestReports.load("battery-degraded.yaml")))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/v1/vehicles/SYNEV2CA8SA900203/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BATTERY_DEGRADED"))
                .andExpect(jsonPath("$.batteryStateOfHealthPct").value(76.8));
    }

    @Test
    void rejectsReportWithInvalidVin() throws Exception {
        String yaml = TestReports.load("healthy.yaml").replace("SYNEV1AB2RA900102", "SYNEV1AB3RA900102");

        mvc.perform(post("/api/v1/diagnostics/reports").contentType("application/x-yaml").content(yaml))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid VIN: SYNEV1AB3RA900102"));
    }

    @Test
    void rejectsReportWithGlobalTypeTag() throws Exception {
        ConstructionProbe.INSTANCES.set(0);
        String yaml = TestReports.load("healthy.yaml")
                .replace("troubleCodes: []", "troubleCodes:\n  - !!com.cvc.diagnostics.parser.ConstructionProbe {}");

        ResultActions result = mvc.perform(post("/api/v1/diagnostics/reports")
                .contentType("application/x-yaml").content(yaml));

        assertThat(ConstructionProbe.INSTANCES).as("instances created from YAML tags").hasValue(0);
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsString("Global tag is not allowed")));
    }

    @Test
    void returnsNotFoundForUnknownVehicle() throws Exception {
        mvc.perform(get("/api/v1/vehicles/SYNEV2CB9SA900204/health"))
                .andExpect(status().isNotFound());
    }

    @Test
    void exportsLatestReportAndServesDownload() throws Exception {
        mvc.perform(post("/api/v1/diagnostics/reports")
                        .contentType("application/x-yaml")
                        .content(TestReports.load("healthy.yaml")))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/v1/vehicles/SYNEV1AB2RA900102/diagnostics/export"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("SYNEV1AB2RA900102-DR-2026-11-000219.yaml"));

        mvc.perform(get("/api/v1/diagnostics/exports").param("name", "SYNEV1AB2RA900102-DR-2026-11-000219.yaml"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("reportId: DR-2026-11-000219")));
    }

    @Test
    void returnsNotFoundForMissingExport() throws Exception {
        mvc.perform(get("/api/v1/diagnostics/exports").param("name", "SYNEV1AA7TA900305-DR-2026-01-000001.yaml"))
                .andExpect(status().isNotFound());
    }

    private static Path createTempDir() {
        try {
            return Files.createTempDirectory("vd-reports");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
