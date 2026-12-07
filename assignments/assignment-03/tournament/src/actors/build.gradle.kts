// Version of the tournament based on actors (Apache Pekko).
// Plugins and shared settings come from the root build.gradle.kts.

// `./gradlew :actors:run` starts this version; options go in --args.
configure<JavaApplication> {
    mainClass = "it.unibo.sisco.Main"
}

dependencies {
    // Argument checks (Preconditions)
    "implementation"("com.google.guava:guava:33.8.0-jre")
    // Actors (typed API)
    "implementation"("org.apache.pekko:pekko-actor-typed_3:2.0.0")
}
