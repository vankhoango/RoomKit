# RoomKit

**Write the intent. Let RoomKit generate the SQL.**

RoomKit is a Kotlin compile-time extension for AndroidX Room 3. Express common SELECT and DELETE operations with annotations while keeping Room's database engine, SQL validation and reactive queries.

## Installation

> Pre-release: the following coordinates target the planned stable 1.0.0 release. They are not a claim of Maven Central availability.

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

See [installation](docs/installation.md) for requirements.

## Room vs. RoomKit

**Room**

```kotlin
@Query("SELECT * FROM journal_entries ORDER BY id DESC")
fun observeAll(): Flow<List<JournalEntryEntity>>
```

**RoomKit**

```kotlin
@SelectAll(orderBy = "id", descending = true)
fun observeAll(): Flow<List<JournalEntryEntity>>
```

Keep native Room annotations for inserts, updates and custom SQL. RoomKit does not replace Room or promise faster SQL execution.

## Quick start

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
    val note: String? = null,
)

@RoomKitDao
interface JournalEntryDao {
    @Insert
    suspend fun insert(entry: JournalEntryEntity): Long

    @SelectAll
    fun observeAll(): Flow<List<JournalEntryEntity>>

    @SelectById
    suspend fun findById(id: Long): JournalEntryEntity?
}

@RoomKitDatabase(entities = [JournalEntryEntity::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun journalEntryDao(): JournalEntryDao
}
```

Build the project, then use the generated factory from the database package:

```kotlin
val database = buildAppDatabase(AppDatabase::class, context, "app.db")
val dao = database.journalEntryDao()
```

Reuse the database instance. Call suspend DAO methods from a coroutine and collect Flow with lifecycle awareness.

## Supported annotations

| Purpose | Annotations |
|---|---|
| Read entities | `SelectAll`, `SelectOne`, `SelectById`, `SelectByIds`, `SelectWhere` |
| Scalar queries | `Count`, `Exists` |
| Delete rows | `DeleteAll`, `DeleteById`, `DeleteByIds`, `DeleteWhere` |
| Integration | `RoomKitDao`, `RoomKitDatabase` |

## Documentation

- [Integration](docs/integration.md)
- [Queries](docs/query.md)
- [Deletion](docs/delete.md)
- [Limitations](docs/limitations.md)
- [AI integration](docs/ai-integration.md) and [AI reference](llms-full.txt)
- [Contributing](CONTRIBUTING.md)

## Compatibility

Room 3.0.3; repository baseline Kotlin 2.4.21, KSP 2.3.14, JVM 17 and Android minSdk 23. Other combinations are not established by this baseline.

## License

[Apache 2.0](LICENSE).
