package com.abrar.classinspect;

/**
 * Maps a class-file major version to the Java release that introduced it.
 * The mapping follows the JVM specification: major 45 is Java 1.1, and each
 * release since Java 5 bumps the major version by one.
 */
public final class JavaVersion {

    private JavaVersion() {
    }

    /** Human-readable release for a class-file major version, e.g. "17". */
    public static String name(int majorVersion) {
        return switch (majorVersion) {
            case 45 -> "1.1";
            case 46 -> "1.2";
            case 47 -> "1.3";
            case 48 -> "1.4";
            case 49 -> "5";
            case 50 -> "6";
            case 51 -> "7";
            case 52 -> "8";
            case 53 -> "9";
            case 54 -> "10";
            case 55 -> "11";
            case 56 -> "12";
            case 57 -> "13";
            case 58 -> "14";
            case 59 -> "15";
            case 60 -> "16";
            case 61 -> "17";
            case 62 -> "18";
            case 63 -> "19";
            case 64 -> "20";
            case 65 -> "21";
            case 66 -> "22";
            case 67 -> "23";
            case 68 -> "24";
            case 69 -> "25";
            default -> majorVersion < 45 ? "pre-1.1" : "future (major " + majorVersion + ")";
        };
    }

    /** Full version string, e.g. "61.0 (Java 17)". */
    public static String describe(int majorVersion, int minorVersion) {
        return majorVersion + "." + minorVersion + " (Java " + name(majorVersion) + ")";
    }
}
