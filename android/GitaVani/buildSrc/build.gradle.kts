// Build logic for the app module: the data split task (docs/android-1.2-spec.md 5). It holds a task class, not
// a Gradle plugin, so it uses Gradle's own Kotlin and API rather than kotlin-dsl, which expects plugins.
plugins {
    `embedded-kotlin`
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(gradleApi())
    // Groovy's JSON reader and writer, which ship with Gradle.
    implementation(localGroovy())
}
