// Version of the inventory based on reactive programming (RxJava).
// Plugins and shared settings come from the root build.gradle.kts.

// `./gradlew :reactive:run` starts this version; options go in --args.
configure<JavaApplication> {
    mainClass = "it.unibo.sisco.Main"
}

dependencies {
    // Argument checks (Preconditions)
    "implementation"("com.google.guava:guava:33.8.0-jre")
    // Reading PDF files (number of pages)
    "implementation"("org.apache.pdfbox:pdfbox:3.0.7")
    // Reactive programming
    "implementation"("io.reactivex.rxjava3:rxjava:3.1.12")
    // GUI Look and Feel
    "implementation"("com.formdev:flatlaf:3.7")
}
