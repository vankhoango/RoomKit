# Integration

[README](../README.md)

## Minimal database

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

Reuse the database instance. Use application context for a long-lived database. Call suspend DAO methods from a coroutine and collect Flow with lifecycle awareness. Configure Room schema export when enabled.

For an isolated first exercise, use an in-memory database:

```kotlin
suspend fun runTutorial(context: android.content.Context) {
    val database = buildInMemoryAppDatabase(AppDatabase::class, context)
    try {
        val dao = database.todoDao()
        val id = dao.insert(TodoEntity(title = "Learn RoomKit"))
        check(dao.findById(id)?.title == "Learn RoomKit")
    } finally {
        database.close()
    }
}
```

Import the factories from `com.example.todo.data` when calling them from another package. See [Getting Started](tutorial.md) for a longer example.

## Existing databases

Preserve table and column names, schema version, migrations and builder configuration. Do not increment the schema version solely to rewrite a DAO query. Test existing database files before adoption. RoomKit does not automatically migrate Room 2 databases to Room 3. Use Room transaction APIs for operations that must execute atomically; separate suspend calls do not automatically share a transaction.

## Entity mapping

Use Room entities and persisted Kotlin property names in RoomKit conditions and sorting. For `@ColumnInfo(name = "body_text") val content: String`, use `content`, not `body_text`. Composite keys declared in `Entity.primaryKeys` follow the declared column order.

## Database factories

`@RoomKitDatabase(entities, version, exportSchema = true)` marks an abstract RoomDatabase subclass. Expose original DAO interfaces via abstract parameterless accessors. Do not combine it with native `@Database` on the same class. Use `@RoomKitDao` on interfaces rather than native `@Dao` for RoomKit methods.

```kotlin
val testDatabase = buildInMemoryAppDatabase(AppDatabase::class, context)
```

Both factories accept an optional trailing Room builder configuration lambda. Configure migrations or a custom driver there if your app needs them. RoomKit leaves default driver selection to Room. Close test databases after use. Do not reference generated implementation types.

## Native Room interoperability

Keep native `@Insert`, `@Update`, `@Upsert`, `@Delete`, `@Query` and `@Transaction` from `androidx.room3` where appropriate. Do not combine a RoomKit query annotation with another query annotation on the same method. Use native queries for joins, projections and custom SQL. Validate migrations on real existing schemas before switching a shipped database to RoomKit.

## Koin dependency injection

With Koin Android installed in the consumer app, register the original database and DAO types. Import the generated `buildAppDatabase` function from the database package.

```kotlin
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val databaseModule = module {
    single<AppDatabase> {
        buildAppDatabase(AppDatabase::class, androidContext(), "app.db")
    }
    single<TodoDao> { get<AppDatabase>().todoDao() }
}
```

Include `databaseModule` in your application's `startKoin` configuration. Koin is optional and is not a RoomKit dependency.

## Koin Annotations

If your app uses Koin Annotations and its compiler plugin, scan the application package rather than only the DI package. Example assumes the database and DAO are in `com.example.todo.data`.

```kotlin
package com.example.todo.di

import android.content.Context
import com.example.todo.data.AppDatabase
import com.example.todo.data.TodoDao
import com.example.todo.data.buildAppDatabase
import org.koin.core.annotation.*

@Module
@Configuration
@ComponentScan("com.example.todo")
class AppModule {
    @Singleton
    fun provideDatabase(context: Context): AppDatabase =
        buildAppDatabase(AppDatabase::class, context, "app.db")

    @Singleton
    fun provideTodoDao(database: AppDatabase): TodoDao = database.todoDao()
}
```

Annotate the ViewModel with `@KoinViewModel` (from `org.koin.core.annotation`), supply Android context at Koin startup and ensure the configuration is loaded using the startup API supported by your Koin version. This is an integration example, not a tested Koin compatibility matrix.
