package org.example;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.ToolProvider;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

abstract class MetricFixtures {
    @TempDir
    static Path classes;

    @TempDir
    Path temp;

    @BeforeAll
    static void compileFixtures() throws IOException {
        Path source = classes.resolve("Fixtures.java");
        Files.writeString(source, """
                interface WithCode { default int abs(int x) { return Math.abs(x); } }
                interface Left { int CONSTANT = 1; void run(); }
                interface Right { void run(); }
                interface Both extends Left, Right {}
                abstract class Root extends java.util.ArrayList<String> {
                    static int shared;
                    int x;
                    protected Number value() { return 1; }
                    private void hidden() {}
                    public static void helper() {}
                }
                abstract class Middle extends Root implements Both {}
                class Leaf extends Middle {
                    int x;
                    public void run() {}
                    public Integer value() { return 2; }
                    public void value(int n) {}
                    public void hidden() {}
                    public static void helper() {}
                    public int size() { return 0; }
                }
                class Empty {}
                record Point(int x, int y) {}
                enum Color { RED, BLUE }
                class Ops {
                    static int field;
                    static { field = Math.abs(-1); }
                    Ops() { field = 1; }
                    static void stores() {
                        int i = 1;
                        long l = 2;
                        float f = 3;
                        double d = 4;
                        Object ref = null;
                        i++;
                        field = i;
                    }
                    static String text(int n) { return "n=" + n; }
                    static int dense(int n) {
                        switch (n) {
                            case 0: case 1: case 2: case 3: return 1;
                            default: return 0;
                        }
                    }
                    static int sparse(int n) {
                        switch (n) {
                            case 5: case 10000: case 99999: return 1;
                            default: return 0;
                        }
                    }
                    static int choose(Object o) { return o == null ? 1 : 2; }
                }
                """);
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null,
                "--release", "17", "-proc:none", "-d", classes.toString(), source.toString()));
    }

    JarFile jar(String... names) throws IOException {
        Path path = Files.createTempFile(temp, "metrics-", ".jar");
        try (var out = new JarOutputStream(Files.newOutputStream(path))) {
            out.putNextEntry(new JarEntry("META-INF/"));
            out.closeEntry();
            out.putNextEntry(new JarEntry("notes.txt"));
            out.write(42);
            out.closeEntry();
            for (String name : names) {
                String file = name + ".class";
                out.putNextEntry(new JarEntry(file));
                Files.copy(classes.resolve(file), out);
                out.closeEntry();
            }
        }
        return new JarFile(path.toFile());
    }
}
