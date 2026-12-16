package org.example.services.scorers.impl;

import org.example.domain.score.Score;
import org.example.domain.score.impl.AverageFieldScore;
import org.example.services.scorers.ClassScorerAnalyzer;
import org.example.util.EnrichAnalyzerUtil;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;

import java.util.HashMap;
import java.util.Map;
import java.util.jar.JarFile;

import static java.lang.classfile.ClassFile.ACC_INTERFACE;
import static org.objectweb.asm.Opcodes.ASM8;

public class AverageFieldScoreAnalyzerClass extends ClassVisitor implements ClassScorerAnalyzer<Double> {

    private final Map<String, Integer> fieldCountByClassName = new HashMap<>();
    private String currentClassName;

    public AverageFieldScoreAnalyzerClass() {
        super(ASM8);
    }

    @Override
    public void visit(
            final int version,
            final int access,
            final String name,
            final String signature,
            final String superName,
            final String[] interfaces) {
        if ((access & ACC_INTERFACE) != 0) {
            currentClassName = null;
            return;
        }

        currentClassName = name;
        fieldCountByClassName.put(name, 0);
    }

    @Override
    public FieldVisitor visitField(final int access,
                                   final String name,
                                   final String descriptor,
                                   final String signature,
                                   final Object value) {
        if (currentClassName != null) {
            fieldCountByClassName.merge(currentClassName, 1, Integer::sum);
        }

        return null;
    }

    @Override
    public Score<Double> compute(JarFile analyzedProject) {
        fieldCountByClassName.clear();
        EnrichAnalyzerUtil.enrichClasses(analyzedProject, this);
        AverageFieldScore averageFieldScore = new AverageFieldScore();
        fieldCountByClassName.values().forEach(fieldCount -> averageFieldScore.updateScore(Double.valueOf(fieldCount)));
        return averageFieldScore;
    }

    public Map<String, Integer> computeForClasses(JarFile analyzedProject) {
        fieldCountByClassName.clear();
        EnrichAnalyzerUtil.enrichClasses(analyzedProject, this);
        return fieldCountByClassName;
    }
}
