package org.example.util;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

import static org.example.services.scorers.impl.AverageOverrideScoreAnalyzerClass.ClassInfo;

public class EnrichAnalyzerUtil {

    private EnrichAnalyzerUtil() {
    }

    public static boolean isClassEntry(JarEntry entry) {
        String path = entry.getName();
        String file = path.substring(path.lastIndexOf('/') + 1);
        return file.endsWith(".class") && !file.equals("module-info.class")
                && !file.equals("package-info.class") && !path.startsWith("META-INF/versions/");
    }

    public static void enrichClasses(JarFile analyzedProject, ClassVisitor analyzer) {
        Enumeration<JarEntry> enumeration = analyzedProject.entries();

        while (enumeration.hasMoreElements()) {
            JarEntry entry = enumeration.nextElement();
            if (!isClassEntry(entry)) {
                continue;
            }
            try (var input = analyzedProject.getInputStream(entry)) {
                new ClassReader(input).accept(analyzer, 0);
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(entry.getName(), e);
            }
        }
    }

    public static List<ClassInfo> getAncestors(ClassInfo clazz, Map<String, ClassInfo> classes) {
        List<ClassInfo> ancestors = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        Deque<String> queue = new ArrayDeque<>();

        if (clazz.superName() != null) {
            queue.add(clazz.superName());
        }

        queue.addAll(clazz.interfaces());

        while (!queue.isEmpty()) {
            String name = queue.pop();

            if (!visited.add(name)) {
                continue;
            }

            ClassInfo ancestor = classes.get(name);

            if (ancestor == null) {
                continue;
            }

            ancestors.add(ancestor);

            if (ancestor.superName() != null) {
                queue.add(ancestor.superName());
            }

            queue.addAll(ancestor.interfaces());
        }

        return ancestors;
    }
}
