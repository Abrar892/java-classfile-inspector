package com.abrar.classinspect;

import java.util.ArrayList;
import java.util.List;

/**
 * Turns JVM field and method descriptors into readable Java types.
 * Field descriptors are single types ("I", "Ljava/lang/String;", "[[D");
 * method descriptors are "(params)return" ("(Ljava/lang/String;I)Z").
 */
public final class Descriptor {

    private Descriptor() {
    }

    /** Readable form of a field descriptor, e.g. "[[Ljava/lang/String;" -> "String[][]". */
    public static String fieldType(String descriptor) {
        return fieldType(descriptor, true);
    }

    /** Readable form of a field descriptor; simple=false keeps package names. */
    public static String fieldType(String descriptor, boolean simple) {
        if (descriptor == null || descriptor.isEmpty()) {
            throw new IllegalArgumentException("empty descriptor");
        }
        Cursor cursor = new Cursor(descriptor);
        String type = parseType(cursor, simple);
        if (cursor.pos != descriptor.length()) {
            throw new IllegalArgumentException("trailing characters in descriptor: " + descriptor);
        }
        return type;
    }

    /** Parameter types of a method descriptor, in order. */
    public static List<String> methodParameters(String descriptor) {
        return methodParameters(descriptor, true);
    }

    /** Parameter types of a method descriptor; simple=false keeps package names. */
    public static List<String> methodParameters(String descriptor, boolean simple) {
        Cursor cursor = methodCursor(descriptor);
        List<String> params = new ArrayList<>();
        while (cursor.peek() != ')') {
            params.add(parseType(cursor, simple));
        }
        return params;
    }

    /** Return type of a method descriptor. */
    public static String methodReturnType(String descriptor) {
        return methodReturnType(descriptor, true);
    }

    /** Return type of a method descriptor; simple=false keeps package names. */
    public static String methodReturnType(String descriptor, boolean simple) {
        Cursor cursor = methodCursor(descriptor);
        while (cursor.peek() != ')') {
            parseType(cursor, simple);
        }
        cursor.pos++; // consume ')'
        return parseType(cursor, simple);
    }

    /**
     * Full readable signature, e.g. {@code greet(String, int) -> boolean}.
     * Constructors keep the name {@code <init>} rendered as the class name
     * by the caller; here the raw name is used as given.
     */
    public static String methodSignature(String name, String descriptor) {
        List<String> params = methodParameters(descriptor);
        String ret = methodReturnType(descriptor);
        return name + "(" + String.join(", ", params) + ") -> " + ret;
    }

    /** Cursor positioned just past the '(' of a method descriptor. */
    private static Cursor methodCursor(String descriptor) {
        if (descriptor == null || descriptor.isEmpty() || descriptor.charAt(0) != '(') {
            throw new IllegalArgumentException("not a method descriptor: " + descriptor);
        }
        Cursor cursor = new Cursor(descriptor);
        cursor.pos = 1; // consume '('
        return cursor;
    }

    private static String parseType(Cursor cursor, boolean simple) {
        if (cursor.pos >= cursor.text.length()) {
            throw new IllegalArgumentException("truncated descriptor: " + cursor.text);
        }
        char tag = cursor.text.charAt(cursor.pos++);
        return switch (tag) {
            case 'B' -> "byte";
            case 'C' -> "char";
            case 'D' -> "double";
            case 'F' -> "float";
            case 'I' -> "int";
            case 'J' -> "long";
            case 'S' -> "short";
            case 'Z' -> "boolean";
            case 'V' -> "void";
            case '[' -> parseType(cursor, simple) + "[]";
            case 'L' -> {
                int semi = cursor.text.indexOf(';', cursor.pos);
                if (semi < 0) {
                    throw new IllegalArgumentException("unterminated object type in descriptor: " + cursor.text);
                }
                String dotted = cursor.text.substring(cursor.pos, semi).replace('/', '.');
                cursor.pos = semi + 1;
                if (simple) {
                    int dot = dotted.lastIndexOf('.');
                    yield dot >= 0 ? dotted.substring(dot + 1) : dotted;
                }
                yield dotted;
            }
            default -> throw new IllegalArgumentException(
                    "unknown type tag '" + tag + "' in descriptor: " + cursor.text);
        };
    }

    private static final class Cursor {
        final String text;
        int pos;

        Cursor(String text) {
            this.text = text;
        }

        char peek() {
            if (pos >= text.length()) {
                throw new IllegalArgumentException("truncated descriptor: " + text);
            }
            return text.charAt(pos);
        }
    }
}
