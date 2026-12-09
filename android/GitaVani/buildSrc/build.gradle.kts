// Build logic for the app module: the data split task (docs/android-1.2-spec.md 5).
plugins {
    `kotlin-dsl`
}

repositories {
    mavenCentral()
}

dependencies {
    // Groovy's JSON reader and writer, which ship with Gradle.
    implementation(localGroovy())
}
