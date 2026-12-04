# Getting Started with RoomKit

[README](../README.md)

This tutorial walks you through creating your first database using RoomKit and AndroidX Room 3.

You will learn how to define entities, create DAOs, initialize a database, insert records, query data, observe changes, and delete records using RoomKit.

RoomKit works alongside native Room, allowing you to simplify common database operations without writing repetitive SQL statements.

## 1. Installation

Before starting, configure Room 3, RoomKit, and KSP in your Android project.

Add the following dependencies to your application module's `build.gradle.kts`:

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

Both Room and RoomKit require their respective KSP processors.

See [Installation](installation.md) for the complete Gradle configuration.

## 2. Create an entity

RoomKit uses standard Room entities. No additional entity annotations are required.

Create a file named `TodoEntity.kt`:

```kotlin
package com.example.todo.data

import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "todos")
data class TodoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val completed: Boolean = false,
    val priority: Int = 0,
    val completedAt: Long? = null
)
```

Each `TodoEntity` represents a task stored in the `todos` database table.

The primary key is automatically generated when a new task is inserted.

## 3. Create a DAO

Create a file named `TodoDao.kt`.

Instead of using Room's `@Dao`, annotate the interface with `@RoomKitDao`.

```kotlin
package com.example.todo.data

import androidx.room3.Insert
import androidx.room3.Update
import androidx.room3.Delete
import kotlinx.coroutines.flow.Flow
import net.khoango.roomkit.*

@RoomKitDao
interface TodoDao {

    @Insert
    suspend fun insert(todo: TodoEntity): Long

    @Update
    suspend fun update(todo: TodoEntity): Int

    @Delete
    suspend fun delete(todo: TodoEntity): Int

    @SelectAll(orderBy = "id")
    suspend fun getAll(): List<TodoEntity>

    @SelectAll(orderBy = "id")
    fun observeAll(): Flow<List<TodoEntity>>

    @SelectById
    suspend fun findById(id: Long): TodoEntity?

    @SelectWhere(property = "completed")
    suspend fun findByStatus(
        completed: Boolean
    ): List<TodoEntity>

    @SelectWhere(
        property = "completed",
        value = "false"
    )
    suspend fun findPending(): List<TodoEntity>

    @Count(TodoEntity::class)
    suspend fun countAll(): Long

    @Exists(
        entity = TodoEntity::class,
        property = "id"
    )
    suspend fun existsById(id: Long): Boolean

    @DeleteById(TodoEntity::class)
    suspend fun deleteById(id: Long): Int

    @DeleteWhere(
        entity = TodoEntity::class,
        property = "completed",
        value = "true"
    )
    suspend fun deleteCompleted(): Int
}
```

Notice that native Room annotations such as `@Insert`, `@Update`, and `@Delete` coexist with RoomKit annotations.

RoomKit generates the corresponding Room queries at compile time.

You do not need to write SQL for these common operations.

## 4. Create a database

Create a file named `AppDatabase.kt`.

Use `@RoomKitDatabase` instead of Room's native `@Database` annotation.

```kotlin
package com.example.todo.data

import androidx.room3.RoomDatabase
import net.khoango.roomkit.RoomKitDatabase

@RoomKitDatabase(
    entities = [TodoEntity::class],
    version = 1
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun todoDao(): TodoDao
}
```

The database declaration specifies:

- The entities included in the database.
- The database schema version.
- The available DAO interfaces.

Configure Room's schema export location when schema export is enabled.

Do not combine `@RoomKitDatabase` and `@Database` on the same class.

## 5. Build and initialize the database

Build your Android project to allow KSP to generate the required database declarations and factory functions.

Import the generated `buildAppDatabase` function from the database package.

```kotlin
import com.example.todo.data.AppDatabase
import com.example.todo.data.buildAppDatabase

val database = buildAppDatabase(
    AppDatabase::class,
    context.applicationContext,
    "app.db"
)
```

Retrieve the DAO:

```kotlin
val dao = database.todoDao()
```

The database and DAO retain their original types:

```kotlin
val database: AppDatabase = buildAppDatabase(
    AppDatabase::class,
    context.applicationContext,
    "app.db"
)

val dao: TodoDao = database.todoDao()
```

These are equivalent initialization examples. Create the database only once and reuse it throughout the application.

You do not need to reference generated implementation classes directly.

## 6. Insert records

Use Room's native `@Insert` method to add tasks.

```kotlin
val firstId = dao.insert(
    TodoEntity(
        title = "Learn RoomKit",
        priority = 3
    )
)

val secondId = dao.insert(
    TodoEntity(
        title = "Build an Android app",
        priority = 2
    )
)

val thirdId = dao.insert(
    TodoEntity(
        title = "Read RoomKit documentation",
        completed = true
    )
)
```

