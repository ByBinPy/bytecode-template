package org.example;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.example.domain.score.ABC;
import org.example.domain.score.Score;
import org.example.services.scorers.impl.ABCScoreAnalyzerClass;
import org.example.services.scorers.impl.AverageDepthScoreAnalyzerClass;
import org.example.services.scorers.impl.AverageFieldScoreAnalyzerClass;
import org.example.services.scorers.impl.AverageOverrideScoreAnalyzerClass;
import org.example.services.scorers.impl.MaxDepthScoreAnalyzerClass;

import java.io.IOException;
import java.util.jar.JarFile;

public class Example {

    public static void main(String[] args) throws IOException {
        try (JarFile sampleJar = new JarFile("src/main/resources/sample.jar")) {
            MaxDepthScoreAnalyzerClass maxDepthScoreAnalyzerClass = new MaxDepthScoreAnalyzerClass();
            Score<Integer> maxDepth = maxDepthScoreAnalyzerClass.compute(sampleJar);
            AverageDepthScoreAnalyzerClass averageDepthScoreAnalyzerClass = new AverageDepthScoreAnalyzerClass();
            Score<Double> averageScore = averageDepthScoreAnalyzerClass.compute(sampleJar);
            ABCScoreAnalyzerClass abcScoreAnalyzerClass = new ABCScoreAnalyzerClass();
            Score<ABC> abcScore = abcScoreAnalyzerClass.compute(sampleJar);
            AverageOverrideScoreAnalyzerClass averageOverrideScoreAnalyzerClass = new AverageOverrideScoreAnalyzerClass();
            Score<Double> averageOverrideScore = averageOverrideScoreAnalyzerClass.compute(sampleJar);
            AverageFieldScoreAnalyzerClass averageFieldScoreAnalyzerClass = new AverageFieldScoreAnalyzerClass();
            Score<Double> averageFieldCount = averageFieldScoreAnalyzerClass.compute(sampleJar);
            ObjectNode result = new ObjectNode(new JsonNodeFactory(false));
            result.put("max_depth", maxDepth.getResult());
            result.put("average_depth", averageScore.getResult());
            result.put("abc_score", abcScore.getResult().getMetric());
            result.put("average_override_count", averageOverrideScore.getResult());
            result.put("average_field_count", averageFieldCount.getResult());
            System.out.println(result.toPrettyString());
//            System.out.printf("Avg depth: %f. Max depth: %d. %n", averageScore.getResult(), maxDepth.getResult());
//            System.out.printf("ABC score for project: %f, ABC score by class %n%s", abcScore.getResult().getMetric(), abcByClass.entrySet().stream().map(entry -> "Class %s -> %f%n".formatted(entry.getKey(), entry.getValue().getMetric())).collect(Collectors.joining()));
        }
    }
}
