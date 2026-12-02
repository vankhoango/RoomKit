# Installation

[README](../README.md)

RoomKit is distributed as a runtime library and a KSP compiler for Android projects using Room 3.

With the KSP plugin applied to your Android module and `google()` and `mavenCentral()` configured, add these dependencies to your module's `build.gradle.kts`:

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

Both KSP processors are required. RoomKit generates declarations that Room processes.

> This configuration targets the upcoming RoomKit 1.0.0 release. Maven Central publication and bundled SQLite transitive dependency support are pending.

See [integration](integration.md) for usage examples.
