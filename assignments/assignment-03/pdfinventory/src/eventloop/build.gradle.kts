// Version of the inventory based on asynchronous programming with event loops (Vert.x).
// Plugins and shared settings come from the root build.gradle.kts.

// `./gradlew :eventloop:run` starts this version; options go in --args.
configure<JavaApplication> {
    mainClass = "it.unibo.sisco.Main"
}

dependencies {
    // Argument checks (Preconditions)
    "implementation"("com.google.guava:guava:33.8.0-jre")
    // Reading PDF files (number of pages)
    "implementation"("org.apache.pdfbox:pdfbox:3.0.7")
    // Asynchronous programming based on event loops
    "implementation"("io.vertx:vertx-core:5.2.3")
    // Annotations used inside vertx-core (@VertxGen, @GenIgnore): without them the strict
    // compilation reports "Cannot find annotation method" warnings, which -Werror turns into errors.
    "compileOnly"("io.vertx:vertx-codegen-api:5.2.3")
}
