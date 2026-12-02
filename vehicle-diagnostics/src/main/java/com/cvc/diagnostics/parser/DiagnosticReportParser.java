package com.cvc.diagnostics.parser;

import com.cvc.diagnostics.model.DiagnosticReport;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;
import org.yaml.snakeyaml.nodes.Tag;
import org.yaml.snakeyaml.representer.Representer;

/** Reads and writes the YAML diagnostic report format produced by the telematics gateway. */
@Component
public class DiagnosticReportParser {

    public DiagnosticReport parse(String yaml) {
        LoaderOptions options = new LoaderOptions();
        // Reports never carry Java type tags; refuse all global tags (!!some.Class) so input cannot pick classes.
        options.setTagInspector(tag -> false);
        Yaml parser = new Yaml(new Constructor(DiagnosticReport.class, options));
        DiagnosticReport report = parser.load(yaml);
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
