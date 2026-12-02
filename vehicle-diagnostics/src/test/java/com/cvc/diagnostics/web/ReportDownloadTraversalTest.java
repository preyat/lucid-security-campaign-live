package com.cvc.diagnostics.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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

/** SEC-104: export download must not serve files outside {@code diagnostics.report-dir}. */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext
class ReportDownloadTraversalTest {

    private static final String SECRET = "service-account-token-SYNTHETIC";
    private static final Path ROOT = createTempDir();
    private static final Path REPORT_DIR = ROOT.resolve("reports");

    @Autowired
    private MockMvc mvc;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) throws IOException {
        Files.createDirectories(REPORT_DIR.resolve("archive"));
        Files.writeString(ROOT.resolve("secret.txt"), SECRET, StandardCharsets.UTF_8);
        Files.writeString(REPORT_DIR.resolve("archive").resolve("nested.yaml"), SECRET, StandardCharsets.UTF_8);
        Files.createSymbolicLink(REPORT_DIR.resolve("linked.yaml"), ROOT.resolve("secret.txt"));
        registry.add("diagnostics.report-dir", REPORT_DIR::toString);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "../secret.txt",
        "./../secret.txt",
        "archive/../../secret.txt",
        "..\\secret.txt",
        "archive/nested.yaml",
        "linked.yaml",
        ".",
        ".."
    })
    void doesNotServeFilesOutsideTheExportDirectory(String name) throws Exception {
        mvc.perform(get("/api/v1/diagnostics/exports").param("name", name))
                .andExpect(status().isNotFound())
                .andExpect(content().string(not(containsString(SECRET))));
    }

    @Test
    void doesNotServeAbsolutePaths() throws Exception {
        mvc.perform(get("/api/v1/diagnostics/exports").param("name", ROOT.resolve("secret.txt").toString()))
                .andExpect(status().isNotFound())
                .andExpect(content().string(not(containsString(SECRET))));
    }

    private static Path createTempDir() {
        try {
            return Files.createTempDirectory("vd-sec104");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
