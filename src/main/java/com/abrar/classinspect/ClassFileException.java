package com.abrar.classinspect;

/** Thrown when a file is not a well-formed JVM class file. */
public class ClassFileException extends Exception {
    public ClassFileException(String message) {
        super(message);
    }

    public ClassFileException(String message, Throwable cause) {
        super(message, cause);
    }
}
