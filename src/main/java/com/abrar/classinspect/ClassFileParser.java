package com.abrar.classinspect;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Parses a JVM class file (JVMS §4) into a {@link ClassFile} model.
 * Reads the file strictly in order — header, constant pool, flags, hierarchy,
 * fields, methods, attributes — and fails with a {@link ClassFileException}
 * on a bad magic number, truncation, or an unknown constant-pool tag.
 * Attribute bodies are skipped except for the ones this tool understands:
 * Code (stack/locals/code length), Exceptions, SourceFile, and Signature.
 */
public final class ClassFileParser {

    private static final int MAGIC = 0xCAFEBABE;

    private ClassFileParser() {
    }

    /** Parse a class file from disk. */
    public static ClassFile parse(Path path) throws IOException, ClassFileException {
        return parse(Files.readAllBytes(path));
    }

    /** Parse a class file from its raw bytes. */
    public static ClassFile parse(byte[] bytes) throws ClassFileException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes));
        try {
            int magic = in.readInt();
            if (magic != MAGIC) {
                throw new ClassFileException(String.format(
                        "not a class file: bad magic 0x%08X (expected 0xCAFEBABE)", magic));
            }
            int minor = in.readUnsignedShort();
            int major = in.readUnsignedShort();
            ConstantPool pool = readConstantPool(in);
            int accessFlags = in.readUnsignedShort();
            int thisClass = in.readUnsignedShort();
            int superClass = in.readUnsignedShort();
            String className = pool.className(thisClass);
            String superName = superClass == 0 ? null : pool.className(superClass);

            int interfaceCount = in.readUnsignedShort();
            List<String> interfaces = new ArrayList<>();
            for (int i = 0; i < interfaceCount; i++) {
                interfaces.add(pool.className(in.readUnsignedShort()));
            }

            List<ClassFile.FieldInfo> fields = readFields(in, pool);
            List<ClassFile.MethodInfo> methods = readMethods(in, pool);
            ClassAttributes classAttrs = readClassAttributes(in, pool);

            return new ClassFile(minor, major, accessFlags, className, superName,
                    interfaces, fields, methods, classAttrs.attributes(),
                    classAttrs.sourceFile(), pool);
        } catch (EOFException e) {
            throw new ClassFileException("truncated class file: unexpected end of data", e);
        } catch (IOException e) {
            throw new ClassFileException("could not read class file: " + e.getMessage(), e);
        }
    }

    private static ConstantPool readConstantPool(DataInputStream in) throws IOException, ClassFileException {
        int count = in.readUnsignedShort();
        if (count < 1) {
            throw new ClassFileException("invalid constant pool count: " + count);
        }
        ConstantPool pool = new ConstantPool();
        pool.add(null); // index 0 is unused
        for (int i = 1; i < count; i++) {
            int tag = in.readUnsignedByte();
            switch (tag) {
                case 1 -> pool.add(ConstantPool.Entry.utf8(in.readUTF()));
                case 3 -> pool.add(ConstantPool.Entry.integer(in.readInt()));
                case 4 -> pool.add(ConstantPool.Entry.floatValue(in.readFloat()));
                case 5 -> {
                    pool.add(ConstantPool.Entry.longValue(in.readLong()));
                    pool.addGap();
                    i++; // long occupies two slots
                }
                case 6 -> {
                    pool.add(ConstantPool.Entry.doubleValue(in.readDouble()));
                    pool.addGap();
                    i++; // double occupies two slots
                }
                case 7 -> pool.add(ConstantPool.Entry.single(ConstantPool.Tag.CLASS, in.readUnsignedShort()));
                case 8 -> pool.add(ConstantPool.Entry.single(ConstantPool.Tag.STRING, in.readUnsignedShort()));
                case 9 -> pool.add(ConstantPool.Entry.ref(ConstantPool.Tag.FIELD_REF,
                        in.readUnsignedShort(), in.readUnsignedShort()));
                case 10 -> pool.add(ConstantPool.Entry.ref(ConstantPool.Tag.METHOD_REF,
                        in.readUnsignedShort(), in.readUnsignedShort()));
                case 11 -> pool.add(ConstantPool.Entry.ref(ConstantPool.Tag.INTERFACE_METHOD_REF,
                        in.readUnsignedShort(), in.readUnsignedShort()));
                case 12 -> pool.add(ConstantPool.Entry.ref(ConstantPool.Tag.NAME_AND_TYPE,
                        in.readUnsignedShort(), in.readUnsignedShort()));
                case 15 -> pool.add(ConstantPool.Entry.methodHandle(
                        in.readUnsignedByte(), in.readUnsignedShort()));
                case 16 -> pool.add(ConstantPool.Entry.single(ConstantPool.Tag.METHOD_TYPE,
                        in.readUnsignedShort()));
                case 17 -> pool.add(ConstantPool.Entry.ref(ConstantPool.Tag.DYNAMIC,
                        in.readUnsignedShort(), in.readUnsignedShort()));
                case 18 -> pool.add(ConstantPool.Entry.ref(ConstantPool.Tag.INVOKE_DYNAMIC,
                        in.readUnsignedShort(), in.readUnsignedShort()));
                case 19 -> pool.add(ConstantPool.Entry.single(ConstantPool.Tag.MODULE,
                        in.readUnsignedShort()));
                case 20 -> pool.add(ConstantPool.Entry.single(ConstantPool.Tag.PACKAGE,
                        in.readUnsignedShort()));
                default -> throw new ClassFileException(
                        "unknown constant pool tag " + tag + " at index " + i);
            }
        }
        return pool;
    }

    private static List<ClassFile.FieldInfo> readFields(DataInputStream in, ConstantPool pool)
            throws IOException, ClassFileException {
        int count = in.readUnsignedShort();
        List<ClassFile.FieldInfo> fields = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int access = in.readUnsignedShort();
            String name = pool.utf8(in.readUnsignedShort());
            String descriptor = pool.utf8(in.readUnsignedShort());
            MemberAttributes attrs = readMemberAttributes(in, pool);
            fields.add(new ClassFile.FieldInfo(access, name, descriptor,
                    attrs.signature(), attrs.attributes()));
        }
        return fields;
    }

    private static List<ClassFile.MethodInfo> readMethods(DataInputStream in, ConstantPool pool)
            throws IOException, ClassFileException {
        int count = in.readUnsignedShort();
        List<ClassFile.MethodInfo> methods = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int access = in.readUnsignedShort();
            String name = pool.utf8(in.readUnsignedShort());
            String descriptor = pool.utf8(in.readUnsignedShort());
            MemberAttributes attrs = readMemberAttributes(in, pool);
            methods.add(new ClassFile.MethodInfo(access, name, descriptor,
                    attrs.signature(), attrs.maxStack(), attrs.maxLocals(),
                    attrs.codeLength(), attrs.exceptions(), attrs.attributes()));
        }
        return methods;
    }

    /** Attributes of one field or method; parses Code, Exceptions, Signature. */
    private static MemberAttributes readMemberAttributes(DataInputStream in, ConstantPool pool)
            throws IOException, ClassFileException {
        int count = in.readUnsignedShort();
        List<ClassFile.AttributeInfo> attributes = new ArrayList<>();
        String signature = null;
        int maxStack = -1;
        int maxLocals = -1;
        int codeLength = -1;
        List<String> exceptions = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String name = pool.utf8(in.readUnsignedShort());
            int length = in.readInt();
            if (length < 0) {
                throw new ClassFileException("negative attribute length for " + name);
            }
            byte[] body = in.readNBytes(length);
            if (body.length != length) {
                throw new ClassFileException("truncated attribute " + name);
            }
            attributes.add(new ClassFile.AttributeInfo(name, length));
            DataInputStream attr = new DataInputStream(new ByteArrayInputStream(body));
            switch (name) {
                case "Code" -> {
                    maxStack = attr.readUnsignedShort();
                    maxLocals = attr.readUnsignedShort();
                    codeLength = attr.readInt();
                }
                case "Exceptions" -> {
                    int exceptionCount = attr.readUnsignedShort();
                    for (int j = 0; j < exceptionCount; j++) {
                        exceptions.add(pool.className(attr.readUnsignedShort()));
                    }
                }
                case "Signature" -> signature = pool.utf8(attr.readUnsignedShort());
                default -> {
                    // Other attributes (LineNumberTable, annotations, ...) are
                    // reported by name and length only; their bodies are skipped.
                }
            }
        }
        return new MemberAttributes(attributes, signature, maxStack, maxLocals, codeLength, exceptions);
    }

    private record MemberAttributes(List<ClassFile.AttributeInfo> attributes, String signature,
                                    int maxStack, int maxLocals, int codeLength,
                                    List<String> exceptions) {
    }

    private static ClassAttributes readClassAttributes(DataInputStream in, ConstantPool pool)
            throws IOException, ClassFileException {
        int count = in.readUnsignedShort();
        List<ClassFile.AttributeInfo> attributes = new ArrayList<>();
        String sourceFile = null;
        for (int i = 0; i < count; i++) {
            String name = pool.utf8(in.readUnsignedShort());
            int length = in.readInt();
            if (length < 0) {
                throw new ClassFileException("negative attribute length for " + name);
            }
            byte[] body = in.readNBytes(length);
            if (body.length != length) {
                throw new ClassFileException("truncated attribute " + name);
            }
            attributes.add(new ClassFile.AttributeInfo(name, length));
            if ("SourceFile".equals(name)) {
                DataInputStream attr = new DataInputStream(new ByteArrayInputStream(body));
                sourceFile = pool.utf8(attr.readUnsignedShort());
            }
        }
        return new ClassAttributes(attributes, sourceFile);
    }

    private record ClassAttributes(List<ClassFile.AttributeInfo> attributes, String sourceFile) {
    }
}