The insert method returns the generated primary key of the inserted record.

All suspend DAO methods in this tutorial must be called from a coroutine or another suspend function.

## 7. Select records

### Select all records

The `@SelectAll` annotation retrieves all records from the entity table.

```kotlin
@SelectAll(orderBy = "id")
suspend fun getAll(): List<TodoEntity>
```

Usage:

```kotlin
val todos = dao.getAll()
```

Equivalent SQL:

```sql
SELECT * FROM todos
ORDER BY id ASC
```

The entity type is inferred from the method's return type.

### Select by primary key

Use `@SelectById` to retrieve a specific record.

```kotlin
@SelectById
suspend fun findById(id: Long): TodoEntity?
```

Usage:

```kotlin
val todo = dao.findById(firstId)
```

Equivalent SQL:

```sql
SELECT * FROM todos
WHERE id = :id
```

The method returns `null` when no matching record exists.

### Select by condition

Use `@SelectWhere` to filter records by a persisted entity property.

```kotlin
@SelectWhere(property = "completed")
suspend fun findByStatus(
    completed: Boolean
): List<TodoEntity>
```

Retrieve completed tasks:

```kotlin
val completed = dao.findByStatus(true)
```

Retrieve pending tasks:

```kotlin
val pending = dao.findByStatus(false)
```

Equivalent SQL:

```sql
SELECT * FROM todos
WHERE completed = :completed
```

The method parameter supplies the filtering value.

### Select using a constant condition

When a filtering value is fixed, declare it directly in the annotation.

```kotlin
@SelectWhere(
    property = "completed",
    value = "false"
)
suspend fun findPending(): List<TodoEntity>
```

Usage:

```kotlin
val pending = dao.findPending()
```

Equivalent SQL:

```sql
SELECT * FROM todos
WHERE completed = 0
```

No filtering parameter is required because the condition is defined in the annotation.

See [Query Reference](query.md) and [Conditions](conditions.md) for more selection and filtering options.

## 8. Count records and check existence

### Count records

Use `@Count` to retrieve the number of records in a table.

```kotlin
@Count(TodoEntity::class)
suspend fun countAll(): Long
```

Usage:

```kotlin
val total = dao.countAll()
```

Equivalent SQL:

```sql
SELECT COUNT(*) FROM todos
```

The result is `0L` when the table is empty.

### Check whether a record exists

Use `@Exists` to determine whether a matching record exists.

```kotlin
@Exists(
    entity = TodoEntity::class,
    property = "id"
)
suspend fun existsById(id: Long): Boolean
```

Usage:

```kotlin
val exists = dao.existsById(firstId)
```

Equivalent SQL:

```sql
SELECT EXISTS(
    SELECT 1 FROM todos
    WHERE id = :id
)
```

The result is `true` when a matching record exists and `false` otherwise.

Both `@Count` and `@Exists` require an explicit entity because their return types cannot identify the database table.

See [Count and Exists](count-and-exists.md) for additional examples.

## 9. Update records

Continue using Room's native `@Update` annotation to update entity objects.

```kotlin
@Update
suspend fun update(todo: TodoEntity): Int
```

Retrieve a task and mark it as completed:

```kotlin
val todo = dao.findById(firstId)

if (todo != null) {
    dao.update(
        todo.copy(
            completed = true,
            completedAt = System.currentTimeMillis()
        )
    )
}
```

The return value represents the number of affected rows.

RoomKit does not replace Room's existing insertion and update capabilities.

## 10. Delete records

### Delete by primary key

Use `@DeleteById` to delete a specific record without retrieving the entity first.

```kotlin
@DeleteById(TodoEntity::class)
suspend fun deleteById(id: Long): Int
```

Usage:

```kotlin
val deleted = dao.deleteById(secondId)
```

Equivalent SQL:

```sql
DELETE FROM todos
WHERE id = :id
```

### Delete by condition

