package com.abrar.classinspect;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DescriptorTest {

    @Test
    void primitives() {
        assertEquals("int", Descriptor.fieldType("I"));
        assertEquals("boolean", Descriptor.fieldType("Z"));
        assertEquals("byte", Descriptor.fieldType("B"));
        assertEquals("char", Descriptor.fieldType("C"));
        assertEquals("double", Descriptor.fieldType("D"));
        assertEquals("float", Descriptor.fieldType("F"));
        assertEquals("long", Descriptor.fieldType("J"));
        assertEquals("short", Descriptor.fieldType("S"));
        assertEquals("void", Descriptor.fieldType("V"));
    }

    @Test
    void objectTypesUseSimpleNameByDefault() {
        assertEquals("String", Descriptor.fieldType("Ljava/lang/String;"));
        assertEquals("Map", Descriptor.fieldType("Ljava/util/Map;"));
    }

    @Test
    void objectTypesKeepPackageWhenAsked() {
        assertEquals("java.lang.String", Descriptor.fieldType("Ljava/lang/String;", false));
        assertEquals("java.util.Map", Descriptor.fieldType("Ljava/util/Map;", false));
    }

    @Test
    void arrays() {
        assertEquals("int[]", Descriptor.fieldType("[I"));
        assertEquals("String[][]", Descriptor.fieldType("[[Ljava/lang/String;"));
        assertEquals("double[][][]", Descriptor.fieldType("[[[D"));
    }

    @Test
    void methodParameters() {
        assertEquals(List.of("String", "int"), Descriptor.methodParameters("(Ljava/lang/String;I)Z"));
        assertEquals(List.of(), Descriptor.methodParameters("()V"));
        assertEquals(List.of("long", "double", "String[]"),
                Descriptor.methodParameters("(JD[Ljava/lang/String;)V"));
    }

    @Test
    void methodReturnType() {
        assertEquals("boolean", Descriptor.methodReturnType("(Ljava/lang/String;I)Z"));
        assertEquals("void", Descriptor.methodReturnType("()V"));
        assertEquals("String[][]", Descriptor.methodReturnType("()[[Ljava/lang/String;"));
    }

    @Test
    void methodSignature() {
        assertEquals("greet(String, int) -> String",
                Descriptor.methodSignature("greet", "(Ljava/lang/String;I)Ljava/lang/String;"));
        assertEquals("run() -> void", Descriptor.methodSignature("run", "()V"));
    }

    @Test
    void rejectsEmptyDescriptor() {
        assertThrows(IllegalArgumentException.class, () -> Descriptor.fieldType(""));
        assertThrows(IllegalArgumentException.class, () -> Descriptor.fieldType(null));
    }

    @Test
    void rejectsUnknownTypeTag() {
        assertThrows(IllegalArgumentException.class, () -> Descriptor.fieldType("X"));
    }

    @Test
    void rejectsTrailingCharacters() {
        assertThrows(IllegalArgumentException.class, () -> Descriptor.fieldType("IJ"));
    }

    @Test
    void rejectsUnterminatedObjectType() {
        assertThrows(IllegalArgumentException.class, () -> Descriptor.fieldType("Ljava/lang/String"));
    }

    @Test
    void rejectsNonMethodDescriptor() {
        assertThrows(IllegalArgumentException.class, () -> Descriptor.methodParameters("I"));
        assertThrows(IllegalArgumentException.class, () -> Descriptor.methodReturnType("I"));
    }

    @Test
    void rejectsTruncatedMethodDescriptor() {
        assertThrows(IllegalArgumentException.class, () -> Descriptor.methodReturnType("(I"));
        assertThrows(IllegalArgumentException.class, () -> Descriptor.methodParameters("(Ljava/lang/String;"));
    }
}
