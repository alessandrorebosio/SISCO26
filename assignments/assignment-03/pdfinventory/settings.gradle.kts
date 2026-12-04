rootProject.name = "pdfinventory"

// One subproject per version of the inventory, each in its own folder under src/ with its own
// build.gradle.kts and Main. They all share the Gradle wrapper and the root build.gradle.kts.
listOf("eventloop", "virtualthread", "reactive").forEach { version ->
    include(version)
    project(":$version").projectDir = file("src/$version")
}