Use `@DeleteWhere` to delete records matching a condition.

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "completed",
    value = "true"
)
suspend fun deleteCompleted(): Int
```

Usage:

```kotlin
val deleted = dao.deleteCompleted()
```

Equivalent SQL:

```sql
DELETE FROM todos
WHERE completed = 1
```

This operation deletes all completed tasks while leaving pending tasks unchanged.

Deletion methods can return `Int` to report affected rows or `Unit` when the result is not needed.

Always verify that destructive operations match the intended application behavior.

See [Delete Reference](delete.md) for additional deletion operations and safety considerations.

## 11. Observe database changes

RoomKit supports observable queries using Kotlin Flow.

```kotlin
@SelectAll(orderBy = "id")
fun observeAll(): Flow<List<TodoEntity>>
```

Collect the query results from an appropriate coroutine scope:

```kotlin
dao.observeAll().collect { todos ->
    todos.forEach { todo ->
        println(todo.title)
    }
}
```

Room manages query invalidation and provides updated results when relevant database changes occur.

RoomKit does not introduce a separate observation mechanism.

### One-shot and observable queries

| Query type | Method declaration | Result |
|---|---|---|
| One-shot | `suspend fun` | A single query result |
| Observable | `fun` | A Flow of query results |

Use one-shot queries when you need a result once.

Use observable queries when the application should react to database changes.

Applications using Jetpack Compose, Activities, Fragments, or ViewModels should collect Flow values with appropriate lifecycle awareness.

## 12. Run your first RoomKit example

The following suspend function demonstrates insertion, selection, filtering, counting, existence checks, updating, and deletion using the DAO created earlier.

```kotlin
suspend fun runRoomKitExample(dao: TodoDao) {

    // Insert records
    val firstId = dao.insert(
        TodoEntity(
            title = "Learn RoomKit",
            priority = 3
        )
    )

    val secondId = dao.insert(
        TodoEntity(
            title = "Build an Android app",
            priority = 2
        )
    )

    // Select all records
    val todos = dao.getAll()
    println("All tasks: $todos")

    // Select by primary key
    val todo = dao.findById(firstId)
    println("Selected task: $todo")

    // Count records
    val total = dao.countAll()
    println("Total tasks: $total")

    // Check existence
    val exists = dao.existsById(firstId)
    println("Task exists: $exists")

    // Update a record
    if (todo != null) {
        dao.update(
            todo.copy(
                completed = true,
                completedAt = System.currentTimeMillis()
            )
        )
    }

    // Select pending records
    val pending = dao.findPending()
    println("Pending tasks: $pending")

    // Delete a record by primary key
    val deletedById = dao.deleteById(secondId)
    println("Deleted by ID: $deletedById")

    // Delete completed records
    val deletedCompleted = dao.deleteCompleted()
    println("Deleted completed: $deletedCompleted")

    // Count remaining records
    println("Remaining tasks: ${dao.countAll()}")
}
```

For an isolated demonstration, create an in-memory database:

```kotlin
import com.example.todo.data.AppDatabase
import com.example.todo.data.buildInMemoryAppDatabase

suspend fun runTutorial(context: Context) {

    val database = buildInMemoryAppDatabase(
        AppDatabase::class,
        context
    )

    try {
        runRoomKitExample(database.todoDao())
    } finally {
        database.close()
    }
}
```

Import `android.content.Context` and invoke `runTutorial()` from a coroutine.

Using an in-memory database ensures that the tutorial does not modify the application's persistent database.

### Expected results

Starting with an empty database, the example performs the following operations:

| Operation | Result |
|---|---|
| Insert two tasks | 2 records |
| Select all tasks | 2 records |
| Count tasks | 2 |
| Check the first task | `true` |
| Complete the first task | 1 completed task |
| Select pending tasks | 1 pending task |
| Delete the second task | 1 affected row |
| Delete completed tasks | 1 affected row |
| Count remaining tasks | 0 |

The in-memory database is closed after the example completes.

## 13. Room vs. RoomKit

You have now implemented several database operations without manually writing SQL.

Consider the difference between native Room queries and RoomKit annotations.

### Native Room

```kotlin
@Query("SELECT * FROM todos ORDER BY id ASC")
suspend fun getAll(): List<TodoEntity>

@Query("SELECT * FROM todos WHERE id = :id")
suspend fun findById(id: Long): TodoEntity?

@Query("SELECT COUNT(*) FROM todos")
suspend fun countAll(): Long

@Query("DELETE FROM todos WHERE completed = 1")
suspend fun deleteCompleted(): Int
```

### RoomKit

```kotlin
@SelectAll(orderBy = "id")
suspend fun getAll(): List<TodoEntity>

@SelectById
suspend fun findById(id: Long): TodoEntity?

@Count(TodoEntity::class)
suspend fun countAll(): Long

@DeleteWhere(
    entity = TodoEntity::class,
    property = "completed",
    value = "true"
)
suspend fun deleteCompleted(): Int
```

Both approaches use Room and SQLite.

RoomKit allows developers to describe common database operations through declarative annotations while preserving access to native Room whenever more complex queries are required.

## 14. Next steps

You have learned how to:

- Define a standard Room entity.
- Create a RoomKit DAO.
- Declare a RoomKit database.
- Initialize persistent and in-memory databases.
- Insert and update entity objects.
- Select and filter records.
- Count records and check existence.
- Delete records.
- Observe database changes using Flow.
- Combine RoomKit with native Room.

Continue exploring RoomKit through the following guides:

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

RoomKit simplifies common database operations without replacing Room or restricting access to its capabilities.

**Write the intent. Let RoomKit generate the SQL.**