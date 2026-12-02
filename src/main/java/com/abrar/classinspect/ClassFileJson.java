package com.abrar.classinspect;

import java.util.List;
import java.util.stream.Collectors;

/** Minimal hand-rolled JSON rendering for class-file models (no dependencies). */
public final class ClassFileJson {

    private ClassFileJson() {
    }

    public static String escape(String value) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                case '\b' -> out.append("\\b");
                case '\f' -> out.append("\\f");
                default -> {
                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        return out.toString();
    }

    public static String string(String value) {
        return value == null ? "null" : "\"" + escape(value) + "\"";
    }

    private static String stringList(List<String> values) {
        return "[" + values.stream().map(ClassFileJson::string).collect(Collectors.joining(", ")) + "]";
    }

    private static String fieldJson(ClassFile.FieldInfo f) {
        return "{\"name\": " + string(f.name())
                + ", \"descriptor\": " + string(f.descriptor())
                + ", \"type\": " + string(f.readableType())
                + ", \"accessFlags\": " + stringList(AccessFlags.fieldFlags(f.accessFlags()))
                + "}";
    }

    private static String methodJson(ClassFile.MethodInfo m) {
        return "{\"name\": " + string(m.name())
                + ", \"descriptor\": " + string(m.descriptor())
                + ", \"signature\": " + string(m.readableSignature())
                + ", \"accessFlags\": " + stringList(AccessFlags.methodFlags(m.accessFlags()))
                + ", \"maxStack\": " + m.maxStack()
                + ", \"maxLocals\": " + m.maxLocals()
                + ", \"codeLength\": " + m.codeLength()
                + ", \"exceptions\": " + stringList(m.exceptions())
                + "}";
    }

    /** Only the field list, as a JSON object. */
    public static String fieldsJson(ClassFile cf) {
        return "{\"className\": " + string(cf.className) + ", \"fields\": ["
                + cf.fields.stream().map(ClassFileJson::fieldJson).collect(Collectors.joining(", "))
                + "]}";
    }

    /** Only the method list, as a JSON object. */
    public static String methodsJson(ClassFile cf) {
        return "{\"className\": " + string(cf.className) + ", \"methods\": ["
                + cf.methods.stream().map(ClassFileJson::methodJson).collect(Collectors.joining(", "))
                + "]}";
    }

    /** The constant pool, as a JSON object. */
    public static String constantsJson(ClassFile cf) {
        StringBuilder out = new StringBuilder();
        out.append("{\"className\": ").append(string(cf.className))
                .append(", \"constantPoolEntries\": ").append(cf.constantPool.usableCount())
                .append(", \"constants\": [");
        List<ConstantPool.Entry> entries = cf.constantPool.all();
        boolean first = true;
        for (int i = 1; i < entries.size(); i++) {
            ConstantPool.Entry entry = entries.get(i);
            if (entry == null) {
                continue; // second slot of a long/double
            }
            if (!first) out.append(", ");
            first = false;
            out.append("{\"index\": ").append(i)
                    .append(", \"tag\": ").append(string(entry.tag.name().toLowerCase()))
                    .append(", \"value\": ").append(string(entry.display(cf.constantPool)))
                    .append("}");
        }
        out.append("]}");
        return out.toString();
    }

    /** Full class file as a JSON object. */
    public static String toJson(ClassFile cf) {
        StringBuilder out = new StringBuilder();
        out.append("{\n");
        out.append("  \"className\": ").append(string(cf.className)).append(",\n");
        out.append("  \"superClass\": ").append(string(cf.superClassName)).append(",\n");
        out.append("  \"majorVersion\": ").append(cf.majorVersion).append(",\n");
        out.append("  \"minorVersion\": ").append(cf.minorVersion).append(",\n");
        out.append("  \"javaVersion\": ").append(string(JavaVersion.name(cf.majorVersion))).append(",\n");
        out.append("  \"accessFlags\": ").append(stringList(AccessFlags.classFlags(cf.accessFlags))).append(",\n");
        out.append("  \"interfaces\": ").append(stringList(cf.interfaces)).append(",\n");
        out.append("  \"sourceFile\": ").append(string(cf.sourceFile)).append(",\n");
        out.append("  \"constantPoolEntries\": ").append(cf.constantPool.usableCount()).append(",\n");
        out.append("  \"fields\": [");
        for (int i = 0; i < cf.fields.size(); i++) {
            if (i > 0) out.append(", ");
            out.append(fieldJson(cf.fields.get(i)));
        }
        out.append("],\n");
        out.append("  \"methods\": [");
        for (int i = 0; i < cf.methods.size(); i++) {
            if (i > 0) out.append(", ");
            out.append(methodJson(cf.methods.get(i)));
        }
        out.append("]\n}");
        return out.toString();
    }

    /** A JAR listing as a JSON object. */
    public static String jarToJson(JarInspector.JarInfo info) {
        StringBuilder out = new StringBuilder();
        out.append("{\n");
        out.append("  \"mainClass\": ").append(string(info.mainClass())).append(",\n");
        out.append("  \"classes\": [");
        for (int i = 0; i < info.classes().size(); i++) {
            JarInspector.JarClassEntry entry = info.classes().get(i);
            if (i > 0) out.append(", ");
            out.append("{\"path\": ").append(string(entry.path()))
                    .append(", \"size\": ").append(entry.size())
                    .append(", \"majorVersion\": ").append(entry.majorVersion())
                    .append(", \"javaVersion\": ")
                    .append(entry.parsed() ? string(JavaVersion.name(entry.majorVersion())) : "null")
                    .append(", \"className\": ").append(string(entry.className()))
                    .append(", \"error\": ").append(string(entry.error()))
                    .append("}");
        }
        out.append("]\n}");
        return out.toString();
    }
}
