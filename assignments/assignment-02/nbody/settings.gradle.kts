// Gradle build of the N-body simulation: the application and its simplified copy for Java PathFinder,
// both under src/.
rootProject.name = "nbody"

plugins {
    // Downloads the JDK of each toolchain (21 for app, 11 for jpf) when it is not installed.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

include("app", "jpf")
project(":app").projectDir = file("src/app")
project(":jpf").projectDir = file("src/jpf")
