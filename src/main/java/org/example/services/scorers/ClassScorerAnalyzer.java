package org.example.services.scorers;

import org.example.domain.score.Score;

import java.io.IOException;
import java.util.jar.JarFile;

@FunctionalInterface
public interface ClassScorerAnalyzer<T> {
    Score<T> compute(JarFile analyzedProject) throws IOException;
}
