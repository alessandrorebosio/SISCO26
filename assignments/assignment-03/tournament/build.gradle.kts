// Build settings shared by every version of the tournament (the subprojects listed in
// settings.gradle.kts): Java 21, strict compilation, tests, static analysis and a runnable jar.
// Each subproject's build.gradle.kts only sets its main class and its dependencies.
import com.github.spotbugs.snom.Confidence
import com.github.spotbugs.snom.Effort
import com.github.spotbugs.snom.SpotBugsExtension
import com.github.spotbugs.snom.SpotBugsTask

plugins {
    // Declared here so the subprojects can apply it below.
    id("com.github.spotbugs") version "6.5.13" apply false
}

val spotbugsVersion = "4.10.5"

// Rules of the static analysis tools, shared by every subproject.
val qaConfig = layout.projectDirectory.dir("config")

subprojects {
    apply(plugin = "java")
    apply(plugin = "application")
    apply(plugin = "checkstyle")
    apply(plugin = "pmd")
    apply(plugin = "jacoco")
    apply(plugin = "com.github.spotbugs")

    group = "it.unibo.sisco"
    version = "1.0.0"

    // Every version already sits in src/<version>, so its sources are in main/java and
    // test/java instead of the default src/main/java and src/test/java.
    the<SourceSetContainer>().configureEach {
        java.setSrcDirs(listOf("$name/java"))
        resources.setSrcDirs(listOf("$name/resources"))
    }

    repositories {
        mavenCentral()
    }

    configure<JavaPluginExtension> {
        toolchain {
            languageVersion = JavaLanguageVersion.of(21)
        }
    }

    dependencies {
        // Annotations to suppress SpotBugs warnings (e.g. @SuppressFBWarnings)
        "compileOnly"("com.github.spotbugs:spotbugs-annotations:$spotbugsVersion")

        "testImplementation"(platform("org.junit:junit-bom:5.11.4"))
        "testImplementation"("org.junit.jupiter:junit-jupiter")
        "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
    }

    // Project extensions, read here because inside a task block `the<...>()` looks up the task's own.
    val application = the<JavaApplication>()
    val javaExtension = the<JavaPluginExtension>()
    val toolchains = the<JavaToolchainService>()
    val mainSources = the<SourceSetContainer>()["main"]

    // Every Pekko library has its own reference.conf with its default settings: the single jar can
    // hold only one, so they are joined.
    val mergeReferenceConf = tasks.register("mergeReferenceConf") {
        description = "Joins the reference.conf files of the dependencies."
        val jars = configurations.named("runtimeClasspath").map { classpath -> classpath.map { zipTree(it) } }
        val merged = layout.buildDirectory.file("merged/reference.conf")
        inputs.files(configurations.named("runtimeClasspath"))
        outputs.file(merged)
        doLast {
            merged.get().asFile.writeText(
                jars.get()
                    .flatMap { jar -> jar.matching { include("reference.conf") }.files }
                    .joinToString("\n") { it.readText() },
            )
        }
    }

    // `./gradlew :<version>:jar` builds a single runnable jar that also contains the dependencies:
    // `java -jar <version>/build/libs/<version>-1.0.0.jar`.
    tasks.named<Jar>("jar") {
        manifest {
            attributes("Main-Class" to application.mainClass)
        }
        from(configurations.named("runtimeClasspath").map { classpath -> classpath.map { zipTree(it) } }) {
            exclude("reference.conf")
        }
        from(mergeReferenceConf)
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    }

    // `run` only compiles and starts: warnings are shown but never block the launch.
    tasks.named<JavaCompile>("compileJava") {
        options.compilerArgs.add("-Xlint:all")
    }

    // Tests are compiled only by `build` / `check`: every warning is an error.
    tasks.named<JavaCompile>("compileTestJava") {
        options.compilerArgs.addAll(listOf("-Xlint:all", "-Werror"))
    }

    // Strict compilation of production code, run by `check`: every warning (raw types,
    // unchecked casts, ...) and every missing or broken Javadoc on public/protected code is an error.
    val compileJavaStrict = tasks.register<JavaCompile>("compileJavaStrict") {
        group = LifecycleBasePlugin.VERIFICATION_GROUP
        description = "Compiles main sources treating warnings and Javadoc problems as errors."
        source = mainSources.java
        classpath = mainSources.compileClasspath
        destinationDirectory = layout.buildDirectory.dir("classes/java/strict")
        javaCompiler = toolchains.compilerFor(javaExtension.toolchain)
        options.compilerArgs.addAll(listOf("-Xlint:all", "-Werror", "-Xdoclint:all/protected"))
    }

    // Javadoc generation must be clean. Missing comments are already enforced by `compileJavaStrict`
    // on public/protected code, so here they are skipped.
    tasks.named<Javadoc>("javadoc") {
        (options as CoreJavadocOptions).apply {
            addBooleanOption("Xdoclint:all,-missing", true)
            addStringOption("Xwerror", "-quiet")
        }
    }

    // `build` runs `check`: tests, Checkstyle, PMD, SpotBugs, strict compilation and Javadoc.
    tasks.named("check") {
        dependsOn(compileJavaStrict, tasks.named("javadoc"))
    }

    tasks.named<Test>("test") {
        useJUnitPlatform()
        finalizedBy(tasks.named("jacocoTestReport"))
    }

    // Static analysis: every violation fails the build.
    configure<CheckstyleExtension> {
        toolVersion = "14.4.0"
        configDirectory = qaConfig.dir("checkstyle")
        isIgnoreFailures = false
        maxWarnings = 0
    }

    configure<PmdExtension> {
        toolVersion = "7.28.0"
        isConsoleOutput = true
        isIgnoreFailures = false
        ruleSets = listOf()
        ruleSetConfig = resources.text.fromFile(qaConfig.file("pmd/pmd.xml"))
    }

    configure<SpotBugsExtension> {
        toolVersion = spotbugsVersion
        effort = Effort.MAX
        reportLevel = Confidence.LOW
        ignoreFailures = false
        excludeFilter = qaConfig.file("spotbugs/spotbugs-excludes.xml")
    }

    tasks.withType<SpotBugsTask>().configureEach {
        reports.create("html") {
            required = true
        }
    }

    configure<JacocoPluginExtension> {
        toolVersion = "0.8.16"
    }

    tasks.named<JacocoReport>("jacocoTestReport") {
        reports {
            xml.required = true
            html.required = true
        }
    }
}
