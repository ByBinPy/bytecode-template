package org.example;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JsonReportTest extends MetricFixtures {
    private static final ObjectMapper JSON = new ObjectMapper();

    @Test
    void sampleReportIsSavedWithAllEightClassesAndSeparateInterfaces() throws IOException {
        Path output = temp.resolve("sample.json");
        Example.main(new String[]{"src/main/resources/sample.jar", output.toString()});
        JsonNode report = JSON.readTree(output.toFile());
        JsonNode rows = report.required("classes");
        assertEquals(8, rows.size());
        assertEquals(2, report.required("interfaces").size());
        assertFalse(rows.has("Y"));
        assertFalse(rows.has("Abstract"));
        assertRow(rows.required("X"), 0, 1, 0, 0, 1, 0);
        assertRow(rows.required("Point"), 1, 1, 1, 0, 1, 0);
        assertRow(rows.required("YImpl"), 0, 1, 1, 0, 1, 0);
        assertRow(rows.required("AKt"), 0, 0, 0, 6, 20, 7);
        for (int i = 1; i <= 4; i++) {
            assertRow(rows.required("P" + i), 1, 1, 1, 0, 3, 0);
        }
        assertEquals(1, report.required("max_depth").intValue());
        assertEquals(0.625, report.required("average_depth").doubleValue());
        assertEquals(0.75, report.required("average_override_count").doubleValue());
        assertEquals(0.875, report.required("average_field_count").doubleValue());
        assertAbc(report, 6, 35, 7);
    }

    @Test
    void classValuesAreIndependentOfJarOrderAndIncludeZeros() throws IOException {
        try (var first = jar("Leaf", "Middle", "Root", "Both", "Left", "Right", "Empty");
             var second = jar("Empty", "Right", "Left", "Both", "Root", "Middle", "Leaf")) {
            var report = Example.buildReport(first);
            assertEquals(report.toString(), Example.buildReport(second).toString());
            var rows = report.required("classes");
            assertEquals(4, rows.size());
            assertEquals(2, rows.required("Leaf").required("depth").intValue());
            assertEquals(2, rows.required("Leaf").required("override_count").intValue());
            assertEquals(2, rows.required("Root").required("field_count").intValue());
            assertRow(rows.required("Empty"), 0, 0, 0, 0, 1, 0);
        }
    }

    @Test
    void defaultMethodContributesOnlyToAbc() throws IOException {
        try (var input = jar("WithCode", "Empty")) {
            var report = Example.buildReport(input);
            assertEquals(1, report.required("classes").size());
            assertAbc(report.required("interfaces").required("WithCode"), 0, 1, 0);
            assertAbc(report, 0, 2, 0);
        }
    }

    @Test
    void noClassesProducesFiniteZeroMetrics() throws IOException {
        try (var input = jar("Left")) {
            var report = Example.buildReport(input);
            assertEquals(0, report.required("classes").size());
            for (String key : new String[]{"average_depth", "average_field_count", "average_override_count"}) {
                assertEquals(0.0, report.required(key).numberValue().doubleValue());
            }
        }
    }

    @Test
    void reportCannotOverwriteInputArchive() throws IOException {
        Path path;
        try (JarFile input = jar("Empty")) {
            path = Path.of(input.getName());
        }
        byte[] original = Files.readAllBytes(path);
        assertThrows(IOException.class, () -> Example.main(new String[]{path.toString(), path.toString()}));
        assertArrayEquals(original, Files.readAllBytes(path));
    }

    private static void assertRow(JsonNode row, int depth, int fields, int overrides, int a, int b, int c) {
        assertEquals(depth, row.required("depth").numberValue().intValue());
        assertEquals(fields, row.required("field_count").numberValue().intValue());
        assertEquals(overrides, row.required("override_count").numberValue().intValue());
        assertAbc(row, a, b, c);
    }

    private static void assertAbc(JsonNode row, int a, int b, int c) {
        assertEquals(a, row.required("assignments_count").numberValue().intValue());
        assertEquals(b, row.required("branches_count").numberValue().intValue());
        assertEquals(c, row.required("conditions_count").numberValue().intValue());
        assertEquals(Math.sqrt(a * a + b * b + c * c), row.required("abc_score").numberValue().doubleValue(), 1e-10);
    }
}
