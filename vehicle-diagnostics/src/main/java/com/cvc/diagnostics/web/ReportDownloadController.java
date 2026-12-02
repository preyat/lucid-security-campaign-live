package com.cvc.diagnostics.web;

import com.cvc.diagnostics.config.DiagnosticsProperties;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReportDownloadController {

    private final DiagnosticsProperties properties;

    public ReportDownloadController(DiagnosticsProperties properties) {
        this.properties = properties;
    }

    @GetMapping("/api/v1/diagnostics/exports")
    public ResponseEntity<Resource> download(@RequestParam("name") String name) throws IOException {
        Optional<Path> export = findExport(name);
        if (export.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        Path file = export.get();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/x-yaml"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.getFileName() + "\"")
                .body(new FileSystemResource(file));
    }

    /**
     * Looks the requested name up among the regular files directly inside the export directory,
     * so no filesystem path is ever built from the request parameter.
     */
    private Optional<Path> findExport(String name) throws IOException {
        Path dir = Path.of(properties.getReportDir());
        if (!Files.isDirectory(dir)) {
            return Optional.empty();
        }
        try (Stream<Path> files = Files.list(dir)) {
            return files
                    .filter(file -> file.getFileName().toString().equals(name))
                    .filter(file -> Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS))
                    .findFirst();
        }
    }
}
