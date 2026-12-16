package org.example.services.scorers.impl;

import org.example.domain.score.Score;
import org.example.domain.score.impl.MaxDepthScore;
import org.example.services.scorers.ClassScorerAnalyzer;
import org.example.util.EnrichAnalyzerUtil;
import org.objectweb.asm.ClassVisitor;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.jar.JarFile;

import static java.lang.classfile.ClassFile.ACC_INTERFACE;
import static org.objectweb.asm.Opcodes.ASM8;

public class MaxDepthScoreAnalyzerClass extends ClassVisitor implements ClassScorerAnalyzer<Integer> {
    private final Map<String, List<String>> classHierarchy = new HashMap<>();

    public MaxDepthScoreAnalyzerClass() {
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
        if (superName != null && (access & ACC_INTERFACE) == 0) {
            classHierarchy.computeIfPresent(superName, (_, subs) -> {
                subs.add(name);
                return subs;
            });
            classHierarchy.putIfAbsent(superName, new ArrayList<>(List.of(name)));
        }
    }

    @Override
    public Score<Integer> compute(JarFile analyzedProject) {
        classHierarchy.clear();
        EnrichAnalyzerUtil.enrichClasses(analyzedProject, this);
        var classes = new HashSet<String>();
        classHierarchy.values().forEach(classes::addAll);
        Deque<Map.Entry<String, Integer>> depthBySuperClasses =
                new ArrayDeque<>();

        for (String parent : classHierarchy.keySet()) {
            if (!classes.contains(parent)) {
                depthBySuperClasses.add(Map.entry(parent, -1));
            }
        }

        MaxDepthScore maxDepth = new MaxDepthScore();
        while (!depthBySuperClasses.isEmpty()) {
            Map.Entry<String, Integer> depthBySuperClass = depthBySuperClasses.pop();
            String superName = depthBySuperClass.getKey();
            Integer currentDepth = depthBySuperClass.getValue();
            List<String> inheritors = classHierarchy.get(superName);
            if (inheritors != null && !inheritors.isEmpty()) {
                for (String inheritor : inheritors) {
                    depthBySuperClasses.add(Map.entry(inheritor, currentDepth + 1));
                }
                maxDepth.updateScore(currentDepth + 1);
            }
        }
        return maxDepth;
    }
}

/*
Name: Abstract, SuperName: java/lang/Object
Name: P3, SuperName: X
Name: AKt, SuperName: java/lang/Object
Name: P2, SuperName: X
Name: P1, SuperName: X
Name: Point, SuperName: X
Name: P4, SuperName: X
Name: YImpl, SuperName: java/lang/Object
Name: Y, SuperName: java/lang/Object
Name: X, SuperName: java/lang/Object
 */
