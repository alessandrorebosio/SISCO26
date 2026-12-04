// Version of the tournament based on actors (Apache Pekko).
// Plugins and shared settings come from the root build.gradle.kts.

// `./gradlew :actors:run` starts this version; options go in --args.
configure<JavaApplication> {
    mainClass = "it.unibo.sisco.Main"
}

dependencies {
    // Actors (typed API)
    "implementation"("org.apache.pekko:pekko-actor-typed_3:2.0.0")
}
