rootProject.name = "tournament"

// One subproject per Java version of the tournament, each in its own folder under src/ with its own
// build.gradle.kts and Main. They all share the Gradle wrapper and the root build.gradle.kts.
// src/channels is the Go version: it is not a Gradle subproject.
listOf("actors").forEach { version ->
    include(version)
    project(":$version").projectDir = file("src/$version")
}
