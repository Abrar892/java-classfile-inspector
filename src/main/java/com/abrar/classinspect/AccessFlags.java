package com.abrar.classinspect;

import java.util.ArrayList;
import java.util.List;

/** Decodes the access-flag bitmasks of classes, fields, and methods (JVMS §4.1–§4.6). */
public final class AccessFlags {

    // Class flags
    public static final int ACC_PUBLIC = 0x0001;
    public static final int ACC_FINAL = 0x0010;
    public static final int ACC_SUPER = 0x0020;
    public static final int ACC_INTERFACE = 0x0200;
    public static final int ACC_ABSTRACT = 0x0400;
    public static final int ACC_SYNTHETIC = 0x1000;
    public static final int ACC_ANNOTATION = 0x2000;
    public static final int ACC_ENUM = 0x4000;
    public static final int ACC_MODULE = 0x8000;

    // Field flags
    public static final int ACC_PRIVATE = 0x0002;
    public static final int ACC_PROTECTED = 0x0004;
    public static final int ACC_STATIC = 0x0008;
    public static final int ACC_VOLATILE = 0x0040;
    public static final int ACC_TRANSIENT = 0x0080;

    // Method flags
    public static final int ACC_SYNCHRONIZED = 0x0020;
    public static final int ACC_BRIDGE = 0x0040;
    public static final int ACC_VARARGS = 0x0080;
    public static final int ACC_NATIVE = 0x0100;
    public static final int ACC_STRICT = 0x0800;

    private AccessFlags() {
    }

    /** Flags of a class, interface, enum, annotation, or module. */
    public static List<String> classFlags(int flags) {
        List<String> out = new ArrayList<>();
        if ((flags & ACC_PUBLIC) != 0) out.add("public");
        if ((flags & ACC_FINAL) != 0) out.add("final");
        if ((flags & ACC_SUPER) != 0) out.add("super");
        if ((flags & ACC_INTERFACE) != 0) out.add("interface");
        if ((flags & ACC_ABSTRACT) != 0) out.add("abstract");
        if ((flags & ACC_SYNTHETIC) != 0) out.add("synthetic");
        if ((flags & ACC_ANNOTATION) != 0) out.add("annotation");
        if ((flags & ACC_ENUM) != 0) out.add("enum");
        if ((flags & ACC_MODULE) != 0) out.add("module");
        return out;
    }

    /** Flags of a field. */
    public static List<String> fieldFlags(int flags) {
        List<String> out = new ArrayList<>();
        if ((flags & ACC_PUBLIC) != 0) out.add("public");
        if ((flags & ACC_PRIVATE) != 0) out.add("private");
        if ((flags & ACC_PROTECTED) != 0) out.add("protected");
        if ((flags & ACC_STATIC) != 0) out.add("static");
        if ((flags & ACC_FINAL) != 0) out.add("final");
        if ((flags & ACC_VOLATILE) != 0) out.add("volatile");
        if ((flags & ACC_TRANSIENT) != 0) out.add("transient");
        if ((flags & ACC_SYNTHETIC) != 0) out.add("synthetic");
        if ((flags & ACC_ENUM) != 0) out.add("enum");
        return out;
    }

    /** Flags of a method. */
    public static List<String> methodFlags(int flags) {
        List<String> out = new ArrayList<>();
        if ((flags & ACC_PUBLIC) != 0) out.add("public");
        if ((flags & ACC_PRIVATE) != 0) out.add("private");
        if ((flags & ACC_PROTECTED) != 0) out.add("protected");
        if ((flags & ACC_STATIC) != 0) out.add("static");
        if ((flags & ACC_FINAL) != 0) out.add("final");
        if ((flags & ACC_SYNCHRONIZED) != 0) out.add("synchronized");
        if ((flags & ACC_BRIDGE) != 0) out.add("bridge");
        if ((flags & ACC_VARARGS) != 0) out.add("varargs");
        if ((flags & ACC_NATIVE) != 0) out.add("native");
        if ((flags & ACC_ABSTRACT) != 0) out.add("abstract");
        if ((flags & ACC_STRICT) != 0) out.add("strictfp");
        if ((flags & ACC_SYNTHETIC) != 0) out.add("synthetic");
        return out;
    }

    /** Space-joined flag list; "(package-private)" when the list is empty. */
    public static String describe(List<String> flags) {
        return flags.isEmpty() ? "(package-private)" : String.join(" ", flags);
    }
}
