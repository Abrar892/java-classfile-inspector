package com.abrar.classinspect;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Lists the classes inside a JAR (or any ZIP archive) with their versions. */
public final class JarInspector {

    public record JarClassEntry(String path, long size, int majorVersion, int minorVersion,
                                String className, String error) {

        public boolean parsed() {
            return error == null;
        }
    }

    public record JarInfo(List<JarClassEntry> classes, String mainClass) {
    }

    private JarInspector() {
    }

    /** List every {@code .class} entry in the archive, parsing each header. */
    public static JarInfo inspect(Path jarPath) throws IOException {
        List<JarClassEntry> classes = new ArrayList<>();
        String mainClass = null;
        try (ZipFile zip = new ZipFile(jarPath.toFile())) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (entry.isDirectory() || !entry.getName().endsWith(".class")) {
                    continue;
                }
                byte[] bytes = zip.getInputStream(entry).readAllBytes();
                try {
                    ClassFile parsed = ClassFileParser.parse(bytes);
                    classes.add(new JarClassEntry(entry.getName(), entry.getSize(),
                            parsed.majorVersion, parsed.minorVersion,
                            parsed.className, null));
                } catch (ClassFileException e) {
                    classes.add(new JarClassEntry(entry.getName(), entry.getSize(),
                            -1, -1, null, e.getMessage()));
                }
            }
            ZipEntry manifest = zip.getEntry("META-INF/MANIFEST.MF");
            if (manifest != null) {
                String text = new String(zip.getInputStream(manifest).readAllBytes());
                for (String line : text.split("\r?\n")) {
                    if (line.startsWith("Main-Class:")) {
                        mainClass = line.substring("Main-Class:".length()).trim();
                    }
                }
            }
        }
        return new JarInfo(classes, mainClass);
    }

    /** True when the file starts with the ZIP local-file-header signature. */
    public static boolean looksLikeZip(byte[] firstBytes) {
        return firstBytes.length >= 4
                && firstBytes[0] == 'P' && firstBytes[1] == 'K'
                && firstBytes[2] == 3 && firstBytes[3] == 4;
    }
}
