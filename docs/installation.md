# Installation

[README](../README.md)

RoomKit is a compile-time extension for AndroidX Room 3. It works alongside Room and uses Kotlin Symbol Processing (KSP) to generate database queries and supporting code.

Both Room and RoomKit compilers are required. If your project already uses Room 3 and KSP, you only need to add the RoomKit dependencies.

## 1. Configure repositories

Ensure that Google Maven, Maven Central and the Gradle Plugin Portal are available in your `settings.gradle.kts`:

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

## 2. Configure KSP

If your project does not already use KSP, declare the KSP plugin in your root-level `build.gradle.kts`:

```kotlin
plugins {
    id("com.google.devtools.ksp") version "2.3.15" apply false
}
```

Apply the KSP plugin in the `build.gradle.kts` of the application or library module that uses RoomKit:

```kotlin
plugins {
    id("com.google.devtools.ksp")
}
```

If KSP is already configured in your project, skip this step.

## 3. Add dependencies

Add the following dependencies to your module-level `build.gradle.kts`:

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

Use the same version for both RoomKit artifacts and the same version for both Room artifacts.

RoomKit provides two artifacts:

| Artifact | Purpose |
|---|---|
| `roomkit-runtime` | Public annotations and supporting API used by your application. |
| `roomkit-compiler` | KSP processor responsible for validating annotations and generating code at compile time. |

The Room compiler remains required because RoomKit generates code that is subsequently processed by Room.

## 4. Minimum versions and compatibility

RoomKit requires compatible versions of Kotlin, KSP, and Room 3.

The following versions provide a reference configuration:

| Component | Reference version |
|---|---|
| Kotlin | 2.4.21 |
| KSP | 2.3.15 |
| Room 3 | 3.0.3 |
| Android Gradle Plugin | 9.1.1 |
| Gradle | 9.3.1 |
| JVM | 17 |
| Android minSdk | 23 |

These are reference versions, not necessarily the minimum required versions.

Your project does not need to use exactly the same build toolchain as RoomKit. You may use other compatible versions, provided that your Kotlin compiler can read the published Kotlin metadata and your KSP and Room versions support the required APIs.

RoomKit supports Room 3 and does not support Room 2.

## 5. Package namespaces

RoomKit and Room use separate package namespaces:

| Library | Package |
|---|---|
| Room 3 | `androidx.room3` |
| RoomKit | `net.khoango.roomkit` |

Continue using native Room annotations for entities, primary keys, columns, relationships, type converters, and other Room-specific features.

RoomKit annotations complement native Room annotations and can be used alongside them.

## 6. SQLite and database configuration

RoomKit does not introduce a separate database engine or require a specific SQLite driver.

Continue using your existing Room configuration, including:

- SQLite driver configuration.
- Database schema export.
- Database migrations.
- Type converters.
- Database callbacks.

## 7. Build your project

After adding the dependencies, synchronize Gradle and build your project.

RoomKit generates its supporting code automatically during KSP processing. No additional RoomKit Gradle plugin or manual code generation is required.

You can now use RoomKit annotations in your DAO interfaces and database declarations.

| Documentation | Description |
|---|---|
| [Tutorial](tutorial.md) | Getting Started with RoomKit. |
| [Integration](integration.md) | Integrate RoomKit into real-world applications. |
| [Queries](query.md) | Explore all selection annotations. |
| [Conditions](conditions.md) | Use comparison operators, constants, AND, and OR conditions. |
| [Count and Exists](count-and-exists.md) | Explore scalar and observable queries. |
| [Deletions](delete.md) | Explore supported deletion operations. |
| [Sorting and Pagination](sorting-and-pagination.md) | Sort records and retrieve pages of data. |
| [Limitations](limitations.md) | Understand supported and unsupported capabilities. |
| [API Reference](api-reference.md) | Explore public annotation declarations. |
| [AI Integration](ai-integration.md) | Use RoomKit with AI coding assistants. |

RoomKit simplifies common database operations without replacing Room or restricting access to its capabilities.

**Write the intent. Let RoomKit generate the SQL.**