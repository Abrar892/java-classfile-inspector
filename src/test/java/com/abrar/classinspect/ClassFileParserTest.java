package com.abrar.classinspect;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClassFileParserTest {

    private static final String GREETER = """
            public class Greeter {
                public static final int MAX = 100;
                private String name;
                public double ratio = 2.5;
                public long big = 1234567890123L;
                public Greeter(String name) { this.name = name; }
                public String greet(String who) { return "Hello, " + who + ", I'm " + name; }
                private static int add(int a, int b) { return a + b; }
                public void runLater() { Runnable r = () -> System.out.println("hi"); r.run(); }
                public void risky() throws java.io.IOException { throw new java.io.IOException("boom"); }
            }
            """;

    private static final String SHAPE = """
            public interface Shape {
                double area();
                default String describe() { return "shape"; }
            }
            """;

    private static final String COLOR = """
            public enum Color { RED, GREEN, BLUE }
            """;

    private static final String BOX = """
            import java.util.List;
            public class Box<T> {
                private List<T> items;
                public List<T> items() { return items; }
            }
            """;

    @Test
    void parsesClassHeaderAndHierarchy(@TempDir Path dir) throws Exception {
        Path classFile = FixtureCompiler.compile(dir, "Greeter", GREETER);
        ClassFile cf = ClassFileParser.parse(classFile);

        assertEquals("Greeter", cf.className);
        assertEquals("java.lang.Object", cf.superClassName);
        assertEquals(61, cf.majorVersion, "compiled with JDK 17, so major must be 61");
        assertEquals("61.0 (Java 17)", cf.versionDescription());
        assertEquals("Greeter.java", cf.sourceFile);
        assertFalse(cf.isInterface());
        assertFalse(cf.isEnum());
        assertTrue(cf.interfaces.isEmpty());
        assertTrue(AccessFlags.classFlags(cf.accessFlags).contains("public"));
    }

    @Test
    void parsesFieldsWithTypesAndFlags(@TempDir Path dir) throws Exception {
        Path classFile = FixtureCompiler.compile(dir, "Greeter", GREETER);
        ClassFile cf = ClassFileParser.parse(classFile);

        assertEquals(4, cf.fields.size());
        ClassFile.FieldInfo max = findField(cf, "MAX");
        assertEquals("int", max.readableType());
        assertEquals(List.of("public", "static", "final"), AccessFlags.fieldFlags(max.accessFlags()));
        assertEquals("I", max.descriptor());

        assertEquals("String", findField(cf, "name").readableType());
        assertEquals(List.of("private"), AccessFlags.fieldFlags(findField(cf, "name").accessFlags()));
        assertEquals("double", findField(cf, "ratio").readableType());
        assertEquals("long", findField(cf, "big").readableType());
    }

    @Test
    void parsesMethodsWithSignaturesCodeAndExceptions(@TempDir Path dir) throws Exception {
        Path classFile = FixtureCompiler.compile(dir, "Greeter", GREETER);
        ClassFile cf = ClassFileParser.parse(classFile);

        ClassFile.MethodInfo greet = findMethod(cf, "greet");
        assertEquals("greet(String) -> String", greet.readableSignature());
        assertTrue(greet.hasCode());
        assertTrue(greet.codeLength() > 0);
        assertTrue(greet.maxStack() > 0);
        assertTrue(greet.maxLocals() > 0);

        ClassFile.MethodInfo add = findMethod(cf, "add");
        assertEquals("add(int, int) -> int", add.readableSignature());
        assertEquals(List.of("private", "static"), AccessFlags.methodFlags(add.accessFlags()));

        ClassFile.MethodInfo init = findMethod(cf, "<init>");
        assertEquals("<init>(String) -> void", init.readableSignature());

        ClassFile.MethodInfo risky = findMethod(cf, "risky");
        assertEquals(List.of("java.io.IOException"), risky.exceptions());

        // The lambda produces an invokedynamic entry and a synthetic method.
        assertTrue(cf.methods.stream().anyMatch(m -> m.name().startsWith("lambda$")));
        assertTrue(cf.constantPool.all().stream()
                .anyMatch(e -> e != null && e.tag == ConstantPool.Tag.INVOKE_DYNAMIC));
    }

    @Test
    void longAndDoubleOccupyTwoPoolSlots(@TempDir Path dir) throws Exception {
        Path classFile = FixtureCompiler.compile(dir, "Greeter", GREETER);
        ClassFile cf = ClassFileParser.parse(classFile);

        assertTrue(cf.constantPool.all().stream()
                .anyMatch(e -> e != null && e.tag == ConstantPool.Tag.LONG && e.longValue == 1234567890123L));
        assertTrue(cf.constantPool.all().stream()
                .anyMatch(e -> e != null && e.tag == ConstantPool.Tag.DOUBLE && e.doubleValue == 2.5));
        // The slot after each wide entry is null, so usable entries < raw list size.
        assertTrue(cf.constantPool.usableCount() < cf.constantPool.size());
        assertTrue(cf.constantPool.usableCount() > 0);
    }

    @Test
    void parsesInterfaceAndDefaultMethod(@TempDir Path dir) throws Exception {
        Path classFile = FixtureCompiler.compile(dir, "Shape", SHAPE);
        ClassFile cf = ClassFileParser.parse(classFile);

        assertTrue(cf.isInterface());
        ClassFile.MethodInfo area = findMethod(cf, "area");
        assertEquals("area() -> double", area.readableSignature());
        assertFalse(area.hasCode(), "abstract interface method has no Code attribute");
        ClassFile.MethodInfo describe = findMethod(cf, "describe");
        assertTrue(describe.hasCode(), "default method has a body");
    }

    @Test
    void parsesEnum(@TempDir Path dir) throws Exception {
        Path classFile = FixtureCompiler.compile(dir, "Color", COLOR);
        ClassFile cf = ClassFileParser.parse(classFile);

        assertTrue(cf.isEnum());
        assertEquals(List.of("RED", "GREEN", "BLUE"), cf.fields.stream()
                .filter(f -> f.descriptor().equals("LColor;"))
                .map(ClassFile.FieldInfo::name).toList());
    }

    @Test
    void parsesGenericSignatures(@TempDir Path dir) throws Exception {
        Path classFile = FixtureCompiler.compile(dir, "Box", BOX);
        ClassFile cf = ClassFileParser.parse(classFile);

        assertEquals("List", findField(cf, "items").readableType());
        assertNotNull(findField(cf, "items").genericSignature());
        assertTrue(findField(cf, "items").genericSignature().contains("TT"));
        assertNotNull(findMethod(cf, "items").genericSignature());
    }

    @Test
    void rejectsBadMagic() {
        byte[] junk = "this is not a class file".getBytes();
        assertThrows(ClassFileException.class, () -> ClassFileParser.parse(junk));
    }

    @Test
    void rejectsEmptyInput() {
        assertThrows(ClassFileException.class, () -> ClassFileParser.parse(new byte[0]));
    }

    @Test
    void rejectsTruncatedFile(@TempDir Path dir) throws Exception {
        Path classFile = FixtureCompiler.compile(dir, "Greeter", GREETER);
        byte[] bytes = Files.readAllBytes(classFile);
        byte[] truncated = Arrays.copyOf(bytes, 24); // header + part of the pool
        assertThrows(ClassFileException.class, () -> ClassFileParser.parse(truncated));
    }

    @Test
    void rejectsUnknownPoolTag() {
        // Magic + versions + pool count 2 + bogus tag 99.
        byte[] bytes = {
                (byte) 0xCA, (byte) 0xFE, (byte) 0xBA, (byte) 0xBE,
                0, 0, 0, 61, 0, 2, 99
        };
        assertThrows(ClassFileException.class, () -> ClassFileParser.parse(bytes));
    }

    @Test
    void parseMissingFileThrowsIoException(@TempDir Path dir) {
        assertThrows(IOException.class,
                () -> ClassFileParser.parse(dir.resolve("Nope.class")));
    }

    private static ClassFile.FieldInfo findField(ClassFile cf, String name) {
        return cf.fields.stream().filter(f -> f.name().equals(name)).findFirst()
                .orElseThrow(() -> new AssertionError("no field " + name));
    }

    private static ClassFile.MethodInfo findMethod(ClassFile cf, String name) {
        return cf.methods.stream().filter(m -> m.name().equals(name)).findFirst()
                .orElseThrow(() -> new AssertionError("no method " + name));
    }
}
