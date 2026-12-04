# RoomKit

**Write the intent. Let RoomKit generate the SQL.**

RoomKit is a Kotlin compile-time extension for AndroidX Room 3. Express common SELECT and DELETE operations with annotations while keeping Room's database engine, SQL validation and reactive queries.

## Installation

> This guide targets RC02. Until its Maven Central deployment is published, use RC01 (without constant predicates) or a current local SNAPSHOT.

```kotlin
dependencies {
    // Room 3
    implementation("androidx.room3:room3-runtime:3.0.3")
    ksp("androidx.room3:room3-compiler:3.0.3")

    // RoomKit
    implementation("net.khoango.roomkit:roomkit-runtime:1.0.0-rc02")
    ksp("net.khoango.roomkit:roomkit-compiler:1.0.0-rc02")
}
```

See [installation](docs/installation.md) for requirements.

## Room vs. RoomKit

**Room**

```kotlin
@Query("SELECT * FROM todos ORDER BY id DESC")
fun observeAll(): Flow<List<TodoEntity>>
```

**RoomKit**

```kotlin
@SelectAll(orderBy = "id", descending = true)
fun observeAll(): Flow<List<TodoEntity>>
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

@Entity(tableName = "todos")
data class TodoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val completed: Boolean = false,
    val priority: Int = 0,
    val completedAt: Long? = null,
)

@RoomKitDao
interface TodoDao {
    @Insert
    suspend fun insert(item: TodoEntity): Long

    @SelectAll
    fun observeAll(): Flow<List<TodoEntity>>

    @SelectById
    suspend fun findById(id: Long): TodoEntity?
}

@RoomKitDatabase(entities = [TodoEntity::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun todoDao(): TodoDao
}
```

Build the project, then use the generated factory from the database package:

```kotlin
val database = buildAppDatabase(AppDatabase::class, context, "app.db")
val dao = database.todoDao()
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
- [Selection](docs/query.md)
- [Conditions and operators](docs/conditions.md)
- [Count and Exists](docs/count-and-exists.md)
- [Deletion](docs/delete.md)
- [Sorting and pagination](docs/sorting-and-pagination.md)
- [API reference](docs/api-reference.md)
- [Troubleshooting](docs/troubleshooting.md)
- [Limitations](docs/limitations.md)
- [AI integration](docs/ai-integration.md) and [AI reference](llms-full.txt)
- [Contributing](CONTRIBUTING.md)

## Compatibility

Room 3.0.3; repository baseline Kotlin 2.4.21, KSP 2.3.14, JVM 17 and Android minSdk 23. Other combinations are not established by this baseline.

## License

[Apache 2.0](LICENSE).
