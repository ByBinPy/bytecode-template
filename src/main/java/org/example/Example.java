package org.example;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.example.domain.score.ABC;
import org.example.domain.score.impl.ABCScore;
import org.example.services.scorers.impl.ABCScoreAnalyzerClass;
import org.example.services.scorers.impl.AverageDepthScoreAnalyzerClass;
import org.example.services.scorers.impl.AverageFieldScoreAnalyzerClass;
import org.example.services.scorers.impl.AverageOverrideScoreAnalyzerClass;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.jar.JarFile;

public class Example {
    public static void main(String[] args) throws IOException {
        Path input = Path.of(args.length > 0 ? args[0] : "src/main/resources/sample.jar");
        Path output = Path.of(args.length > 1 ? args[1] : "report.json");
        if (Files.exists(output) && Files.isSameFile(input, output)) {
            throw new IOException("Input JAR and output report must be different files");
        }
        try (var jar = new JarFile(input.toFile())) {
            String json = buildReport(jar).toPrettyString();
            Files.writeString(output, json);
            System.out.println(json);
        }
    }

    static ObjectNode buildReport(JarFile jar) throws IOException {
        var depths = new AverageDepthScoreAnalyzerClass().computeForClasses(jar);
        var fields = new AverageFieldScoreAnalyzerClass().computeForClasses(jar);
        var overrides = new AverageOverrideScoreAnalyzerClass().computeForClasses(jar);
        var scores = new ABCScoreAnalyzerClass().computeForClasses(jar);

        ObjectNode report = JsonNodeFactory.instance.objectNode();
        report.put("max_depth", depths.values().stream().mapToInt(Integer::intValue).max().orElse(0));
        report.put("average_depth", average(depths));
        report.put("average_override_count", average(overrides));
        report.put("average_field_count", average(fields));

        ObjectNode classes = report.objectNode();
        ObjectNode interfaces = report.objectNode();
        ABCScore total = new ABCScore();
        for (var entry : new TreeMap<>(scores).entrySet()) {
            String key = entry.getKey();
            String name = key.substring(0, key.length() - ".class".length());
            ABC abc = entry.getValue();
            total.updateScore(abc);
            // The field analyzer indexes every class, including classes without fields.
            if (fields.containsKey(name)) {
                ObjectNode row = classes.putObject(name);
                row.put("depth", depths.get(name));
                row.put("override_count", overrides.get(name));
                row.put("field_count", fields.get(name));
                putAbc(row, abc);
            } else {
                putAbc(interfaces.putObject(name), abc);
            }
        }
        putAbc(report, total.getResult());
        report.set("classes", classes);
        report.set("interfaces", interfaces);
        return report;
    }

    private static double average(Map<String, Integer> values) {
        return values.values().stream().mapToInt(Integer::intValue).average().orElse(0);
    }

    private static void putAbc(ObjectNode node, ABC abc) {
        node.put("assignments_count", abc.assignmentsCount());
        node.put("branches_count", abc.branchesCount());
        node.put("conditions_count", abc.conditionsCount());
        node.put("abc_score", abc.getMetric());
    }
}
