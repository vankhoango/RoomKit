# RoomKit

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

> Development preview: Phase 3.7 feature baseline. All builds and tests through this phase were reported passing by the project maintainer. Phase 3.8 hardening is pending.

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

All examples use `JournalEntryEntity`, mapped to `journal_entries`, with a `Long` primary key named `id` and a `String` property named `caption`. Room snippets use `androidx.room.Query`; RoomKit snippets use annotations from `net.khoango.roomkit`.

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

Use the local `roomkit-annotations` and `roomkit-processor` modules with Room's own KSP compiler. See [installation](docs/installation.md) for configuration.

```kotlin
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Insert
import androidx.room.RoomDatabase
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
    abstract fun journalEntryDao(): JournalEntryDao
}
```

RoomKit automatically generates `buildAppDatabase(AppDatabase::class, context, name)` and `buildInMemoryAppDatabase(AppDatabase::class, context)` in the package of `AppDatabase`. Both return `AppDatabase` and accept an optional Room builder configuration lambda. No manual factory implementation is needed.

In a suspend function, with the generated factory in scope:

```kotlin
val database = buildAppDatabase(AppDatabase::class, context, "app.db")
val dao = database.journalEntryDao()
val id = dao.insert(JournalEntryEntity(caption = "Hello RoomKit"))
val deleted = dao.deleteById(id)
```

The public database and DAO types remain your original declarations.

## Documentation

- [Installation and configuration](docs/installation.md)
- [Query API reference](docs/query.md)
- [Delete API reference](docs/delete.md)
- [Entities, databases and Room interoperability](docs/integration.md)
- [Architecture and generated code](docs/architecture.md)
- [Testing and troubleshooting](docs/testing.md)
- [Limitations and roadmap](docs/limitations.md)

## License

Apache-2.0. See the repository's LICENSE file.
