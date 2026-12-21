# PDF inventory

Inventory of the PDF files found in a directory tree, for assignment-03 of the
Concurrent Systems course. It is a Gradle multi-project build written in Java 21:
each version of the inventory is a subproject in its own folder under `src/`, with its own
`build.gradle.kts` and `Main`.

| Version | Subproject | Main class |
|---|---|---|
| Event loops (Vert.x) | `src/eventloop/` | `it.unibo.sisco.Main` |
| Virtual threads | `src/virtualthread/` | `it.unibo.sisco.Main` |
| Reactive (RxJava) | `src/reactive/` | `it.unibo.sisco.Main` |

## Dependencies

Gradle downloads them from Maven Central; each subproject lists only the
libraries it uses in its own `build.gradle.kts`.

| Library | Version | Used for | Subprojects |
|---|---|---|---|
| [Apache PDFBox](https://pdfbox.apache.org/) | 3.0.7 | Reading the PDF files (number of pages) | all |
| [Guava](https://github.com/google/guava) | 33.8.0-jre | Argument checks (`Preconditions`) | all |
| [Vert.x core](https://vertx.io/) | 5.2.3 | Asynchronous programming based on event loops | `eventloop` |
| [RxJava](https://github.com/ReactiveX/RxJava) | 3.1.12 | Reactive programming | `reactive` |
| [FlatLaf](https://www.formdev.com/flatlaf/) | 3.7 | Look and feel of the GUI | `reactive` |

Virtual threads need no library: they are part of Java 21.

## Requirements

- A JDK 21. Gradle finds it automatically through its toolchain support.
- Nothing else: the Gradle wrapper (`gradlew`) downloads the right Gradle
  version on first use.

All commands below are run from this folder:

```bash
cd assignments/assignment-03/pdfinventory
```

## Project layout

```text
pdfinventory/
├── settings.gradle.kts         # Lists the subprojects and their folders
├── build.gradle.kts            # Settings shared by every subproject: Java 21,
│                               # compiler flags, tests, static analysis, runnable jar
├── gradlew, gradlew.bat        # Gradle wrapper, shared by every subproject
├── config/                     # Rules of the static analysis tools
│   ├── checkstyle/
│   ├── pmd/
│   └── spotbugs/
└── src/
    ├── eventloop/
    │   ├── build.gradle.kts    # Main class and dependencies of this version
    │   └── main/java/it/unibo/sisco/
    ├── virtualthread/
    │   ├── build.gradle.kts
    │   └── main/java/it/unibo/sisco/
    └── reactive/
        ├── build.gradle.kts
        └── main/java/it/unibo/sisco/
```

Inside a version the sources are in `main/java` and the tests in `test/java`,
without the usual extra `src/` level: the root `build.gradle.kts` sets these
folders for every subproject.

Every version uses the same package, `it.unibo.sisco`, and has its own
`it.unibo.sisco.Main`: each subproject is compiled and packaged on its own,
so the classes never meet. The version is told apart by the subproject name,
as in `./gradlew :eventloop:run`.

A new version is added with a folder under `src/` that holds a
`build.gradle.kts` setting its main class and dependencies, and its name in
the list of `settings.gradle.kts`.

## Run

Every version is started with the `run` task of its subproject:

```bash
./gradlew :eventloop:run
```

```bash
./gradlew :virtualthread:run
```

```bash
./gradlew :reactive:run
```

Options for the program go inside `--args`, for example
`./gradlew :virtualthread:run --args="..."`.

Each version can also be run from its runnable jar, which contains the
dependencies of that version:

```bash
./gradlew :virtualthread:jar
```

```bash
java -jar src/virtualthread/build/libs/virtualthread-1.0.0.jar
```

## Build and checks

Build every version, run the tests and all the checks:

```bash
./gradlew build
```

Show every failure instead of stopping at the first tool that fails:

```bash
./gradlew build --continue
```

Run only the checks, without packaging the jar:

```bash
./gradlew check
```

The build fails on:

- any compiler warning, such as raw types or unchecked casts
  (`-Xlint:all -Werror`);
- missing or malformed Javadoc on public and protected code
  (`-Xdoclint:all/protected`);
- any Checkstyle, PMD or SpotBugs violation.

### Single tasks

Run from this folder, a task without a prefix runs in every subproject;
with a prefix it runs in one only, for example `./gradlew :reactive:pmdMain`.

| Check | Command |
|---|---|
| Compiler (types and Javadoc) | `./gradlew compileJava` |
| Checkstyle | `./gradlew checkstyleMain` |
| PMD | `./gradlew pmdMain` |
| SpotBugs | `./gradlew spotbugsMain` |
| Unit tests (JUnit 5) | `./gradlew test` |
| Test coverage (JaCoCo) | `./gradlew test jacocoTestReport` |
| Javadoc HTML | `./gradlew javadoc` |

Checkstyle, PMD and SpotBugs also have a `…Test` variant
(for example `./gradlew checkstyleTest`) that checks the test sources.

## Reports

Errors are printed in the terminal with file and line. Full HTML reports are
written to the `build/` folder of each subproject, for example
`src/virtualthread/build/`:

| Report | Path |
|---|---|
| Checkstyle | `build/reports/checkstyle/main.html` |
| PMD | `build/reports/pmd/main.html` |
| SpotBugs | `build/reports/spotbugs/main.html` |
| Tests | `build/reports/tests/test/index.html` |
| Coverage | `build/reports/jacoco/test/html/index.html` |
| Javadoc | `build/docs/javadoc/index.html` |

On macOS a report can be opened from the terminal, for example:

```bash
open src/virtualthread/build/reports/spotbugs/main.html
```

## Static analysis rules

The Checkstyle, PMD and SpotBugs rules in `config/` are derived from the
default configuration of
[gradle-java-qa](https://github.com/DanySK/gradle-java-qa) by Danilo Pianini
(Apache License 2.0). They can be edited freely to fit this project.
