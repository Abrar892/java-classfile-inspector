package com.abrar.classinspect;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JavaVersionTest {

    @Test
    void classicReleases() {
        assertEquals("1.1", JavaVersion.name(45));
        assertEquals("1.4", JavaVersion.name(48));
        assertEquals("5", JavaVersion.name(49));
        assertEquals("8", JavaVersion.name(52));
    }

    @Test
    void modernReleases() {
        assertEquals("11", JavaVersion.name(55));
        assertEquals("17", JavaVersion.name(61));
        assertEquals("21", JavaVersion.name(65));
        assertEquals("25", JavaVersion.name(69));
    }

    @Test
    void unknownVersionsAreLabelledNotCrashed() {
        assertEquals("pre-1.1", JavaVersion.name(44));
        assertTrue(JavaVersion.name(99).startsWith("future"));
    }

    @Test
    void describeIncludesMajorMinorAndRelease() {
        assertEquals("61.0 (Java 17)", JavaVersion.describe(61, 0));
        assertEquals("52.0 (Java 8)", JavaVersion.describe(52, 0));
    }
}
