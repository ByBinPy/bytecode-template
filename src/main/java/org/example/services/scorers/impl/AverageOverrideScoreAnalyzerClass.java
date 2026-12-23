package org.example.services.scorers.impl;

import org.example.domain.score.Score;
import org.example.domain.score.impl.AverageOverrideScore;
import org.example.services.scorers.ClassScorerAnalyzer;
import org.example.util.EnrichAnalyzerUtil;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Type;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.jar.JarFile;

import static java.lang.classfile.ClassFile.ACC_BRIDGE;
import static java.lang.classfile.ClassFile.ACC_INTERFACE;
import static java.lang.classfile.ClassFile.ACC_PRIVATE;
import static java.lang.classfile.ClassFile.ACC_STATIC;
import static java.lang.classfile.ClassFile.ACC_SYNTHETIC;
import static org.example.util.EnrichAnalyzerUtil.getAncestors;
import static org.objectweb.asm.Opcodes.ASM8;

public class AverageOverrideScoreAnalyzerClass extends ClassVisitor implements ClassScorerAnalyzer<Double> {

    private static final int EXCLUDED_FLAGS = ACC_STATIC | ACC_PRIVATE | ACC_SYNTHETIC | ACC_BRIDGE;

    private final Map<String, ClassInfo> classes = new HashMap<>();

    private ClassInfo currentClass;

    public AverageOverrideScoreAnalyzerClass() {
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
        currentClass = new ClassInfo(
                name,
                superName,
                List.of(interfaces),
                new ArrayList<>(),
                (access & ACC_INTERFACE) != 0
        );

        classes.put(name, currentClass);
    }

    @Override
    public MethodVisitor visitMethod(
            final int access,
            final String name,
            final String descriptor,
            final String signature,
            final String[] exceptions) {
        if ((access & EXCLUDED_FLAGS) == 0 && !name.equals("<init>") && !name.equals("<clinit>")) {
            currentClass.methods.add(new MethodInfo(name, descriptor, access));
        }
        return null;
    }

    @Override
    public Score<Double> compute(JarFile analyzedProject) {
        classes.clear();
        EnrichAnalyzerUtil.enrichClasses(analyzedProject, this);
        AverageOverrideScore averageOverrideScore = new AverageOverrideScore();
        for (ClassInfo clazz : classes.values()) {
            if (clazz.isInterface) {
                continue;
            }

            List<ClassInfo> ancestors = getAncestors(clazz, classes);

            int overrideCount = 0;

            // TODO: решить проблему с generic типами
            for (MethodInfo method : clazz.methods) {
                boolean isOverridden = ancestors.stream()
                        .anyMatch(ancestor -> ancestor.methods.stream()
                                .anyMatch(parentMethod ->
                                        Objects.equals(parentMethod.name, method.name)
                                                && Arrays.equals(
                                                Type.getArgumentTypes(parentMethod.descriptor),
                                                Type.getArgumentTypes(method.descriptor)
                                        )
                                ));

                if (isOverridden) {
                    overrideCount++;
                }
            }

            averageOverrideScore.updateScore((double) overrideCount);
        }
        return averageOverrideScore;
    }

    public Map<String, Integer> computeForClasses(JarFile analyzedProject) {
        classes.clear();
        EnrichAnalyzerUtil.enrichClasses(analyzedProject, this);
        Map<String, Integer> overrideScoreByClass = new HashMap<>();
        for (ClassInfo clazz : classes.values()) {
            if (clazz.isInterface) {
                continue;
            }

            List<ClassInfo> ancestors = getAncestors(clazz, classes);

            int overrideCount = 0;

            // TODO: решить проблему с generic типами
            for (MethodInfo method : clazz.methods) {
                boolean isOverridden = ancestors.stream()
                        .anyMatch(ancestor -> ancestor.methods.stream()
                                .anyMatch(parentMethod ->
                                        Objects.equals(parentMethod.name, method.name)
                                                && Arrays.equals(
                                                Type.getArgumentTypes(parentMethod.descriptor),
                                                Type.getArgumentTypes(method.descriptor)
                                        )
                                ));

                if (isOverridden) {
                    overrideCount++;
                }
            }
            overrideScoreByClass.put(clazz.name, overrideCount);
        }
        return overrideScoreByClass;
    }


    public record ClassInfo(String name,
                            String superName,
                            List<String> interfaces,
                            List<MethodInfo> methods,
                            boolean isInterface) {
    }

    public record MethodInfo(String name,
                             String descriptor,
                             int access) {
    }
}
