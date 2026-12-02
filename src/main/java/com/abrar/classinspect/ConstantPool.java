package com.abrar.classinspect;

import java.util.ArrayList;
import java.util.List;

/**
 * The constant pool of a class file (JVMS §4.4). Entries are 1-based, as in
 * the file format; index 0 is unused and the slot after a {@code long} or
 * {@code double} entry is unusable, so both are stored as {@code null}.
 */
public final class ConstantPool {

    public enum Tag {
        UTF8, INTEGER, FLOAT, LONG, DOUBLE, CLASS, STRING,
        FIELD_REF, METHOD_REF, INTERFACE_METHOD_REF, NAME_AND_TYPE,
        METHOD_HANDLE, METHOD_TYPE, DYNAMIC, INVOKE_DYNAMIC, MODULE, PACKAGE
    }

    /** One pool entry. Only the fields relevant to its tag are set. */
    public static final class Entry {
        public final Tag tag;
        public final String utf8;
        public final int intValue;
        public final float floatValue;
        public final long longValue;
        public final double doubleValue;
        public final int index1;
        public final int index2;
        public final int handleKind;

        private Entry(Tag tag, String utf8, int intValue, float floatValue,
                      long longValue, double doubleValue,
                      int index1, int index2, int handleKind) {
            this.tag = tag;
            this.utf8 = utf8;
            this.intValue = intValue;
            this.floatValue = floatValue;
            this.longValue = longValue;
            this.doubleValue = doubleValue;
            this.index1 = index1;
            this.index2 = index2;
            this.handleKind = handleKind;
        }

        public static Entry utf8(String value) {
            return new Entry(Tag.UTF8, value, 0, 0, 0, 0, 0, 0, 0);
        }

        public static Entry integer(int value) {
            return new Entry(Tag.INTEGER, null, value, 0, 0, 0, 0, 0, 0);
        }

        public static Entry floatValue(float value) {
            return new Entry(Tag.FLOAT, null, 0, value, 0, 0, 0, 0, 0);
        }

        public static Entry longValue(long value) {
            return new Entry(Tag.LONG, null, 0, 0, value, 0, 0, 0, 0);
        }

        public static Entry doubleValue(double value) {
            return new Entry(Tag.DOUBLE, null, 0, 0, 0, value, 0, 0, 0);
        }

        public static Entry ref(Tag tag, int index1, int index2) {
            return new Entry(tag, null, 0, 0, 0, 0, index1, index2, 0);
        }

        public static Entry single(Tag tag, int index1) {
            return new Entry(tag, null, 0, 0, 0, 0, index1, 0, 0);
        }

        public static Entry methodHandle(int kind, int referenceIndex) {
            return new Entry(Tag.METHOD_HANDLE, null, 0, 0, 0, 0, referenceIndex, 0, kind);
        }

        /** Short display value, used by the constants listing. */
        public String display(ConstantPool pool) {
            return switch (tag) {
                case UTF8 -> "\"" + utf8 + "\"";
                case INTEGER -> Integer.toString(intValue);
                case FLOAT -> Float.toString(floatValue) + "f";
                case LONG -> longValue + "L";
                case DOUBLE -> Double.toString(doubleValue);
                case CLASS -> "class " + pool.utf8(index1).replace('/', '.');
                case STRING -> "String \"" + pool.utf8(index1) + "\"";
                case FIELD_REF, METHOD_REF, INTERFACE_METHOD_REF -> {
                    String owner = pool.className(index1);
                    Entry nt = pool.entry(index2);
                    yield tag.name().toLowerCase().replace('_', ' ') + " "
                            + owner + "." + pool.utf8(nt.index1) + " " + pool.utf8(nt.index2);
                }
                case NAME_AND_TYPE -> pool.utf8(index1) + " " + pool.utf8(index2);
                case METHOD_HANDLE -> "handle kind=" + handleKind + " ref=#" + index1;
                case METHOD_TYPE -> "method type " + pool.utf8(index1);
                case DYNAMIC, INVOKE_DYNAMIC -> "bootstrap=" + index1 + " " + pool.utf8(pool.entry(index2).index1);
                case MODULE, PACKAGE -> pool.utf8(index1);
            };
        }
    }

    private final List<Entry> entries = new ArrayList<>();

    /** Number of entries including the unused index 0. */
    public int size() {
        return entries.size();
    }

    /** Number of usable entries (excludes index 0 and double-slot gaps). */
    public int usableCount() {
        int count = 0;
        for (Entry e : entries) {
            if (e != null) count++;
        }
        return Math.max(0, count - 1); // index 0 is not a real entry
    }

    void add(Entry entry) {
        entries.add(entry);
    }

    void addGap() {
        entries.add(null);
    }

    public Entry entry(int index) {
        if (index <= 0 || index >= entries.size() || entries.get(index) == null) {
            throw new IllegalArgumentException("invalid constant pool index: " + index);
        }
        return entries.get(index);
    }

    /** Raw UTF-8 string at the given index. */
    public String utf8(int index) {
        Entry entry = entry(index);
        if (entry.tag != Tag.UTF8) {
            throw new IllegalArgumentException("pool index " + index + " is not a Utf8 entry");
        }
        return entry.utf8;
    }

    /** Dotted class name for a CONSTANT_Class entry, e.g. "java.lang.String". */
    public String className(int classIndex) {
        Entry entry = entry(classIndex);
        if (entry.tag != Tag.CLASS) {
            throw new IllegalArgumentException("pool index " + classIndex + " is not a Class entry");
        }
        return utf8(entry.index1).replace('/', '.');
    }

    /** All entries, index 0 first (null), for listings. */
    public List<Entry> all() {
        // List.copyOf rejects nulls, and the pool legitimately holds them
        // (index 0 and the second slot of long/double entries).
        return java.util.Collections.unmodifiableList(new ArrayList<>(entries));
    }
}
