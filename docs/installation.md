# Installation

[README](../README.md)

Use an Android project with Room 3 and KSP configured, with Google Maven and Maven Central repositories available. Both Room and RoomKit processors are required. Use the same version for both RoomKit artifacts.

The planned stable release coordinates are below; before publication use a locally built artifact or an actually published release candidate instead.

```kotlin
dependencies {
    // Room 3
    implementation("androidx.room3:room3-runtime:3.0.3")
    ksp("androidx.room3:room3-compiler:3.0.3")

    // RoomKit
    implementation("net.khoango.roomkit:roomkit-runtime:1.0.0")
    ksp("net.khoango.roomkit:roomkit-compiler:1.0.0")
}
```

The repository uses AGP 9.1.1, Kotlin 2.4.21, KSP 2.3.14, Gradle 9.3.1, JVM 17 and Room 3.0.3. The sample targets Android API 37 and supports minSdk 23. These are the project baseline, not a universal compatibility matrix.

RoomKit uses `androidx.room3` for native Room APIs and `net.khoango.roomkit` for its annotations. No separate SQLite driver is required by RoomKit. Keep your existing Room configuration, including schema export and migrations where applicable.

Next: [integration](integration.md).
