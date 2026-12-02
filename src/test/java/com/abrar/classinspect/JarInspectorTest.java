package com.abrar.classinspect;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JarInspectorTest {

    private static final String GREETER = """
            public class Greeter {
                public String greet(String who) { return "Hello, " + who; }
            }
            """;

    @Test
    void listsClassesAndSkipsNonClassEntries(@TempDir Path dir) throws Exception {
        Path classFile = FixtureCompiler.compile(dir, "Greeter", GREETER);
        Path jar = dir.resolve("demo.jar");
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar))) {
            out.putNextEntry(new JarEntry("Greeter.class"));
            out.write(Files.readAllBytes(classFile));
            out.closeEntry();
            out.putNextEntry(new JarEntry("README.txt"));
            out.write("hello".getBytes());
            out.closeEntry();
        }
        JarInspector.JarInfo info = JarInspector.inspect(jar);
        assertEquals(1, info.classes().size());
        JarInspector.JarClassEntry entry = info.classes().get(0);
        assertEquals("Greeter", entry.className());
        assertEquals(61, entry.majorVersion());
        assertTrue(entry.parsed());
        assertNull(info.mainClass());
    }

    @Test
    void readsMainClassFromManifest(@TempDir Path dir) throws Exception {
        Path classFile = FixtureCompiler.compile(dir, "Greeter", GREETER);
        Path jar = dir.resolve("demo.jar");
        Manifest manifest = new Manifest();
        manifest.getMainAttributes().putValue("Manifest-Version", "1.0");
        manifest.getMainAttributes().putValue("Main-Class", "Greeter");
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar), manifest)) {
            out.putNextEntry(new JarEntry("Greeter.class"));
            out.write(Files.readAllBytes(classFile));
            out.closeEntry();
        }
        assertEquals("Greeter", JarInspector.inspect(jar).mainClass());
    }

    @Test
    void unparsableClassEntryIsReportedNotThrown(@TempDir Path dir) throws Exception {
        Path jar = dir.resolve("bad.jar");
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar))) {
            out.putNextEntry(new JarEntry("Broken.class"));
            out.write("not a class file".getBytes());
            out.closeEntry();
        }
        JarInspector.JarInfo info = JarInspector.inspect(jar);
        assertEquals(1, info.classes().size());
        assertFalse(info.classes().get(0).parsed());
        assertTrue(info.classes().get(0).error().contains("not a class file"));
    }

    @Test
    void looksLikeZipDetectsArchiveMagic() {
        assertTrue(JarInspector.looksLikeZip(new byte[]{'P', 'K', 3, 4, 0, 0}));
        assertFalse(JarInspector.looksLikeZip(new byte[]{(byte) 0xCA, (byte) 0xFE, (byte) 0xBA, (byte) 0xBE}));
        assertFalse(JarInspector.looksLikeZip(new byte[0]));
    }
}
