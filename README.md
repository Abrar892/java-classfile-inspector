# classinspect — JVM Class File Inspector CLI

A zero-dependency inspector for JVM `.class` files and JARs, written in
Java 17. It reads the binary class-file format directly — no reflection, no
ASM, no `javap` — and tells you what a class actually contains: its version,
constant pool, fields, methods with readable signatures, and the classes
inside a JAR.

## Why this exists

`javap` ships with the JDK, but it is a disassembler first and an inspector
second: its output is verbose, hard to pipe into scripts, and it cannot
summarise a whole JAR at a glance. Build tools and CI checks often need one
small answer — "what Java version was this built with?", "does this class
still have that method?", "which classes in this JAR target Java 8?" — and
reaching for a full bytecode library for that is overkill. classinspect is
one `javac` invocation, parses the format the way the JVM specification
defines it, and prints answers a human or a script can use.

## Features

- Parses the full class-file structure (JVMS §4): header, constant pool,
  access flags, superclass, interfaces, fields, methods, attributes
- All 20 constant-pool tag types, including `long`/`double` double-slot
  entries, `MethodHandle`, `InvokeDynamic`, `Module`, and `Package`
- Descriptors rendered as readable Java: `(Ljava/lang/String;I)Z` becomes
  `greet(String, int) -> boolean`
- Class-file major version mapped to its Java release (45 → 1.1 … 69 → 25)
- Code attributes summarised (bytecode length, max stack, max locals) and
  `throws` lists decoded; generic `Signature` attributes shown alongside
- JAR inspection: lists every class with its Java version and size, reads
  `Main-Class` from the manifest, and reports unparsable entries instead of
  dying on them
- `--json` output on every command for scripting and CI
- Clear exit codes: 0 ok, 1 usage error, 2 file or parse error

## Quick start

```bash
./build.sh            # compiles and builds out/classinspect.jar
java -jar out/classinspect.jar inspect path/to/SomeClass.class
```

## Commands

```bash
java -jar out/classinspect.jar inspect   <file.class | file.jar> [--json]
java -jar out/classinspect.jar version   <file.class> [--json]
java -jar out/classinspect.jar methods   <file.class> [--json]
java -jar out/classinspect.jar fields    <file.class> [--json]
java -jar out/classinspect.jar constants <file.class> [--json]
java -jar out/classinspect.jar jar       <file.jar> [--json]
```

## Example

Inspecting the tool's own main class:

```bash
$ java -jar out/classinspect.jar inspect out/main/com/abrar/classinspect/Main.class
Class: com.abrar.classinspect.Main
Source file: Main.java
Class file version: 61.0 (Java 17)
Access: public final super
Superclass: java.lang.Object
Interfaces: (none)
Constant pool: 527 entries

Fields (0):
  (none)

Methods (14):
  private Main() -> void  [code: 5 bytes, max stack 1, max locals 1]
  public static main(String[]) -> void  [code: 8 bytes, max stack 1, max locals 1]
  public static run(String[]) -> int  [code: 508 bytes, max stack 3, max locals 7]
  private static inspect(Path, boolean) -> int  [code: 394 bytes, max stack 3, max locals 7] throws java.io.IOException, com.abrar.classinspect.ClassFileException
  ...

Class attributes (3):
  SourceFile (2 bytes)
  BootstrapMethods (44 bytes)
  InnerClasses (66 bytes)
```

Listing a JAR:

```bash
$ java -jar out/classinspect.jar jar out/classinspect.jar
Archive: classinspect.jar
Main-Class: com.abrar.classinspect.Main
Classes: 21
  com.abrar.classinspect.AccessFlags       Java 17     2580 bytes
  com.abrar.classinspect.ClassFileParser   Java 17     8229 bytes
  com.abrar.classinspect.Main              Java 17    10553 bytes
  ...
```

## Design decisions

- **Hand-rolled parser, zero dependencies.** The class-file format is a
  fixed binary layout; a `DataInputStream` reading it in order is shorter
  and more predictable than pulling in a bytecode library, and it keeps the
  tool a single jar with no classpath to manage.
- **Strict, fail-fast parsing.** A bad magic number, a truncated file, or an
  unknown constant-pool tag is a hard error with a plain message, not a
  half-filled model. A JAR listing is the one exception: one corrupt entry
  is reported in place and the rest of the archive is still listed.
- **Descriptors are parsed, not string-replaced.** A small recursive-descent
  parser turns `[[Ljava/lang/String;` into `String[][]` and validates as it
  goes, so malformed descriptors fail loudly instead of printing garbage.
- **Attributes are mostly skipped on purpose.** Only `Code`, `Exceptions`,
  `SourceFile`, and `Signature` are interpreted; everything else (line
  numbers, annotations, bootstrap methods) is reported by name and length.
  That keeps the parser honest about what it knows and avoids guessing at
  attribute layouts it does not need.
- **The CLI is a thin shell over the parser.** `Main.run()` returns an exit
  code instead of calling `System.exit`, so the whole CLI is testable
  end-to-end without spawning processes.

## Project structure

```
src/main/java/com/abrar/classinspect/
  Main.java            CLI: commands, output formatting, exit codes
  ClassFileParser.java strict JVMS §4 reader (header, pool, members, attributes)
  ClassFile.java       parsed model: fields, methods, attributes, source file
  ConstantPool.java    pool entries for all 20 tags, with display rendering
  Descriptor.java      field/method descriptor -> readable Java types
  JavaVersion.java     class-file major version -> Java release
  AccessFlags.java     class/field/method flag decoding
  JarInspector.java    JAR/ZIP listing with per-class parsing
  ClassFileJson.java   hand-rolled JSON rendering (no dependencies)
  ClassFileException.java
src/test/java/com/abrar/classinspect/
  ClassFileParserTest.java  fixtures compiled on the fly with the system javac
  MainTest.java             CLI end-to-end, stdout captured
  JarInspectorTest.java
  DescriptorTest.java / JavaVersionTest.java / AccessFlagsTest.java
```

## Running the tests

```bash
./build.sh test
```

46 JUnit 5 tests. The parser tests compile small fixture classes (a class
with `long`/`double` constants, a lambda, a `throws` clause, an interface
with a default method, an enum, a generic class) with the system `javac`
at test time, so they exercise real compiler output rather than hand-made
bytes. Malformed inputs — bad magic, truncation, unknown pool tags — are
covered too.

## Requirements

- JDK 17 or newer (uses records, switch expressions, text blocks)
- No runtime dependencies; JUnit 5 (console-standalone) is fetched only
  for tests, or reused from `~/.jars/junit-standalone.jar` when present

## License

MIT — see [LICENSE](LICENSE).
