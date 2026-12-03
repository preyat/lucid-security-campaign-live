package com.cvc.diagnostics.parser;

import com.cvc.diagnostics.model.DiagnosticReport;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.inspector.TagInspector;
import org.yaml.snakeyaml.nodes.Tag;
import org.yaml.snakeyaml.representer.Representer;

/** Reads and writes the YAML diagnostic report format produced by the telematics gateway. */
@Component
public class DiagnosticReportParser {

    /**
     * Reports are plain maps of the DiagnosticReport bean, so no global tag ({@code !!java.net.URL},
     * {@code !!com.example.Foo}, ...) is ever legitimate. Rejecting them stops the document from
     * choosing which Java classes get constructed (CVE-2022-1471).
     */
    private static final TagInspector REJECT_ALL_GLOBAL_TAGS = tag -> false;

    public DiagnosticReport parse(String yaml) {
        LoaderOptions loaderOptions = new LoaderOptions();
        loaderOptions.setTagInspector(REJECT_ALL_GLOBAL_TAGS);
        Yaml parser = new Yaml(new Constructor(DiagnosticReport.class, loaderOptions));

        DiagnosticReport report;
        try {
            report = parser.load(yaml);
        } catch (YAMLException e) {
            throw new InvalidReportException(e.getMessage(), e);
        }
        if (report == null) {
            throw new InvalidReportException("Diagnostic report is empty");
        }
        return report;
    }

    public String toYaml(DiagnosticReport report) {
        DumperOptions options = new DumperOptions();
        options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        options.setIndent(2);

        Representer representer = new Representer(options);
        representer.addClassTag(DiagnosticReport.class, Tag.MAP);

        return new Yaml(representer, options).dump(report);
    }
}
