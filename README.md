# RoomKit

[![RoomKit CI](https://github.com/vankhoango/RoomKit/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/vankhoango/RoomKit/actions/workflows/ci.yml)

**Utility annotations for Android Room**

## SelectAll — Room vs. RoomKit

**Room**

```kotlin
@Query("SELECT * FROM journal_entries")
fun observeAll(): Flow<List<JournalEntryEntity>>
```

**RoomKit**

```kotlin
@SelectAll
fun observeAll(): Flow<List<JournalEntryEntity>>
```

**Write the intent. Let RoomKit generate the SQL.**

Same DAO method. No handwritten SQL. RoomKit resolves the table from the entity and generates the Room query at compile time.

RoomKit is a Kotlin compile-time extension for AndroidX Room that simplifies common SELECT and DELETE queries. Keep Room's database engine, SQL verification, transactions and observable queries while reducing handwritten SQL in routine DAO methods.

> RoomKit 1.0.0 is in preparation and supports Room 3 only. Maven Central publication is pending.

## Installation

RoomKit is distributed as two Gradle dependencies: a runtime library and a KSP compiler. The following configuration is intended for the upcoming 1.0.0 release; the artifacts are not yet available on Maven Central.

Ensure `google()` and `mavenCentral()` are configured in your project's dependency repositories. Apply the KSP plugin (`com.google.devtools.ksp`) to your Android module using a version compatible with your Kotlin toolchain.

In your module's `build.gradle.kts`:

```kotlin
dependencies {
    implementation("net.khoango.roomkit:roomkit-runtime:1.0.0")
    ksp("net.khoango.roomkit:roomkit-compiler:1.0.0")

    implementation("androidx.room3:room3-runtime:3.0.3")
    ksp("androidx.room3:room3-compiler:3.0.3")
    implementation("androidx.sqlite:sqlite-bundled:2.6.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}
```

Both KSP processors are required. RoomKit generates the declarations that Room compiles. Keep exported schemas in version control. The tested baseline uses Room 3.0.3, Kotlin 2.3.21 and KSP 2.3.14; the sample supports Android API 23 and above.

## Room vs. RoomKit

| Capability | Room | RoomKit + Room |
|---|---|---|
| Common SELECT queries | Handwritten `@Query` SQL | Intent-based annotations |
| Delete by primary key | `@Query` or entity-based `@Delete` | `@DeleteById` accepts the key directly |
| Delete every row | `@Query` or database-wide clearing | Table-specific `@DeleteAll` |
| Table and column names | Written in SQL strings | Resolved from entity metadata for supported queries |
| SQL validation | Room compiler | RoomKit checks plus Room compiler |
| Custom SQL, joins and projections | `@Query` | Keep using Room `@Query` |
| Insert, update, entity deletion | Native Room annotations | Same native annotations |
| Runtime engine | Room | Room; no separate query engine |

Room already supports compile-time SQL checking and Flow. RoomKit adds a convenience layer, not a new database engine. It does not promise faster SQL execution. For complex queries, handwritten SQL can be clearer.

## Query and delete examples

All examples use `JournalEntryEntity`, mapped to `journal_entries`, with a `Long` primary key named `id` and a `String` property named `caption`. Room snippets use `androidx.room3.Query`; RoomKit snippets use annotations from `net.khoango.roomkit`.

### SelectAll: sorting and limit

**Room**

```kotlin
@Query("SELECT * FROM journal_entries ORDER BY id DESC LIMIT 5")
fun observeLatestFive(): Flow<List<JournalEntryEntity>>
```

**RoomKit**

```kotlin
@SelectAll(orderBy = "id", descending = true, limit = 5)
fun observeLatestFive(): Flow<List<JournalEntryEntity>>
```

### SelectById

**Room**

```kotlin
@Query("SELECT * FROM journal_entries WHERE id = :id")
suspend fun findById(id: Long): JournalEntryEntity?
```

**RoomKit**

```kotlin
@SelectById
suspend fun findById(id: Long): JournalEntryEntity?
```

### SelectWhere

**Room**

```kotlin
@Query("SELECT * FROM journal_entries WHERE caption = :caption")
fun observeByCaption(caption: String): Flow<List<JournalEntryEntity>>
```

**RoomKit**

```kotlin
@SelectWhere("caption")
fun observeByCaption(caption: String): Flow<List<JournalEntryEntity>>
```

### SelectWhere: range

**Room**

```kotlin
@Query("SELECT * FROM journal_entries WHERE id >= :min AND id <= :max ORDER BY id")
suspend fun findRange(min: Long, max: Long): List<JournalEntryEntity>
```

**RoomKit**

```kotlin
@SelectWhere("id", operator = WhereOperator.GREATER_THAN_OR_EQUAL,
    and = [WhereCondition("id", WhereOperator.LESS_THAN_OR_EQUAL)], orderBy = "id")
suspend fun findRange(min: Long, max: Long): List<JournalEntryEntity>
```

### Count

**Room**

```kotlin
@Query("SELECT COUNT(*) FROM journal_entries")
suspend fun countAll(): Long
```

**RoomKit**

```kotlin
@Count(entity = JournalEntryEntity::class)
suspend fun countAll(): Long
```

### Exists

**Room**

```kotlin
@Query("SELECT EXISTS(SELECT 1 FROM journal_entries WHERE id = :id)")
suspend fun existsById(id: Long): Boolean
```

**RoomKit**

```kotlin
@Exists(entity = JournalEntryEntity::class, property = "id")
suspend fun existsById(id: Long): Boolean
```

### DeleteAll

**Room**

```kotlin
@Query("DELETE FROM journal_entries")
suspend fun deleteAll(): Int
```

**RoomKit**

```kotlin
@DeleteAll(entity = JournalEntryEntity::class)
suspend fun deleteAll(): Int
```

### DeleteById

**Room**

```kotlin
@Query("DELETE FROM journal_entries WHERE id = :id")
suspend fun deleteById(id: Long): Int
```

**RoomKit**

```kotlin
@DeleteById(entity = JournalEntryEntity::class)
suspend fun deleteById(id: Long): Int
```

`@DeleteAll` is destructive: it deletes all rows in one table, not all tables or the schema. Both delete annotations also support `Unit` instead of `Int`.

## Quick start

After adding the dependencies above, declare your entity, DAO and database.

```kotlin
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.Insert
import androidx.room3.RoomDatabase
import kotlinx.coroutines.flow.Flow
import net.khoango.roomkit.*

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val caption: String,
)

@RoomKitDao
interface JournalEntryDao {
    @Insert
    suspend fun insert(entry: JournalEntryEntity): Long

    @SelectAll
    fun observeAll(): Flow<List<JournalEntryEntity>>

    @DeleteById(entity = JournalEntryEntity::class)
    suspend fun deleteById(id: Long): Int
}

@RoomKitDatabase(entities = [JournalEntryEntity::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun journalEntries(): JournalEntryDao
}
```

RoomKit automatically generates `buildAppDatabase(AppDatabase::class, context, name)` and `buildInMemoryAppDatabase(AppDatabase::class, context)` in the package of `AppDatabase`. Both return `AppDatabase` and accept an optional Room builder configuration lambda. No manual factory implementation is needed.

In a suspend function, with the generated factory in scope:

```kotlin
val database = buildAppDatabase(AppDatabase::class, context.applicationContext, "app.db")
val dao = database.journalEntries()
val id = dao.insert(JournalEntryEntity(caption = "Hello RoomKit"))
val deleted = dao.deleteById(id)
```

The public database and DAO types remain your original declarations.

## Documentation

- [Query API reference](docs/query.md)
- [Delete API reference](docs/delete.md)
- [Entities, databases and Room interoperability](docs/integration.md)
- [Architecture and generated code](docs/architecture.md)
- [Limitations and roadmap](docs/limitations.md)

## License

Apache-2.0. See the repository's LICENSE file.
