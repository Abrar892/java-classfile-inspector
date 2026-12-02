package com.abrar.classinspect;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MainTest {

    private static final String GREETER = """
            public class Greeter {
                public static final int MAX = 100;
                private String name;
                public Greeter(String name) { this.name = name; }
                public String greet(String who) { return "Hello, " + who; }
            }
            """;

    private final ByteArrayOutputStream capturedOut = new ByteArrayOutputStream();
    private final ByteArrayOutputStream capturedErr = new ByteArrayOutputStream();
    private PrintStream originalOut;
    private PrintStream originalErr;

    @BeforeEach
    void captureStreams() {
        originalOut = System.out;
        originalErr = System.err;
        System.setOut(new PrintStream(capturedOut));
        System.setErr(new PrintStream(capturedErr));
    }

    @AfterEach
    void restoreStreams() {
        System.setOut(originalOut);
        System.setErr(originalErr);
    }

    @Test
    void inspectPrintsSummary(@TempDir Path dir) throws Exception {
        Path classFile = FixtureCompiler.compile(dir, "Greeter", GREETER);
        assertEquals(0, Main.run(new String[]{"inspect", classFile.toString()}));
        String out = capturedOut.toString();
        assertTrue(out.contains("Class: Greeter"));
        assertTrue(out.contains("61.0 (Java 17)"));
        assertTrue(out.contains("greet(String) -> String"));
        assertTrue(out.contains("int MAX"));
        assertTrue(out.contains("Source file: Greeter.java"));
    }

    @Test
    void inspectJson(@TempDir Path dir) throws Exception {
        Path classFile = FixtureCompiler.compile(dir, "Greeter", GREETER);
        assertEquals(0, Main.run(new String[]{"inspect", classFile.toString(), "--json"}));
        String out = capturedOut.toString();
        assertTrue(out.contains("\"className\": \"Greeter\""));
        assertTrue(out.contains("\"majorVersion\": 61"));
        assertTrue(out.contains("\"signature\": \"greet(String) -> String\""));
    }

    @Test
    void versionCommand(@TempDir Path dir) throws Exception {
        Path classFile = FixtureCompiler.compile(dir, "Greeter", GREETER);
        assertEquals(0, Main.run(new String[]{"version", classFile.toString()}));
        assertTrue(capturedOut.toString().contains("Greeter: class file version 61.0 (Java 17)"));
    }

    @Test
    void methodsAndFieldsCommands(@TempDir Path dir) throws Exception {
        Path classFile = FixtureCompiler.compile(dir, "Greeter", GREETER);
        assertEquals(0, Main.run(new String[]{"methods", classFile.toString()}));
        assertTrue(capturedOut.toString().contains("greet(String) -> String"));

        capturedOut.reset();
        assertEquals(0, Main.run(new String[]{"fields", classFile.toString()}));
        assertTrue(capturedOut.toString().contains("int MAX"));
    }

    @Test
    void constantsCommand(@TempDir Path dir) throws Exception {
        Path classFile = FixtureCompiler.compile(dir, "Greeter", GREETER);
        assertEquals(0, Main.run(new String[]{"constants", classFile.toString()}));
        String out = capturedOut.toString();
        assertTrue(out.contains("utf8"));
        assertTrue(out.contains("\"Greeter\""));
    }

    @Test
    void inspectOnJarListsClasses(@TempDir Path dir) throws Exception {
        Path classFile = FixtureCompiler.compile(dir, "Greeter", GREETER);
        Path jar = dir.resolve("demo.jar");
        Manifest manifest = new Manifest();
        manifest.getMainAttributes().putValue("Manifest-Version", "1.0");
        manifest.getMainAttributes().putValue("Main-Class", "Greeter");
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar), manifest)) {
            out.putNextEntry(new JarEntry("Greeter.class"));
            out.write(Files.readAllBytes(classFile));
            out.closeEntry();
            out.putNextEntry(new JarEntry("README.txt"));
            out.write("hello".getBytes());
            out.closeEntry();
        }
        assertEquals(0, Main.run(new String[]{"inspect", jar.toString()}));
        String outText = capturedOut.toString();
        assertTrue(outText.contains("Main-Class: Greeter"));
        assertTrue(outText.contains("Greeter"));
        assertTrue(outText.contains("Java 17"));
    }

    @Test
    void usageErrorsReturnOne() {
        assertEquals(1, Main.run(new String[]{}));
        assertEquals(1, Main.run(new String[]{"inspect"}));
        assertEquals(1, Main.run(new String[]{"bogus", "x.class"}));
        assertEquals(1, Main.run(new String[]{"inspect", "x.class", "--nope"}));
    }

    @Test
    void missingFileReturnsTwo(@TempDir Path dir) {
        assertEquals(2, Main.run(new String[]{"inspect", dir.resolve("Nope.class").toString()}));
    }

    @Test
    void nonClassFileReturnsTwo(@TempDir Path dir) throws Exception {
        Path text = dir.resolve("note.txt");
        Files.writeString(text, "hello");
        assertEquals(2, Main.run(new String[]{"inspect", text.toString()}));
        assertTrue(capturedErr.toString().contains("not a class file"));
    }
}
