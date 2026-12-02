package com.abrar.classinspect;

import java.util.List;

/** The parsed model of one JVM class file (JVMS §4). */
public final class ClassFile {

    /** One attribute: name plus raw length; structured detail lives on the owner. */
    public record AttributeInfo(String name, int length) {
    }

    public record FieldInfo(
            int accessFlags,
            String name,
            String descriptor,
            String genericSignature,
            List<AttributeInfo> attributes) {

        public String readableType() {
            return Descriptor.fieldType(descriptor);
        }
    }

    public record MethodInfo(
            int accessFlags,
            String name,
            String descriptor,
            String genericSignature,
            int maxStack,
            int maxLocals,
            int codeLength,
            List<String> exceptions,
            List<AttributeInfo> attributes) {

        /** True when the method has a Code attribute (i.e. it has a body). */
        public boolean hasCode() {
            return codeLength >= 0;
        }

        public String readableSignature() {
            return Descriptor.methodSignature(name, descriptor);
        }
    }

    public final int minorVersion;
    public final int majorVersion;
    public final int accessFlags;
    public final String className;
    public final String superClassName; // null for java.lang.Object
    public final List<String> interfaces;
    public final List<FieldInfo> fields;
    public final List<MethodInfo> methods;
    public final List<AttributeInfo> attributes;
    public final String sourceFile; // null when no SourceFile attribute
    public final ConstantPool constantPool;

    public ClassFile(int minorVersion, int majorVersion, int accessFlags,
                     String className, String superClassName,
                     List<String> interfaces,
                     List<FieldInfo> fields, List<MethodInfo> methods,
                     List<AttributeInfo> attributes, String sourceFile,
                     ConstantPool constantPool) {
        this.minorVersion = minorVersion;
        this.majorVersion = majorVersion;
        this.accessFlags = accessFlags;
        this.className = className;
        this.superClassName = superClassName;
        this.interfaces = List.copyOf(interfaces);
        this.fields = List.copyOf(fields);
        this.methods = List.copyOf(methods);
        this.attributes = List.copyOf(attributes);
        this.sourceFile = sourceFile;
        this.constantPool = constantPool;
    }

    /** True for interfaces, annotations, and enums (all carry ACC_INTERFACE or ACC_ENUM). */
    public boolean isInterface() {
        return (accessFlags & AccessFlags.ACC_INTERFACE) != 0;
    }

    public boolean isEnum() {
        return (accessFlags & AccessFlags.ACC_ENUM) != 0;
    }

    public boolean isAnnotation() {
        return (accessFlags & AccessFlags.ACC_ANNOTATION) != 0;
    }

    public String versionDescription() {
        return JavaVersion.describe(majorVersion, minorVersion);
    }
}
