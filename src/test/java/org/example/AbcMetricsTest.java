package org.example;

import org.example.domain.score.ABC;
import org.example.services.scorers.impl.ABCScoreAnalyzerClass;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AbcMetricsTest extends MetricFixtures {
    private final ABCScoreAnalyzerClass analyzer = new ABCScoreAnalyzerClass();

    @Test
    void sampleProjectUsesSumOfComponents() throws IOException {
        try (var jar = new JarFile("src/main/resources/sample.jar")) {
            ABC total = analyzer.compute(jar).getResult();
            assertEquals(new ABC(6, 35, 7), total);
            assertEquals(Math.sqrt(1310), total.getMetric(), 1e-10);
        }
    }

    @Test
    void sampleAccumulatesAllMethodsOfEachClass() throws IOException {
        try (var jar = new JarFile("src/main/resources/sample.jar")) {
            var scores = analyzer.computeForClasses(jar);
            assertEquals(new ABC(6, 20, 7), scores.get("AKt.class"));
            for (String name : new String[]{"Point", "X", "YImpl"}) {
                assertEquals(new ABC(0, 1, 0), scores.get(name + ".class"), name);
            }
            for (String name : new String[]{"P1", "P2", "P3", "P4"}) {
                assertEquals(new ABC(0, 3, 0), scores.get(name + ".class"), name);
            }
        }
    }

    @Test
    void countsStoresCallsAndSwitchesButSkipsIincFieldWritesAndGoto() throws IOException {
        try (var jar = jar("Ops")) {
            ABC expected = new ABC(5, 3, 3);
            assertEquals(expected, analyzer.compute(jar).getResult());
            assertEquals(expected, analyzer.computeForClasses(jar).get("Ops.class"));
        }
    }

    @Test
    void largeCountsDoNotOverflowIntWhenSquared() {
        assertEquals(189394.039998623, new ABC(37687, 185147, 13053).getMetric(), 1e-8);
    }
}
