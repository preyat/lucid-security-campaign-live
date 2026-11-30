package com.cvc.diagnostics;

import com.cvc.diagnostics.config.DiagnosticsProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(DiagnosticsProperties.class)
public class VehicleDiagnosticsApplication {

    public static void main(String[] args) {
        SpringApplication.run(VehicleDiagnosticsApplication.class, args);
    }
}
