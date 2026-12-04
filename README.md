# RoomKit

**Write the intent. Let RoomKit generate the SQL.**

RoomKit is a Kotlin compile-time extension for AndroidX Room 3. Express common SELECT and DELETE operations with annotations while keeping Room's database engine, SQL validation and reactive queries.

## Room vs. RoomKit

**Room**

```kotlin
@Query("SELECT * FROM TodoEntity")
fun getAll(): Flow<List<TodoEntity>>

@Query("SELECT * FROM TodoEntity WHERE completed = 1")
fun getCompleted(): Flow<List<TodoEntity>>

@Query("DELETE FROM TodoEntity WHERE id = :id")
suspend fun deleteById(id: Long): Int
```

**RoomKit**

```kotlin
@SelectAll
fun getAll(): Flow<List<TodoEntity>>

@SelectWhere(property = "completed", value = "true")
fun getCompleted(): Flow<List<TodoEntity>>

@DeleteById(TodoEntity::class)
suspend fun deleteById(id: Long): Int
```
**And More**

Keep native Room annotations for inserts, updates and custom SQL. RoomKit does not replace Room or promise faster SQL execution.

## Installation

```kotlin
//Project root build.grade.kts
plugins {
    id("com.google.devtools.ksp") version "2.3.15" apply false
}

//app or module build.grade.kts
plugins {
    id("com.google.devtools.ksp")
}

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

| Documentation | Description |
|---|---|
| [Tutorial](tutorial.md) | Getting Started with RoomKit. |
| [Installation](installation.md) | Room and RoomKit Installation. |
| [Integration](integration.md) | Integrate RoomKit into real-world applications. |
| [Queries](query.md) | Explore all selection annotations. |
| [Conditions](conditions.md) | Use comparison operators, constants, AND, and OR conditions. |
| [Count and Exists](count-and-exists.md) | Explore scalar and observable queries. |
| [Deletions](delete.md) | Explore supported deletion operations. |
| [Sorting and Pagination](sorting-and-pagination.md) | Sort records and retrieve pages of data. |
| [Limitations](limitations.md) | Understand supported and unsupported capabilities. |
| [API Reference](api-reference.md) | Explore public annotation declarations. |
| [AI Integration](ai-integration.md) | Use RoomKit with AI coding assistants. |
- [Contributing](CONTRIBUTING.md)

## Compatibility

Room 3.0.3; repository baseline Kotlin 2.4.21, KSP 2.3.14, JVM 17 and Android minSdk 23. Other combinations are not established by this baseline.

## License

[Apache 2.0](LICENSE).
