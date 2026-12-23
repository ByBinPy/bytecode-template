package org.example.services.scorers.impl;

import org.example.domain.score.Score;
import org.example.domain.score.impl.AverageDepthScore;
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

public class AverageDepthScoreAnalyzerClass extends ClassVisitor implements ClassScorerAnalyzer<Double> {

    private final Map<String, List<String>> classHierarchy = new HashMap<>();

    public AverageDepthScoreAnalyzerClass() {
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
    public Score<Double> compute(JarFile analyzedProject) {
        classHierarchy.clear();
        EnrichAnalyzerUtil.enrichClasses(analyzedProject, this);
        var classes = new HashSet<String>();
        classHierarchy.values().forEach(classes::addAll);
        Deque<ClassTreeNode> classesTree = new ArrayDeque<>();

        classHierarchy.forEach((parent, children) -> {
            if (!classes.contains(parent)) {
                for (String child : children) {
                    classesTree.add(
                            ClassTreeNode.of(child, null, classHierarchy)
                    );
                }
            }
        });
        AverageDepthScore averageDepthScore = new AverageDepthScore();
        while (!classesTree.isEmpty()) {
            ClassTreeNode localRoot = classesTree.pop();
            averageDepthScore.updateScore(localRoot.depth.doubleValue());
            List<ClassTreeNode> inheritors = localRoot.children;
            if (inheritors != null && !inheritors.isEmpty()) {
                classesTree.addAll(inheritors);
            }
        }

        return averageDepthScore;
    }

    public Map<String, Integer> computeForClasses(JarFile analyzedProject) {
        classHierarchy.clear();
        EnrichAnalyzerUtil.enrichClasses(analyzedProject, this);
        var classes = new HashSet<String>();
        classHierarchy.values().forEach(classes::addAll);
        Deque<ClassTreeNode> classesTree = new ArrayDeque<>();

        classHierarchy.forEach((parent, children) -> {
            if (!classes.contains(parent)) {
                for (String child : children) {
                    classesTree.add(
                            ClassTreeNode.of(child, null, classHierarchy)
                    );
                }
            }
        });
        Map<String, Integer> depthByClassName = new HashMap<>();
        while (!classesTree.isEmpty()) {
            ClassTreeNode localRoot = classesTree.pop();
            depthByClassName.put(localRoot.name, localRoot.depth);
            List<ClassTreeNode> inheritors = localRoot.children;
            if (inheritors != null && !inheritors.isEmpty()) {
                classesTree.addAll(inheritors);
            }
        }

        return depthByClassName;
    }


    private static class ClassTreeNode {
        ClassTreeNode parent;
        List<ClassTreeNode> children;
        String name;
        Integer depth;

        public ClassTreeNode(ClassTreeNode parent, List<ClassTreeNode> children, String name) {
            this.parent = parent;
            this.children = children;
            this.name = name;
            this.depth = parent != null ? parent.depth + 1 : 0;
        }

        public static ClassTreeNode of(String name, ClassTreeNode parent, Map<String, List<String>> classHierarchy) {
            List<String> children = classHierarchy.get(name);
            ClassTreeNode nextParent = new ClassTreeNode(parent, null, name);
            if (children != null && !children.isEmpty()) {
                nextParent.children = children.stream().map(subName -> of(subName, nextParent, classHierarchy)).toList();
            }

            return nextParent;
        }

    }
}
