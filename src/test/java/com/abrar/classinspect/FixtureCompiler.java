package com.abrar.classinspect;

import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Compiles small fixture sources with the system compiler for parser tests. */
final class FixtureCompiler {

    private FixtureCompiler() {
    }

    /** Compiles one source file into {@code dir} and returns the {@code .class} path. */
    static Path compile(Path dir, String className, String source) throws IOException {
        Path src = dir.resolve(className + ".java");
        Files.writeString(src, source);
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            throw new IllegalStateException("no system Java compiler — run tests with a JDK");
        }
        int rc = compiler.run(null, null, null, "-d", dir.toString(), src.toString());
        assertEquals(0, rc, "fixture " + className + " did not compile");
        return dir.resolve(className + ".class");
    }
}
