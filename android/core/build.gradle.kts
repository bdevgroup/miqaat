import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Pure-Kotlin/JVM module: platform-agnostic logic shared by the app and
// verifiable without the Android SDK. Holds the adhan prayer-time port and its
// golden-fixture parity test, so `./gradlew :core:test` proves prayer-time
// parity on a plain JDK (no emulator, no Android SDK).
plugins {
    alias(libs.plugins.kotlin.jvm)
}

dependencies {
    testImplementation(kotlin("test-junit5"))
    testImplementation("com.google.code.gson:gson:2.11.0")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

tasks.test {
    useJUnitPlatform()
}
