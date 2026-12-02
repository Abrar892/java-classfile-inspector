package com.abrar.classinspect;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Command-line entry point.
 *
 * <pre>
 *   classinspect inspect   &lt;file.class | file.jar&gt; [--json]
 *   classinspect version   &lt;file.class&gt; [--json]
 *   classinspect methods   &lt;file.class&gt; [--json]
 *   classinspect fields    &lt;file.class&gt; [--json]
 *   classinspect constants &lt;file.class&gt; [--json]
 *   classinspect jar       &lt;file.jar&gt; [--json]
 * </pre>
 *
 * Exit codes: 0 success, 1 usage error, 2 file or parse error.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        System.exit(run(args));
    }

    /** Runs the CLI; returns the process exit code. Kept separate from main() for tests. */
    public static int run(String[] args) {
        List<String> positional = new ArrayList<>();
        boolean json = false;
        for (String arg : args) {
            if ("--json".equals(arg)) {
                json = true;
            } else if (arg.startsWith("-")) {
                System.err.println("error: unknown option: " + arg);
                printUsage();
                return 1;
            } else {
                positional.add(arg);
            }
        }
        if (positional.size() != 2) {
            printUsage();
            return 1;
        }
        String command = positional.get(0);
        Path file = Path.of(positional.get(1));
        if (!isKnownCommand(command)) {
            System.err.println("error: unknown command: " + command);
            printUsage();
            return 1;
        }
        if (!Files.isRegularFile(file)) {
            System.err.println("error: no such file: " + file);
            return 2;
        }
        try {
            return switch (command) {
                case "inspect" -> inspect(file, json);
                case "version" -> version(file, json);
                case "methods" -> methods(file, json);
                case "fields" -> fields(file, json);
                case "constants" -> constants(file, json);
                case "jar" -> jar(file, json);
                default -> {
                    System.err.println("error: unknown command: " + command);
                    printUsage();
                    yield 1;
                }
            };
        } catch (IOException e) {
            System.err.println("error: could not read " + file + ": " + e.getMessage());
            return 2;
        } catch (ClassFileException e) {
            System.err.println("error: " + e.getMessage());
            return 2;
        }
    }

    private static boolean isKnownCommand(String command) {
        return switch (command) {
            case "inspect", "version", "methods", "fields", "constants", "jar" -> true;
            default -> false;
        };
    }

    private static int inspect(Path file, boolean json) throws IOException, ClassFileException {
        byte[] head = Files.readAllBytes(file);
        if (JarInspector.looksLikeZip(head)) {
            return jar(file, json);
        }
        ClassFile cf = ClassFileParser.parse(head);
        if (json) {
            System.out.println(ClassFileJson.toJson(cf));
            return 0;
        }
        StringBuilder out = new StringBuilder();
        out.append("Class: ").append(cf.className).append('\n');
        if (cf.sourceFile != null) {
            out.append("Source file: ").append(cf.sourceFile).append('\n');
        }
        out.append("Class file version: ").append(cf.versionDescription()).append('\n');
        out.append("Access: ").append(AccessFlags.describe(AccessFlags.classFlags(cf.accessFlags))).append('\n');
        out.append("Superclass: ").append(cf.superClassName == null ? "(none)" : cf.superClassName).append('\n');
        out.append("Interfaces: ").append(cf.interfaces.isEmpty() ? "(none)" : String.join(", ", cf.interfaces)).append('\n');
        out.append("Constant pool: ").append(cf.constantPool.usableCount()).append(" entries\n");
        out.append('\n');
        appendFields(out, cf);
        out.append('\n');
        appendMethods(out, cf);
        if (!cf.attributes.isEmpty()) {
            out.append('\n');
            out.append("Class attributes (").append(cf.attributes.size()).append("):\n");
            for (ClassFile.AttributeInfo attr : cf.attributes) {
                out.append("  ").append(attr.name()).append(" (").append(attr.length()).append(" bytes)\n");
            }
        }
        System.out.print(out);
        return 0;
    }

    private static int version(Path file, boolean json) throws IOException, ClassFileException {
        ClassFile cf = ClassFileParser.parse(file);
        if (json) {
            System.out.println("{\"className\": " + ClassFileJson.string(cf.className)
                    + ", \"majorVersion\": " + cf.majorVersion
                    + ", \"minorVersion\": " + cf.minorVersion
                    + ", \"javaVersion\": " + ClassFileJson.string(JavaVersion.name(cf.majorVersion)) + "}");
        } else {
            System.out.println(cf.className + ": class file version " + cf.versionDescription());
        }
        return 0;
    }

    private static int methods(Path file, boolean json) throws IOException, ClassFileException {
        ClassFile cf = ClassFileParser.parse(file);
        if (json) {
            System.out.println(ClassFileJson.methodsJson(cf));
            return 0;
        }
        StringBuilder out = new StringBuilder();
        appendMethods(out, cf);
        System.out.print(out);
        return 0;
    }

    private static int fields(Path file, boolean json) throws IOException, ClassFileException {
        ClassFile cf = ClassFileParser.parse(file);
        if (json) {
            System.out.println(ClassFileJson.fieldsJson(cf));
            return 0;
        }
        StringBuilder out = new StringBuilder();
        appendFields(out, cf);
        System.out.print(out);
        return 0;
    }

    private static int constants(Path file, boolean json) throws IOException, ClassFileException {
        ClassFile cf = ClassFileParser.parse(file);
        if (json) {
            System.out.println(ClassFileJson.constantsJson(cf));
            return 0;
        }
        StringBuilder out = new StringBuilder();
        out.append("Constant pool: ").append(cf.constantPool.usableCount()).append(" entries\n");
        List<ConstantPool.Entry> entries = cf.constantPool.all();
        for (int i = 1; i < entries.size(); i++) {
            ConstantPool.Entry entry = entries.get(i);
            if (entry == null) {
                continue; // second slot of a long/double
            }
            out.append(String.format("#%-4d %-22s %s%n", i,
                    entry.tag.name().toLowerCase().replace('_', ' '),
                    entry.display(cf.constantPool)));
        }
        System.out.print(out);
        return 0;
    }

    private static int jar(Path file, boolean json) throws IOException {
        JarInspector.JarInfo info = JarInspector.inspect(file);
        if (json) {
            System.out.println(ClassFileJson.jarToJson(info));
            return 0;
        }
        StringBuilder out = new StringBuilder();
        out.append("Archive: ").append(file.getFileName()).append('\n');
        if (info.mainClass() != null) {
            out.append("Main-Class: ").append(info.mainClass()).append('\n');
        }
        out.append("Classes: ").append(info.classes().size()).append('\n');
        for (JarInspector.JarClassEntry entry : info.classes()) {
            if (entry.parsed()) {
                out.append(String.format("  %-40s Java %-4s %6d bytes%n",
                        entry.className(), JavaVersion.name(entry.majorVersion()), entry.size()));
            } else {
                out.append("  ").append(entry.path()).append(" (unparsable: ").append(entry.error()).append(")\n");
            }
        }
        System.out.print(out);
        return 0;
    }

    private static void appendFields(StringBuilder out, ClassFile cf) {
        out.append("Fields (").append(cf.fields.size()).append("):\n");
        if (cf.fields.isEmpty()) {
            out.append("  (none)\n");
            return;
        }
        for (ClassFile.FieldInfo field : cf.fields) {
            out.append("  ")
                    .append(AccessFlags.describe(AccessFlags.fieldFlags(field.accessFlags())))
                    .append(' ').append(field.readableType())
                    .append(' ').append(field.name());
            if (field.genericSignature() != null) {
                out.append("  // ").append(field.genericSignature());
            }
            out.append('\n');
        }
    }

    private static void appendMethods(StringBuilder out, ClassFile cf) {
        out.append("Methods (").append(cf.methods.size()).append("):\n");
        if (cf.methods.isEmpty()) {
            out.append("  (none)\n");
            return;
        }
        for (ClassFile.MethodInfo method : cf.methods) {
            String name = "<init>".equals(method.name())
                    ? simpleName(cf.className) : method.name();
            out.append("  ")
                    .append(AccessFlags.describe(AccessFlags.methodFlags(method.accessFlags())))
                    .append(' ')
                    .append(Descriptor.methodSignature(name, method.descriptor()));
            if (method.hasCode()) {
                out.append("  [code: ").append(method.codeLength()).append(" bytes, max stack ")
                        .append(method.maxStack()).append(", max locals ").append(method.maxLocals()).append(']');
            }
            if (!method.exceptions().isEmpty()) {
                out.append(" throws ").append(String.join(", ", method.exceptions()));
            }
            if (method.genericSignature() != null) {
                out.append("  // ").append(method.genericSignature());
            }
            out.append('\n');
        }
    }

    private static String simpleName(String dotted) {
        int dot = dotted.lastIndexOf('.');
        return dot >= 0 ? dotted.substring(dot + 1) : dotted;
    }

    private static void printUsage() {
        System.err.println("""
                Usage: classinspect <command> <file> [--json]
                  inspect    <file.class|file.jar>  full summary (JARs are listed)
                  version    <file.class>           class-file version only
                  methods    <file.class>           method list with signatures
                  fields     <file.class>           field list with types
                  constants  <file.class>           constant-pool dump
                  jar        <file.jar>             list classes in a JAR
                Exit codes: 0 ok, 1 usage error, 2 file or parse error.""");
    }
}
