package com.cvc.diagnostics;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

public final class TestReports {

    private TestReports() {
    }

    public static String load(String name) {
        return loadResource("/reports/" + name);
    }

    public static String loadResource(String path) {
        try (InputStream in = TestReports.class.getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
