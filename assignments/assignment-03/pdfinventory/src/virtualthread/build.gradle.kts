// Version of the inventory based on virtual threads (part of Java 21, no extra library).
// Plugins and shared settings come from the root build.gradle.kts.

// `./gradlew :virtualthread:run` starts this version; options go in --args.
configure<JavaApplication> {
    mainClass = "it.unibo.sisco.Main"
}

dependencies {
    // Argument checks (Preconditions)
    "implementation"("com.google.guava:guava:33.8.0-jre")
    // Reading PDF files (number of pages)
    "implementation"("org.apache.pdfbox:pdfbox:3.0.7")
}
