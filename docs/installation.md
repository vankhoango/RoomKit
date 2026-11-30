# Installation and configuration

[Back to README](../README.md)

## Requirements

Project baseline: Kotlin 2.3.21, KSP 2.3.14, Room 2.8.5, AGP 8.13.2, Gradle 8.13, JVM toolchain 17, minSdk 23, sample compileSdk 36. Keep the repository version catalog authoritative. No published Maven coordinates are assumed.

Include `:roomkit-annotations` and `:roomkit-processor` in your Gradle settings. In the Android consumer module, apply the Android, Kotlin Android and KSP plugins using your existing version catalog. Add:

```kotlin
dependencies {
    implementation(project(":roomkit-annotations"))
    ksp(project(":roomkit-processor"))
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.coroutines.android)
}
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}
```

These aliases follow the sample project; define equivalent aliases if integrating elsewhere. Both processors are required. RoomKit generates declarations; Room implements them. Do not add kapt for the same Room compiler alongside KSP.

Use `@RoomKitDao` on an interface and `@RoomKitDatabase` on an abstract RoomDatabase subclass. Keep native Room entity annotations. Build before importing generated factories from the database package. See [integration](integration.md).

For an existing Room database, test migration and schema compatibility on a copy of real data before switching database declarations. Do not assume the generated database identity or schema history is interchangeable with a previously shipped database.
