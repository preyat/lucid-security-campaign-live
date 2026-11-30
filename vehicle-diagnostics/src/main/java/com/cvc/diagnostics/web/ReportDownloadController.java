package com.cvc.diagnostics.web;

import com.cvc.diagnostics.config.DiagnosticsProperties;
import java.io.File;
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
    public ResponseEntity<Resource> download(@RequestParam("name") String name) {
        File file = new File(properties.getReportDir(), name);
        if (!file.isFile()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/x-yaml"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.getName() + "\"")
                .body(new FileSystemResource(file));
    }
}
