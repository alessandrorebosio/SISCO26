# N-body simulation

Concurrent N-body simulation for assignment-02 of the Concurrent Systems
course. It is a Gradle project written in Java 21 and organised with the
Model-View-Controller pattern.

## Requirements

- A JDK 21. Gradle finds it automatically through its toolchain support.
- Nothing else: the Gradle wrapper (`gradlew`) downloads the right Gradle
  version on first use.

The build has two subprojects in `src/`: `app`, the simulation, and `jpf`,
its simplified copy checked with Java PathFinder. All commands below are run
from this folder:

```bash
cd assignments/assignment-02/nbody
```

## Project layout

```text
nbody/
├── settings.gradle.kts                 # Includes the two subprojects
├── gradlew, gradlew.bat, gradle/       # Gradle wrapper, shared by both
├── config/                             # Rules of the static analysis tools, shared
│   ├── checkstyle/
│   ├── pmd/
│   └── spotbugs/
└── src/
    ├── app/                            # The simulation (Java 21)
    │   ├── build.gradle.kts            # Build, compiler flags and static analysis
    │   └── src/
    │       ├── main/java/it/unibo/sisco/
    │       │   ├── model/              # Simulation state and logic
    │       │   ├── view/               # User interface
    │       │   └── controller/         # Glue between model and view
    │       └── test/java/it/unibo/sisco/
    └── jpf/                            # Simplified copy for Java PathFinder (Java 11)
        ├── build.gradle.kts            # JPF tasks
        ├── common.jpf, sequential.jpf, threads.jpf
        └── src/main/java/
```

## Run

Run the simulation with the GUI (UP/DOWN arrows to zoom):

```bash
./gradlew :app:run
```

The simulator, the number of bodies and the number of steps can also be given
as options inside `--args`, skipping the initial form. Every option is optional:

| Option | Meaning | Default |
|---|---|---|
| `--simulator=<name>` | `sequential`, `thread` or `executors` | `sequential` |
| `--threads=<n>` | Threads of the `thread` and `executors` simulators | available processors + 1 |
| `--body=<n>` | Number of bodies | `5000` |
| `--step=<n>` | Number of steps | `100` |
| `--cli` | Run on the console, without the GUI | GUI |

```bash
./gradlew :app:run --args="--body=500"
./gradlew :app:run --args="--simulator=thread --threads=8 --body=5000 --step=100"
./gradlew :app:run --args="--simulator=executors --threads=8 --body=5000 --step=100 --cli"
```

The same options can be given to the runnable jar, which also contains the
dependencies:

```bash
./gradlew :app:jar
java -jar src/app/build/libs/nbody-1.0.0.jar --simulator=executors --threads=8 --body=5000 --step=100 --cli
```

## Build and checks

Build the project, run the tests and all the checks:

```bash
./gradlew :app:build
```

Show every failure instead of stopping at the first tool that fails:

```bash
./gradlew :app:build --continue
```

Run only the checks, without packaging the jar:

```bash
./gradlew :app:check
```

The build fails on:

- any compiler warning, such as raw types or unchecked casts
  (`-Xlint:all -Werror`);
- missing or malformed Javadoc on public and protected code
  (`-Xdoclint:all/protected`);
- any Checkstyle, PMD or SpotBugs violation.

### Single tasks

| Check | Command |
|---|---|
| Compiler (types and Javadoc) | `./gradlew :app:compileJavaStrict` |
| Checkstyle | `./gradlew :app:checkstyleMain` |
| PMD | `./gradlew :app:pmdMain` |
| SpotBugs | `./gradlew :app:spotbugsMain` |
| Unit tests (JUnit 5) | `./gradlew :app:test` |
| Test coverage (JaCoCo) | `./gradlew :app:test :app:jacocoTestReport` |
| Javadoc HTML | `./gradlew :app:javadoc` |

Checkstyle, PMD and SpotBugs also have a `…Test` variant
(for example `./gradlew :app:checkstyleTest`) that checks the test sources.

## Reports

Errors are printed in the terminal with file and line. Full HTML reports are
written to `src/app/build/`:

| Report | Path |
|---|---|
| Checkstyle | `src/app/build/reports/checkstyle/main.html` |
| PMD | `src/app/build/reports/pmd/main.html` |
| SpotBugs | `src/app/build/reports/spotbugs/main.html` |
| Tests | `src/app/build/reports/tests/test/index.html` |
| Coverage | `src/app/build/reports/jacoco/test/html/index.html` |
| Javadoc | `src/app/build/docs/javadoc/index.html` |

On macOS a report can be opened from the terminal, for example:

```bash
open src/app/build/reports/spotbugs/main.html
```

## Model checking with Java PathFinder

`jpf` is a simplified copy of the simulation, compiled for Java 11 as
JPF requires; JPF itself is taken from `tools/jpf` at the root of the
repository. Gradle downloads a JDK 11 if it is missing.

| Check | Command |
|---|---|
| Sequential version | `./gradlew :jpf:jpfSequential` |
| Thread version | `./gradlew :jpf:jpfThreads` |
| Both | `./gradlew :jpf:jpfAll` |

## Static analysis rules

The Checkstyle, PMD and SpotBugs rules in `config/` are derived from the
default configuration of
[gradle-java-qa](https://github.com/DanySK/gradle-java-qa) by Danilo Pianini
(Apache License 2.0). They can be edited freely to fit this project.
