import com.github.spotbugs.snom.Confidence
import com.github.spotbugs.snom.Effort

plugins {
    java
    application
    checkstyle
    pmd
    jacoco
    id("com.github.spotbugs") version "6.5.13"
}

group = "it.unibo.sisco"
version = "1.0.0"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

// `./gradlew run` starts the simulation with the Swing GUI; options go in --args, e.g. `./gradlew run --args="--body=500 --cli"`.
application {
    mainClass = "it.unibo.sisco.Main"
}

// `./gradlew jar` builds a single runnable jar that also contains the dependencies (Guava):
// `java -jar build/libs/nbody-1.0.0.jar --body=500 --cli`.
tasks.jar {
    manifest {
        attributes("Main-Class" to application.mainClass.get())
    }
    from(configurations.runtimeClasspath.map { classpath -> classpath.map { zipTree(it) } })
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

val spotbugsVersion = "4.10.5"

dependencies {
    // Annotations to suppress SpotBugs warnings (e.g. @SuppressFBWarnings)
    compileOnly("com.github.spotbugs:spotbugs-annotations:$spotbugsVersion")

    implementation("com.google.guava:guava:33.8.0-jre")

    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// `run` only compiles and starts: warnings are shown but never block the launch.
tasks.compileJava {
    options.compilerArgs.add("-Xlint:all")
}

// Tests are compiled only by `build` / `check`: every warning is an error.
tasks.compileTestJava {
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Werror"))
}

// Strict compilation of production code, run by `check`: every warning (raw types,
// unchecked casts, ...) and every missing or broken Javadoc on public/protected code is an error.
val compileJavaStrict = tasks.register<JavaCompile>("compileJavaStrict") {
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    description = "Compiles main sources treating warnings and Javadoc problems as errors."
    source = sourceSets.main.get().java
    classpath = sourceSets.main.get().compileClasspath
    destinationDirectory = layout.buildDirectory.dir("classes/java/strict")
    javaCompiler = javaToolchains.compilerFor(java.toolchain)
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Werror", "-Xdoclint:all/protected"))
}

// Javadoc generation must be clean. Missing comments are already enforced by `compileJavaStrict`
// on public/protected code; here they are skipped so the private fields of Serializable Swing
// components (serialized form) are not reported.
tasks.javadoc {
    (options as CoreJavadocOptions).apply {
        addBooleanOption("Xdoclint:all,-missing", true)
        addStringOption("Xwerror", "-quiet")
    }
}

// `build` runs `check`: tests, Checkstyle, PMD, SpotBugs, strict compilation and Javadoc.
tasks.check {
    dependsOn(compileJavaStrict, tasks.javadoc)
}

tasks.test {
    useJUnitPlatform()
    finalizedBy(tasks.jacocoTestReport)
}

// Static analysis: configuration files live in config/ and every violation fails the build.
checkstyle {
    toolVersion = "14.4.0"
    configDirectory = layout.projectDirectory.dir("config/checkstyle")
    isIgnoreFailures = false
    maxWarnings = 0
}

pmd {
    toolVersion = "7.28.0"
    isConsoleOutput = true
    isIgnoreFailures = false
    ruleSets = listOf()
    ruleSetConfig = resources.text.fromFile("config/pmd/pmd.xml")
}

spotbugs {
    toolVersion = spotbugsVersion
    effort = Effort.MAX
    reportLevel = Confidence.LOW
    ignoreFailures = false
    excludeFilter = layout.projectDirectory.file("config/spotbugs/spotbugs-excludes.xml")
}

tasks.withType<com.github.spotbugs.snom.SpotBugsTask>().configureEach {
    reports.create("html") {
        required = true
    }
}

jacoco {
    toolVersion = "0.8.16"
}

tasks.jacocoTestReport {
    reports {
        xml.required = true
        html.required = true
    }
}

tasks.register<JavaCompile>("compileJpf") {
    source = fileTree("src/main/java") {
        include("it/unibo/sisco/model/api/**")
        include("it/unibo/sisco/model/exceptions/**")
        include("it/unibo/sisco/model/impl/barrier/**")
        include("it/unibo/sisco/model/impl/body/**")
        include("it/unibo/sisco/model/impl/geometry/**")
        include("it/unibo/sisco/model/impl/simulation/AbstractNBodySimulation.java")
        include("it/unibo/sisco/model/impl/simulation/SequentialNBodySimulation.java")
        include("it/unibo/sisco/model/impl/simulation/NThreadNBodySimulation.java")
        include("it/unibo/sisco/model/impl/simulation/FixedThreadNBodySimulation.java")
        include("it/unibo/sisco/JPFVerificationMain.java")
    }
    classpath = files()
    destinationDirectory.set(layout.buildDirectory.dir("jpf-classes"))
    options.release.set(11)
}