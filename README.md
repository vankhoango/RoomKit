# RoomKit

RoomKit is a Kotlin library prototype that reduces repetitive AndroidX Room DAO SQL with compile-time annotations.

> **Status: Phase 1 technical-feasibility prototype.** The API and generated DAO integration are experimental. Do not use this prototype in production yet.

## Project coordinates

- Project/repository: `RoomKit`
- Package: `net.khoango.roomkit`
- License: Apache-2.0
- Minimum Android SDK: 23
- JDK: 17

## Toolchain

Versions are pinned in `gradle/libs.versions.toml` for reproducible builds. They are not dynamic `latest` selectors.

| Component | Version |
|---|---:|
| Kotlin | 2.4.21 |
| KSP | 2.3.14 |
| AndroidX Room 2.x | 2.8.5 |
| Android Gradle Plugin | 8.13.2 |
| Gradle | 8.13 |
| JDK | 17 |

Check the compatibility matrix before upgrading any of these versions.

## Modules

```text
RoomKit/
├── roomkit-annotations/  # @RoomKitDao and @SelectAll
├── roomkit-processor/    # Combined KSP processor + source generator
├── roomkit-sample/       # Android sample app
├── gradle/
├── README.md
└── LICENSE
```

## Quick example

### 1. Define a Room entity

```kotlin
package net.khoango.roomkit.sample.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val caption: String,
)
```

### 2. Declare one DAO using both annotation sets

```kotlin
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import kotlinx.coroutines.flow.Flow
import net.khoango.roomkit.RoomKitDao
import net.khoango.roomkit.SelectAll

@RoomKitDao
interface JournalEntryDao {
    // Use Room's annotation for functionality Room already provides.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: JournalEntryEntity): Long

    // Use RoomKit only for the higher-level convenience query.
    @SelectAll
    fun observeAll(): Flow<List<JournalEntryEntity>>
}
```

RoomKit does not create replacement annotations for `@Insert`, `@Update`, `@Delete`,
`@Query`, `@Transaction`, or other built-in Room features. Those remain the official
AndroidX Room annotations and are processed by Room.

### 3. Expose the DAO from the database

```kotlin
@Database(
    entities = [JournalEntryEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class SampleDatabase : RoomDatabase() {
    // Prototype-only generated type; a public API without this suffix is a separate
    // integration milestone and is not claimed as solved in this version.
    abstract fun journalEntries(): JournalEntryDao_RoomKit
}
```

### 4. Use it

```kotlin
val database = Room.databaseBuilder(
    context,
    SampleDatabase::class.java,
    "roomkit-sample.db",
).build()

database.journalEntries().insert(
    JournalEntryEntity(caption = "Hello from RoomKit")
)

database.journalEntries().observeAll().collect { entries ->
    entries.forEach { entry ->
        println(entry.caption)
    }
}
```

The sample demonstrates a normal Room `@Insert` and RoomKit `@SelectAll` declared on
the same DAO interface. RoomKit does not wrap or rename Room's standard annotations.

## Generated DAO design

KSP cannot edit an existing Kotlin interface. RoomKit therefore generates a sibling interface:

```kotlin
@Dao
public interface JournalEntryDao_RoomKit : JournalEntryDao {
    @Query("SELECT * FROM `journal_entries`")
    override fun observeAll(): Flow<List<JournalEntryEntity>>
}
```

Room's KSP compiler must process this generated interface and generate the concrete database implementation. This cross-processor integration is the primary Phase 1 experiment.

## Build and run

Requirements:

- JDK 17+
- Android SDK Platform 36
- Gradle 8.13 (the included bootstrap script downloads Gradle if necessary)

```bash
./gradlew :roomkit-sample:assembleDebug
./gradlew :roomkit-sample:assembleDebugAndroidTest
```

Run the instrumentation test on an API 23+ emulator/device:

```bash
./gradlew :roomkit-sample:connectedDebugAndroidTest
```

Inspect generated source under:

```text
roomkit-sample/build/generated/ksp/debug/kotlin/
```

Inspect Room schema JSON under:

```text
roomkit-sample/schemas/
```

The included `gradlew` is a lightweight bootstrap script, not the official Gradle Wrapper JAR. Generate and commit the official wrapper with:

```bash
./gradlew wrapper --gradle-version 8.13 --distribution-type bin
```

## Phase 1 scope and limitations

- Only the custom `@SelectAll` annotation is implemented; standard Room DAO annotations are reused directly.
- Supported return types: `List<Entity>` and `Flow<List<Entity>>`.
- `@SelectAll` methods must have no parameters.
- The entity must use `androidx.room.Entity`.
- The processor reads `@Entity(tableName = ...)`; if omitted, it uses the entity class name.
- No primary-key operations, delete operations, update operations, composite-key support, or Maven publication configuration yet.
- The repository has not been verified with a successful Android Gradle build in this environment.

## Next milestones

1. Verify that Room KSP accepts `JournalEntryDao_RoomKit`, including inherited `@Insert`, generates the database implementation and schema, and passes the instrumentation test.
2. Design a public database/DAO access API that does not require users to mention the generated `_RoomKit` type. This is not solved by the current sibling-interface prototype: KSP cannot add an abstract DAO accessor to an existing `RoomDatabase` class or modify the original DAO declaration.

## License

Apache License 2.0. See [LICENSE](LICENSE).
