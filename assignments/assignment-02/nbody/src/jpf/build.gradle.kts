plugins {
    java
}

// JPF lives in tools/jpf at the root of the repository, five levels above this subproject.
val jpfDir = projectDir.resolve("../../../../../tools/jpf").canonicalFile
val jpfBuild = jpfDir.resolve("build")
val jpfRunnerJar = jpfBuild.resolve("RunJPF.jar")

val jpfRunner = files(jpfRunnerJar)

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(11)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    compileOnly(files(jpfBuild.resolve("jpf-classes.jar")))
    compileOnly(files(jpfBuild.resolve("jpf-annotations.jar")))
}

tasks.compileJava {
    options.compilerArgs.add("-Xlint:all")
}

fun registerJpf(taskName: String, jpfFile: String, desc: String) =
    tasks.register<JavaExec>(taskName) {
        group = "verification"
        description = desc
        dependsOn(tasks.classes)
        classpath = jpfRunner
        mainClass = "gov.nasa.jpf.tool.RunJPF"
        args("+site=${jpfDir.resolve("site.properties")}", jpfFile)
        jvmArgs(
            "-Xmx4g", "-ea",
            "--add-exports=java.base/jdk.internal.misc=ALL-UNNAMED",
            "--add-exports=java.base/jdk.internal.reflect=ALL-UNNAMED",
            "--add-opens=java.base/jdk.internal.misc=ALL-UNNAMED",
            "--add-opens=java.base/jdk.internal.reflect=ALL-UNNAMED",
            "--add-opens=java.base/java.lang=ALL-UNNAMED",
            "--add-opens=java.base/java.util=ALL-UNNAMED"
        )
        javaLauncher = javaToolchains.launcherFor(java.toolchain)
        // Checked only when JPF runs, so a missing JPF never breaks the rest of the build.
        doFirst {
            require(jpfRunnerJar.exists()) { "JPF non trovato in $jpfDir" }
        }
    }

val jpfSequential = registerJpf("jpfSequential", "sequential.jpf", "Esegue Java PathFinder sulla versione sequenziale")
val jpfThreads = registerJpf("jpfThreads", "threads.jpf", "Esegue Java PathFinder sulla versione con thread")

tasks.register("jpfAll") {
    group = "verification"
    description = "Esegue JPF su sequential.jpf e threads.jpf"
    dependsOn(jpfSequential, jpfThreads)
}