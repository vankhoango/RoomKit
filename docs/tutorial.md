# Getting Started

[README](../README.md) · [Installation](installation.md)

Create a small Todo database using RoomKit. Configure both KSP processors as described in Installation. Put the following declarations in your data package.

```kotlin
package com.example.todo.data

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

    @SelectAll(orderBy = "id")
    fun observeAll(): Flow<List<TodoEntity>>

    @Count(TodoEntity::class)
    suspend fun countAll(): Long

    @DeleteById(TodoEntity::class)
    suspend fun deleteById(id: Long): Int

    @SelectById
    suspend fun findById(id: Long): TodoEntity?
}

@RoomKitDatabase(entities = [TodoEntity::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun todoDao(): TodoDao
}
```

Build the project to generate the database factories. Import them from the database package when calling from another package.

## Try the database

Run this suspend function from a coroutine with an Android context. The in-memory database keeps the exercise isolated from persistent application data.

```kotlin
suspend fun runTutorial(context: android.content.Context) {
    val database = buildInMemoryAppDatabase(AppDatabase::class, context)
    try {
        val dao = database.todoDao()
        val id = dao.insert(TodoEntity(title = "Learn RoomKit"))
        check(dao.findById(id)?.title == "Learn RoomKit")
        check(dao.countAll() == 1L)
        check(dao.deleteById(id) == 1)
        check(dao.findById(id) == null)
        check(dao.countAll() == 0L)
    } finally {
        database.close()
    }
}
```

The expected result is that all checks pass. For persistent storage, use `buildAppDatabase(AppDatabase::class, context, "app.db")` and reuse the database instance. Configure Room schema export and migrations as appropriate.

Observe changes using `dao.observeAll()` and collect the Flow with lifecycle awareness. Native Room handles insertion; RoomKit generates the selection, count and deletion queries.

Next: [Integration](integration.md), [Selection](query.md), [Conditions and operators](conditions.md).
