package org.example;

import org.example.services.scorers.impl.AverageDepthScoreAnalyzerClass;
import org.example.services.scorers.impl.AverageFieldScoreAnalyzerClass;
import org.example.services.scorers.impl.AverageOverrideScoreAnalyzerClass;
import org.example.services.scorers.impl.MaxDepthScoreAnalyzerClass;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ClassMetricsTest extends MetricFixtures {
    @Test
    void sampleMatchesManualCalculation() throws IOException {
        try (var jar = new JarFile("src/main/resources/sample.jar")) {
            assertAll(
                    () -> assertEquals(1, new MaxDepthScoreAnalyzerClass().compute(jar).getResult()),
                    () -> assertEquals(5.0 / 8, new AverageDepthScoreAnalyzerClass().compute(jar).getResult()),
                    () -> assertEquals(6.0 / 8, new AverageOverrideScoreAnalyzerClass().compute(jar).getResult()),
                    () -> assertEquals(7.0 / 8, new AverageFieldScoreAnalyzerClass().compute(jar).getResult())
            );
        }
    }

    @Test
    void depthCountsOnlyEdgesInsideJarRegardlessOfEntryOrder() throws IOException {
        try (var jar = jar("Leaf", "Middle", "Root", "Empty", "Left", "Right", "Both")) {
            assertEquals(2, new MaxDepthScoreAnalyzerClass().compute(jar).getResult());
            assertEquals((2 + 1) / 4.0, new AverageDepthScoreAnalyzerClass().compute(jar).getResult());
        }
    }

    @Test
    void missingIntermediateClassBreaksInheritanceChain() throws IOException {
        try (var jar = jar("Leaf", "Root")) {
            assertEquals(0, new MaxDepthScoreAnalyzerClass().compute(jar).getResult());
            assertEquals(0.0, new AverageDepthScoreAnalyzerClass().compute(jar).getResult());
            assertEquals(0.0, new AverageOverrideScoreAnalyzerClass().compute(jar).getResult());
        }
    }

    @Test
    void sameMethodFromTwoInterfacesCountsOnce() throws IOException {
        try (var jar = jar("Leaf", "Middle", "Both", "Left", "Right")) {
            assertEquals(0.5, new AverageOverrideScoreAnalyzerClass().compute(jar).getResult());
        }
    }

    @Test
    void countsCovariantOverrideButNotBridgeOverloadStaticPrivateOrExternalMethods() throws IOException {
        try (var jar = jar("Leaf", "Middle", "Root")) {
            assertEquals(1.0 / 3, new AverageOverrideScoreAnalyzerClass().compute(jar).getResult());
        }
    }

    @Test
    void fieldsIncludeStaticAndShadowedButExcludeInheritedAndInterfaceFields() throws IOException {
        try (var jar = jar("Root", "Middle", "Leaf", "Left", "Empty")) {
            assertEquals((2 + 1) / 4.0, new AverageFieldScoreAnalyzerClass().compute(jar).getResult());
        }
    }

    @Test
    void recordAndEnumIncludeCompilerGeneratedFields() throws IOException {
        try (var jar = jar("Point", "Color")) {
            assertEquals(2.5, new AverageFieldScoreAnalyzerClass().compute(jar).getResult());
        }
    }

    @Test
    void analyzersResetStateBetweenArchives() throws IOException {
        var max = new MaxDepthScoreAnalyzerClass();
        var avg = new AverageDepthScoreAnalyzerClass();
        var fields = new AverageFieldScoreAnalyzerClass();
        var overrides = new AverageOverrideScoreAnalyzerClass();
        try (var first = jar("Root", "Middle", "Leaf"); var second = jar("Empty")) {
            max.compute(first);
            avg.compute(first);
            fields.compute(first);
            overrides.compute(first);
            assertAll(
                    () -> assertEquals(0, max.compute(second).getResult()),
                    () -> assertEquals(0.0, avg.compute(second).getResult()),
                    () -> assertEquals(0.0, fields.compute(second).getResult()),
                    () -> assertEquals(0.0, overrides.compute(second).getResult())
            );
        }
    }
}
