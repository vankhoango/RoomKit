# Installation

[README](../README.md)

Use an Android project with Room 3 and KSP configured, with Google Maven and Maven Central repositories available. Both Room and RoomKit processors are required. Use the same version for both RoomKit artifacts.

Configure repositories in settings.gradle.kts:

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
```

Declare KSP in the root build.gradle.kts (retain existing Android and Kotlin plugin declarations):

```kotlin
plugins {
    id("com.google.devtools.ksp") version "2.3.14" apply false
}
```

Apply KSP in the application module alongside its existing plugins:

```kotlin
plugins {
    id("com.android.application")
    id("com.google.devtools.ksp")
}
```

Use the following dependencies in the application module:

```kotlin
dependencies {
    // Room 3
    implementation("androidx.room3:room3-runtime:3.0.3")
    ksp("androidx.room3:room3-compiler:3.0.3")

    // RoomKit
    implementation("net.khoango.roomkit:roomkit-runtime:1.0.0-rc03")
    ksp("net.khoango.roomkit:roomkit-compiler:1.0.0-rc03")
}
```

The documented reference configuration uses AGP 9.1.1, Kotlin 2.4.21, KSP 2.3.14, Gradle 9.3.1, JVM 17 and Room 3.0.3. The sample targets Android API 37 and supports minSdk 23. These are the project baseline, not a universal compatibility matrix. The published runtime uses Kotlin 2.4 metadata; Kotlin 2.2 consumers cannot read it. Use Kotlin 2.4.21 as the baseline and ensure the actual compiler selected by AGP is compatible. Older compiler support is not established.

RoomKit uses `androidx.room3` for native Room APIs and `net.khoango.roomkit` for its annotations. No separate SQLite driver is required by RoomKit. Keep your existing Room configuration, including schema export and migrations where applicable.

Next: [Getting Started](tutorial.md) and [Integration](integration.md).
