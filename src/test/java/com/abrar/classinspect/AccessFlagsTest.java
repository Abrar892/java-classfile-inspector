package com.abrar.classinspect;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AccessFlagsTest {

    @Test
    void classFlags() {
        assertEquals(List.of("public", "final", "super"),
                AccessFlags.classFlags(0x0001 | 0x0010 | 0x0020));
        assertEquals(List.of("public", "interface", "abstract"),
                AccessFlags.classFlags(0x0001 | 0x0200 | 0x0400));
        assertEquals(List.of("public", "final", "super", "enum"),
                AccessFlags.classFlags(0x0001 | 0x0010 | 0x0020 | 0x4000));
        assertEquals(List.of(), AccessFlags.classFlags(0));
    }

    @Test
    void fieldFlags() {
        assertEquals(List.of("private", "static", "final"),
                AccessFlags.fieldFlags(0x0002 | 0x0008 | 0x0010));
        assertEquals(List.of("public", "volatile"),
                AccessFlags.fieldFlags(0x0001 | 0x0040));
        assertEquals(List.of("protected", "transient"),
                AccessFlags.fieldFlags(0x0004 | 0x0080));
    }

    @Test
    void methodFlags() {
        assertEquals(List.of("public", "static"),
                AccessFlags.methodFlags(0x0001 | 0x0008));
        assertEquals(List.of("private", "synchronized", "native"),
                AccessFlags.methodFlags(0x0002 | 0x0020 | 0x0100));
        assertEquals(List.of("public", "abstract"),
                AccessFlags.methodFlags(0x0001 | 0x0400));
        assertEquals(List.of("public", "varargs"),
                AccessFlags.methodFlags(0x0001 | 0x0080));
    }

    @Test
    void describeFallsBackToPackagePrivate() {
        assertEquals("(package-private)", AccessFlags.describe(List.of()));
        assertEquals("public static", AccessFlags.describe(List.of("public", "static")));
    }
}
