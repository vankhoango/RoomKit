# Installation and configuration

[Back to README](../README.md)

## Gradle dependencies

The following coordinates target the planned 1.0.0 release; they are not a claim that it has been published. Apply KSP in your Android module and use Google Maven and Maven Central repositories.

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

RoomKit does not select a SQLite driver or require a separate SQLite dependency. Room handles its default driver; applications can explicitly configure another driver if needed. Both KSP processors are required.

Use `@RoomKitDao` on an interface and `@RoomKitDatabase` on an abstract RoomDatabase subclass. Keep native Room entity annotations. See [integration](integration.md) and [driver configuration](sqlite-driver.md).

For existing databases, test migration and schema compatibility on a copy of real data before switching database declarations.
