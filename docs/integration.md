# Integration

[README](../README.md)

RoomKit integrates with AndroidX Room 3 through compile-time code generation using Kotlin Symbol Processing (KSP).

Applications continue to use standard Room entities, database capabilities, transactions, migrations, and observable queries while defining common database operations through RoomKit annotations.

RoomKit does not introduce a separate database engine or require a different application architecture.

Before following this guide, ensure that Room and RoomKit are configured as described in [Installation](installation.md).

## 1. Project structure

RoomKit does not require a specific project structure.

A typical Android application may organize its database components as follows:

```text
com.example.todo/
├── data/
│   ├── TodoEntity.kt
│   ├── TodoDao.kt
│   ├── AppDatabase.kt
│   └── TodoRepository.kt
├── di/
│   └── AppModule.kt
├── ui/
│   └── TodoViewModel.kt
└── TodoApplication.kt
```

This structure is an example rather than a RoomKit requirement.

Entities, DAOs, databases, repositories, and ViewModels can be organized according to the application's architecture.

---

## 2. Define an entity

RoomKit uses standard AndroidX Room entities.

No additional RoomKit entity annotation is required.

### TodoEntity.kt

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

This entity contains:

| Property | Type | Description |
|---|---|---|
| `id` | `Long` | Auto-generated primary key. |
| `title` | `String` | Task title. |
| `completed` | `Boolean` | Completion status. |
| `priority` | `Int` | Task priority. |
| `completedAt` | `Long?` | Optional completion timestamp. |

The database table is named `todos`.

RoomKit resolves the table name, persisted properties, column mappings, and primary keys from the Room entity declaration.

Standard Room entity features remain available, subject to RoomKit's supported query capabilities.

---

## 3. Define a DAO

Use `@RoomKitDao` to declare an interface containing RoomKit query methods.

Native Room annotations can be used within the same interface.

### TodoDao.kt

```kotlin
package com.example.todo.data

import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow
import net.khoango.roomkit.*

@RoomKitDao
interface TodoDao {

    @Insert
    suspend fun insert(item: TodoEntity): Long

    @Update
    suspend fun update(item: TodoEntity): Int

    @Delete
    suspend fun delete(item: TodoEntity): Int

    @SelectAll(orderBy = "id")
    fun observeAll(): Flow<List<TodoEntity>>

    @SelectById
    suspend fun findById(id: Long): TodoEntity?

    @SelectWhere(
        property = "completed",
        value = "false",
        sort = [
            SortCondition("priority", true),
            SortCondition("id")
        ]
    )
    fun observePending(): Flow<List<TodoEntity>>

    @SelectWhere(
        property = "completed",
        value = "true"
    )
    fun observeCompleted(): Flow<List<TodoEntity>>

    @Count(TodoEntity::class)
    fun observeCount(): Flow<Long>

    @Count(
        entity = TodoEntity::class,
        property = "completed",
        value = "false"
    )
    fun observePendingCount(): Flow<Long>

    @Exists(
        entity = TodoEntity::class,
        property = "id"
    )
    suspend fun existsById(id: Long): Boolean

    @DeleteById(TodoEntity::class)
    suspend fun deleteById(id: Long): Int

    @DeleteByIds(TodoEntity::class)
    suspend fun deleteByIds(ids: List<Long>): Int

    @DeleteWhere(
        entity = TodoEntity::class,
        property = "completed",
        value = "true"
    )
    suspend fun deleteCompleted(): Int

    @DeleteAll(TodoEntity::class)
    suspend fun deleteAll(): Int
}
```

RoomKit generates a Room-compatible DAO during compilation.

Application code continues to reference the original `TodoDao` interface.

### DAO requirements

- Declare the DAO as an interface.
- Annotate it with `@RoomKitDao`.
- Use supported RoomKit annotations for declarative queries.
- Use native Room annotations for other database operations.
- Use suspend methods for one-shot RoomKit queries.
- Use non-suspend methods for observable RoomKit queries returning Flow.
- Do not combine multiple query annotations on the same method.
- Do not reference generated DAO implementation types directly.

See [Query Reference](query.md), [Count and Exists](count-and-exists.md), and [Delete Reference](delete.md) for the supported operations.

---

## 4. Define a database

Use `@RoomKitDatabase` to declare the application's database.

The database class extends AndroidX Room's `RoomDatabase`.

### AppDatabase.kt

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

### RoomKitDatabase parameters

| Parameter | Default | Description |
|---|---|---|
| `entities` | Required | Room entities included in the database. |
| `version` | Required | Database schema version. |
| `exportSchema` | `true` | Whether Room exports the database schema. |

### Explicit schema export configuration

```kotlin
@RoomKitDatabase(
    entities = [TodoEntity::class],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun todoDao(): TodoDao
}
```

Configure Room's schema export location in the consumer project when schema export is enabled.

### Database requirements

- The database class must be abstract.
- The database class must extend `androidx.room3.RoomDatabase`.
- Annotate the database with `@RoomKitDatabase`.
- Include the required Room entities.
- Expose original DAO interfaces through abstract parameterless methods.
- Do not combine `@RoomKitDatabase` with native `@Database` on the same class.
- Do not expose generated RoomKit DAO types in application code.

---

## 5. Build the project

After declaring the entities, DAOs, and database, build the Android project.

RoomKit uses KSP to generate the Room-compatible declarations and database factory functions required by the application.

Both the Room and RoomKit KSP processors must be configured.

Generated factory functions become available from the package containing the database declaration.

For the database defined in this guide:

```kotlin
import com.example.todo.data.buildAppDatabase
import com.example.todo.data.buildInMemoryAppDatabase
```

If the generated functions are initially unresolved in Android Studio, build the project and allow the IDE to complete its indexing.

If generation fails, inspect the first relevant compilation or KSP error rather than only the unresolved references that follow it.

See [Troubleshooting](troubleshooting.md).

---

## 6. Create a persistent database

Use the generated `buildAppDatabase` factory to create a persistent database.

```kotlin
import com.example.todo.data.AppDatabase
import com.example.todo.data.buildAppDatabase

val database = buildAppDatabase(
    AppDatabase::class,
    context,
    "app.db"
)
```

Retrieve the DAO:

```kotlin
val dao = database.todoDao()
```

The returned database uses the original `AppDatabase` type.

The DAO accessor returns the original `TodoDao` interface.

Application code does not need to reference generated RoomKit implementation classes.

### Insert a record

```kotlin
val id = dao.insert(
    TodoEntity(
        title = "Learn RoomKit",
        priority = 3
    )
)
```

### Retrieve a record

```kotlin
val todo = dao.findById(id)
```

### Observe records

```kotlin
dao.observeAll().collect { todos ->
    // Update the application state
}
```

### Delete a record

```kotlin
val deleted = dao.deleteById(id)
```

Invoke suspend methods and collect Flow values from appropriate coroutine scopes.

### Database lifecycle

Create and reuse a database instance rather than creating a new instance for every database operation.

For most Android applications, an application-scoped database instance is appropriate.

Use the application context when constructing a long-lived database instance.

---

## 7. Create an in-memory database

Use the generated `buildInMemoryAppDatabase` factory when persistent storage is not required.

```kotlin
import com.example.todo.data.AppDatabase
import com.example.todo.data.buildInMemoryAppDatabase

val database = buildInMemoryAppDatabase(
    AppDatabase::class,
    context
)

val dao = database.todoDao()
```

An in-memory database is useful for:

- Database integration tests.
- Temporary application data.
- Query behavior verification.
- Isolated testing of repositories.

Data is not persisted across database instances.

Close the database when it is no longer needed:

```kotlin
database.close()
```

### Example database test

```kotlin
@Test
fun insertAndFindTodo() = runBlocking {
    val database = buildInMemoryAppDatabase(
        AppDatabase::class,
        context
    )

    try {
        val dao = database.todoDao()

        val id = dao.insert(
            TodoEntity(title = "Test RoomKit")
        )

        val todo = dao.findById(id)

        assertNotNull(todo)
        assertEquals("Test RoomKit", todo?.title)
    } finally {
        database.close()
    }
}
```

This example assumes that the Android test environment, test dependencies, and Android context are already configured.

---

## 8. Database builder configuration

Both generated database factories accept an optional trailing Room builder configuration lambda.

Use this lambda when additional Room database configuration is required.

```kotlin
val database = buildAppDatabase(
    AppDatabase::class,
    context,
    "app.db"
) {
    // Configure the Room database builder
}
```

The in-memory factory supports the same configuration approach:

```kotlin
val database = buildInMemoryAppDatabase(
    AppDatabase::class,
    context
) {
    // Configure the Room database builder
}
```

Depending on the Room APIs available in the application, builder configuration can be used for migrations, callbacks, database drivers, and other supported database options.

RoomKit does not replace Room's database configuration mechanism.

### SQLite driver

RoomKit leaves default database driver selection to Room.

No separate SQLite driver is required specifically by RoomKit.

If an application requires a custom driver, configure it using the appropriate Room builder API and include the dependencies required by that driver.

---

## 9. Entity and column mapping

RoomKit annotations reference persisted Kotlin property names rather than SQL column names.

### Custom table names

```kotlin
@Entity(tableName = "todos")
data class TodoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String
)
```

A RoomKit selection:

```kotlin
@SelectAll
suspend fun getAll(): List<TodoEntity>
```

Produces a query equivalent to:

```sql
SELECT * FROM todos
```

RoomKit resolves the table name from the entity declaration.

### Custom column names

```kotlin
@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "body_text")
    val content: String
)
```

Use the Kotlin property name:

```kotlin
@SelectWhere(property = "content")
suspend fun findByContent(
    content: String
): List<NoteEntity>
```

Equivalent SQL:

```sql
SELECT * FROM notes
WHERE body_text = :content
```

Do not use `body_text` as the RoomKit filtering property.

The same property mapping rules apply to sorting.

```kotlin
@SelectAll(orderBy = "content")
suspend fun getSortedNotes(): List<NoteEntity>
```

Equivalent SQL:

```sql
SELECT * FROM notes
ORDER BY body_text ASC
```

Import `androidx.room3.ColumnInfo` when declaring custom column mappings.

### Composite primary keys

RoomKit supports single-record selection and deletion using composite primary keys.

```kotlin
@Entity(
    tableName = "memberships",
    primaryKeys = ["user_id", "group_id"]
)
data class MembershipEntity(
    @ColumnInfo(name = "user_id")
    val userId: Long,

    @ColumnInfo(name = "group_id")
    val groupId: String,

    val role: String
)
```

DAO declaration:

```kotlin
@RoomKitDao
interface MembershipDao {

    @SelectById
    suspend fun findById(
        userId: Long,
        groupId: String
    ): MembershipEntity?

    @DeleteById(MembershipEntity::class)
    suspend fun deleteById(
        userId: Long,
        groupId: String
    ): Int
}
```

Primary-key parameters must follow the order declared in `Entity.primaryKeys`.

When custom column names are used, `Entity.primaryKeys` follows Room's column-name requirements, while RoomKit filtering and sorting annotations continue to use Kotlin property names.

Bulk primary-key collection operations support single-column primary keys only.

See [Query Reference](query.md) and [Delete Reference](delete.md).

---

## 10. Multiple entities and DAOs

A RoomKit database can contain multiple entities and DAO interfaces.

For example, an application may contain both tasks and notes.

```kotlin
@RoomKitDatabase(
    entities = [
        TodoEntity::class,
        NoteEntity::class
    ],
    version = 1
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun todoDao(): TodoDao

    abstract fun noteDao(): NoteDao
}
```

The additional DAO can be declared independently:

```kotlin
@RoomKitDao
interface NoteDao {

    @Insert
    suspend fun insert(note: NoteEntity): Long

    @SelectAll(orderBy = "id")
    fun observeAll(): Flow<List<NoteEntity>>

    @SelectById
    suspend fun findById(id: Long): NoteEntity?

    @DeleteById(NoteEntity::class)
    suspend fun deleteById(id: Long): Int
}
```

Retrieve both DAOs from the same database instance:

```kotlin
val todoDao = database.todoDao()
val noteDao = database.noteDao()
```

Each DAO continues to use its original developer-defined interface.

---

## 11. Native Room interoperability

RoomKit is an extension of Room rather than a replacement for it.

Continue using native Room annotations where appropriate.

| Native Room annotation | Purpose |
|---|---|
| `@Insert` | Insert entity objects. |
| `@Update` | Update entity objects. |
| `@Upsert` | Insert or update entity objects. |
| `@Delete` | Delete entity objects. |
| `@Query` | Execute custom SQL queries. |
| `@Transaction` | Define transaction boundaries where supported by Room. |

All native Room annotations should be imported from `androidx.room3`.

### Combine Room and RoomKit in one DAO

```kotlin
@RoomKitDao
interface TodoDao {

    @Insert
    suspend fun insert(todo: TodoEntity): Long

    @Update
    suspend fun update(todo: TodoEntity): Int

    @Upsert
    suspend fun upsert(todo: TodoEntity)

    @Delete
    suspend fun delete(todo: TodoEntity): Int

    @SelectAll
    fun observeAll(): Flow<List<TodoEntity>>

    @SelectById
    suspend fun findById(id: Long): TodoEntity?

    @Count(TodoEntity::class)
    suspend fun countAll(): Long

    @DeleteById(TodoEntity::class)
    suspend fun deleteById(id: Long): Int

    @Query(
        """
        UPDATE todos
        SET completed = :completed
        WHERE id = :id
        """
    )
    suspend fun updateStatus(
        id: Long,
        completed: Boolean
    ): Int
}
```

RoomKit annotations simplify common queries, while native Room annotations provide access to specialized database operations.

### Custom SQL queries

Use native Room `@Query` for operations that cannot be expressed through RoomKit annotations.

For example:

```kotlin
@Query(
    """
    SELECT AVG(priority)
    FROM todos
    WHERE completed = 0
    """
)
suspend fun averagePendingPriority(): Double?
```

RoomKit does not require developers to express every database operation through its annotations.

### Annotation conflicts

Do not combine a RoomKit query annotation with a native Room query annotation on the same method.

Incorrect:

```kotlin
@SelectAll
@Query("SELECT * FROM todos")
fun observeAll(): Flow<List<TodoEntity>>
```

Correct:

```kotlin
@SelectAll
fun observeAll(): Flow<List<TodoEntity>>
```

Or:

```kotlin
@Query("SELECT * FROM todos")
fun observeAll(): Flow<List<TodoEntity>>
```

Choose the annotation that expresses the intended operation.

See [Limitations](limitations.md) for unsupported query patterns.

---

## 12. Database migrations

RoomKit continues to use Room's schema versioning and migration mechanisms.

Applications remain responsible for defining and testing their database migrations.

### Change the schema version

When a database schema changes, update the database version as required by Room.

```kotlin
@RoomKitDatabase(
    entities = [TodoEntity::class],
    version = 2
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun todoDao(): TodoDao
}
```

### Configure migrations

Existing Room migration objects can be registered through the generated factory's builder configuration lambda.

```kotlin
val database = buildAppDatabase(
    AppDatabase::class,
    context,
    "app.db"
) {
    addMigrations(MIGRATION_1_2)
}
```

This example assumes that `MIGRATION_1_2` has already been implemented using the appropriate AndroidX Room 3 migration API.

RoomKit does not automatically create migrations from entity changes.

### Schema export

Schema export remains managed by Room.

When schema export is enabled, configure the schema output location according to the Room documentation.

Keep exported schemas under version control when required for migration verification.

### Existing applications

Before adopting RoomKit in an existing application:

1. Verify that the application uses a compatible Room 3 configuration.
2. Preserve existing entity table names and column mappings.
3. Preserve the intended database schema version.
4. Preserve required migrations and database builder configuration.
5. Test the generated database against existing database files.
6. Verify application queries and data integrity.

Do not increase the database version solely because a DAO query has been rewritten using RoomKit if the database schema has not changed.

RoomKit does not automatically migrate a Room 2 database to Room 3.

Migration compatibility must be verified using the application's actual existing schemas and data.

---

## 13. Transactions

RoomKit-generated queries are executed by Room.

RoomKit does not introduce an independent transaction mechanism.

Use Room's transaction APIs when multiple database operations must execute as one atomic operation.

For example, an application may need to:

- Insert related records into multiple tables.
- Update multiple records together.
- Delete related records as one operation.
- Read multiple query results consistently.
- Combine validation and modification within a transaction.

Individual suspend DAO calls should not be assumed to share a transaction automatically.

When several operations must succeed or fail together, explicitly define the appropriate Room transaction boundary.

Foreign-key constraints, cascading deletions, and triggers continue to follow Room and SQLite behavior.

---

## 14. Repository integration

RoomKit does not require a repository layer.

However, repositories can be used to separate database operations from application and UI logic.

### TodoRepository.kt

```kotlin
package com.example.todo.data

class TodoRepository(
    private val dao: TodoDao
) {

    val todos = dao.observeAll()

    val pendingTodos = dao.observePending()

    val completedTodos = dao.observeCompleted()

    val totalCount = dao.observeCount()

    val pendingCount = dao.observePendingCount()

    suspend fun addTodo(
        title: String,
        priority: Int = 0
    ): Long {
        require(title.isNotBlank())

        return dao.insert(
            TodoEntity(
                title = title,
                priority = priority
            )
        )
    }

    suspend fun findById(
        id: Long
    ): TodoEntity? {
        return dao.findById(id)
    }

    suspend fun updateTodo(
        todo: TodoEntity
    ): Int {
        return dao.update(todo)
    }

    suspend fun deleteTodo(
        id: Long
    ): Int {
        return dao.deleteById(id)
    }

    suspend fun deleteSelected(
        ids: List<Long>
    ): Int {
        return dao.deleteByIds(ids)
    }

    suspend fun clearCompleted(): Int {
        return dao.deleteCompleted()
    }
}
```

The repository uses the original `TodoDao` interface.

It does not depend on generated RoomKit implementation classes.

Application-level validation and business rules remain the responsibility of the repository or other appropriate application components.

---

## 15. ViewModel integration

RoomKit observable queries return standard Kotlin Flow values.

These can be consumed directly by Android ViewModels.

### TodoViewModel.kt

```kotlin
package com.example.todo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.todo.data.TodoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TodoViewModel(
    private val repository: TodoRepository
) : ViewModel() {

    val todos = repository.todos.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val pendingCount = repository.pendingCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = 0L
    )

    fun addTodo(title: String) {
        if (title.isBlank()) return

        viewModelScope.launch {
            repository.addTodo(title)
        }
    }

    fun deleteTodo(id: Long) {
        viewModelScope.launch {
            repository.deleteTodo(id)
        }
    }

    fun clearCompleted() {
        viewModelScope.launch {
            repository.clearCompleted()
        }
    }
}
```

This example uses Android Lifecycle and Kotlin Coroutines.

These are application-level dependencies rather than additional RoomKit requirements.

Production applications should also handle loading states, database errors, and other application-specific UI requirements.

---

## 16. Jetpack Compose integration

RoomKit does not require any specific UI framework.

Applications using Jetpack Compose can collect observable query results through their ViewModels.

```kotlin
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun TodoScreen(
    viewModel: TodoViewModel
) {
    val todos by viewModel.todos.collectAsStateWithLifecycle()

    LazyColumn {
        items(
            items = todos,
            key = { it.id }
        ) { todo ->
            Text(todo.title)
        }
    }
}
```

When the underlying database changes, Room invalidates relevant observable queries and the application can receive updated results.

RoomKit does not introduce a separate reactive UI mechanism.

The same database and DAO declarations can also be used with traditional Android Views and other application architectures.

---

## 17. Manual dependency injection

RoomKit does not require a dependency injection framework.

A database and its dependent components can be created manually.

```kotlin
class AppContainer(context: Context) {

    val database: AppDatabase by lazy {
        buildAppDatabase(
            AppDatabase::class,
            context.applicationContext,
            "app.db"
        )
    }

    val todoDao: TodoDao by lazy {
        database.todoDao()
    }

    val todoRepository: TodoRepository by lazy {
        TodoRepository(todoDao)
    }
}
```

The application can maintain a single container instance.

```kotlin
class TodoApplication : Application() {

    val container: AppContainer by lazy {
        AppContainer(this)
    }
}
```

Register the custom Application class in the Android manifest when using this approach.

The application remains responsible for providing ViewModels with their required dependencies.

RoomKit does not require Koin, Hilt, Dagger, or any other dependency injection framework.

---

## 18. Koin dependency injection

Applications using Koin can register the original database, DAO, repository, and ViewModel types.

RoomKit does not require special Koin integration.

### AppModule.kt

```kotlin
package com.example.todo.di

import com.example.todo.data.AppDatabase
import com.example.todo.data.TodoDao
import com.example.todo.data.TodoRepository
import com.example.todo.data.buildAppDatabase
import com.example.todo.ui.TodoViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val appModule = module {

    single<AppDatabase> {
        buildAppDatabase(
            AppDatabase::class,
            androidContext(),
            "app.db"
        )
    }

    single<TodoDao> {
        get<AppDatabase>().todoDao()
    }

    single {
        TodoRepository(get())
    }

    viewModelOf(::TodoViewModel)
}
```

### Initialize Koin

```kotlin
package com.example.todo

import android.app.Application
import com.example.todo.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class TodoApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        startKoin {
            androidContext(this@TodoApplication)
            modules(appModule)
        }
    }
}
```

Register the Application class in the Android manifest:

```xml
<application
    android:name=".TodoApplication"
    ... >
</application>
```

### Inject a ViewModel in Compose

With the appropriate Koin Compose integration installed:

```kotlin
import androidx.compose.runtime.Composable
import org.koin.androidx.compose.koinViewModel

@Composable
fun TodoRoute() {
    val viewModel: TodoViewModel = koinViewModel()

    TodoScreen(viewModel)
}
```

The database is registered as an application-scoped singleton.

All repositories and ViewModels can use DAOs obtained from the same database instance.

Koin dependencies and configuration are managed by the consumer application.

Koin is not a RoomKit dependency.

---

## 19. Koin Annotations

Applications using Koin Annotations and its compiler plugin can also register RoomKit databases and DAOs through annotated modules.

### AppModule.kt

```kotlin
package com.example.todo.di

import android.content.Context
import com.example.todo.data.AppDatabase
import com.example.todo.data.TodoDao
import com.example.todo.data.buildAppDatabase
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Singleton

@Module
@Configuration
@ComponentScan("com.example.todo")
class AppModule {

    @Singleton
    fun provideDatabase(
        context: Context
    ): AppDatabase {
        return buildAppDatabase(
            AppDatabase::class,
            context,
            "app.db"
        )
    }

    @Singleton
    fun provideTodoDao(
        database: AppDatabase
    ): TodoDao {
        return database.todoDao()
    }
}
```

### Annotate the repository

```kotlin
package com.example.todo.data

import org.koin.core.annotation.Singleton

@Singleton
class TodoRepository(
    private val dao: TodoDao
) {
    // Repository implementation
}
```

### Annotate the ViewModel

```kotlin
package com.example.todo.ui

import androidx.lifecycle.ViewModel
import com.example.todo.data.TodoRepository
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class TodoViewModel(
    private val repository: TodoRepository
) : ViewModel() {
    // ViewModel implementation
}
```

### Component scanning

When components are organized into separate packages, scan the common application package.

Recommended:

```kotlin
@ComponentScan("com.example.todo")
```

This includes components declared in packages such as:

```text
com.example.todo.data
com.example.todo.di
com.example.todo.ui
```

Scanning only the DI package may prevent Koin from discovering repositories and ViewModels located in sibling packages.

### Application initialization

Configure Koin startup using the initialization API supported by the application's installed Koin version.

Ensure that:

- Android context is supplied.
- The annotated module configuration is loaded.
- The Koin compiler plugin is correctly configured.
- Required repositories and ViewModels are discovered.
- The original database and DAO types are registered.

The Koin DSL and Koin Annotations examples represent alternative dependency injection approaches. Applications do not need to register the same components through both approaches.

Koin integration is optional and independent of RoomKit's query generation.

These examples illustrate integration patterns rather than a tested Koin version compatibility matrix.

---

## 20. Observable queries and lifecycle

RoomKit uses Room's existing Flow-based observation mechanism.

For example:

```kotlin
@SelectAll
fun observeAll(): Flow<List<TodoEntity>>
```

The application can collect the result:

```kotlin
dao.observeAll().collect { todos ->
    // Handle the current query result
}
```

Observable methods must not be declared as suspend methods.

One-shot methods must be suspend methods:

```kotlin
@SelectAll
suspend fun getAll(): List<TodoEntity>
```

### Lifecycle-aware collection

Use an appropriate coroutine scope when collecting observable queries.

For Android applications, common approaches include:

- `viewModelScope` for ViewModel operations.
- Lifecycle-aware collection in Activities and Fragments.
- `collectAsStateWithLifecycle` in Jetpack Compose.

RoomKit does not manage application coroutine scopes or UI lifecycle automatically.

### Query invalidation

Room controls when observable queries are invalidated and executed again.

Flow emissions represent query results rather than individual database write events.

An application should not assume that every database modification produces a separate observable emission.

---

## 21. Database lifecycle management

### Persistent databases

For most applications, maintain one application-scoped instance of each database.

Avoid repeatedly creating database instances inside repositories, ViewModels, or individual DAO calls.

Use the application context for long-lived database instances.

### In-memory databases

Create isolated database instances for tests when appropriate.

Close each instance after the test completes.

```kotlin
try {
    // Execute database operations
} finally {
    database.close()
}
```

### Multiple databases

Applications can define multiple database classes when required by their architecture.

Each database should declare its own entities, DAO accessors, schema version, and configuration.

Use the generated factory associated with the appropriate database declaration.

### Generated types

Do not depend directly on generated RoomKit DAO or database implementation classes.

Use the original developer-defined types:

```kotlin
val database: AppDatabase =
    buildAppDatabase(
        AppDatabase::class,
        context,
        "app.db"
    )

val dao: TodoDao = database.todoDao()
```

Generated implementation names and internal structures should not be treated as application-level contracts.

---

## 22. Common integration mistakes

### Using native Dao instead of RoomKitDao

Incorrect for a DAO containing RoomKit query annotations:

```kotlin
@Dao
interface TodoDao {

    @SelectAll
    fun observeAll(): Flow<List<TodoEntity>>
}
```

Correct:

```kotlin
@RoomKitDao
interface TodoDao {

    @SelectAll
    fun observeAll(): Flow<List<TodoEntity>>
}
```

Use `@RoomKitDao` for interfaces containing RoomKit query methods.

### Combining database annotations

Incorrect:

```kotlin
@Database(
    entities = [TodoEntity::class],
    version = 1
)
@RoomKitDatabase(
    entities = [TodoEntity::class],
    version = 1
)
abstract class AppDatabase : RoomDatabase()
```

Correct:

```kotlin
@RoomKitDatabase(
    entities = [TodoEntity::class],
    version = 1
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun todoDao(): TodoDao
}
```

Do not combine native `@Database` and `@RoomKitDatabase` on the same class.

### Using Room 2 imports

Incorrect:

```kotlin
import androidx.room.Entity
import androidx.room.RoomDatabase
```

Correct:

```kotlin
import androidx.room3.Entity
import androidx.room3.RoomDatabase
```

RoomKit targets AndroidX Room 3.

### Missing a required KSP processor

Both processors must be configured:

```kotlin
dependencies {
    implementation("androidx.room3:room3-runtime:3.0.3")
    ksp("androidx.room3:room3-compiler:3.0.3")

    implementation("net.khoango.roomkit:roomkit-runtime:1.0.0")
    ksp("net.khoango.roomkit:roomkit-compiler:1.0.0")
}
```

See [Installation](installation.md) for the complete configuration.

### Specifying a DAO instead of an entity

Incorrect:

```kotlin
@Count(TodoDao::class)
suspend fun countAll(): Long
```

Correct:

```kotlin
@Count(TodoEntity::class)
suspend fun countAll(): Long
```

Annotations requiring an explicit entity must reference a Room entity.

### Referencing a SQL column name

Given:

```kotlin
@ColumnInfo(name = "body_text")
val content: String
```

Incorrect:

```kotlin
@SelectWhere(property = "body_text")
```

Correct:

```kotlin
@SelectWhere(property = "content")
```

RoomKit resolves the corresponding SQL column name.

### Using generated implementation types

Do not expose generated RoomKit classes in repositories, ViewModels, or dependency injection modules.

Correct:

```kotlin
class TodoRepository(
    private val dao: TodoDao
)
```

Depend on the original developer-defined interfaces.

### Creating a database for every operation

Avoid:

```kotlin
suspend fun countTodos(context: Context): Long {
    val database = buildAppDatabase(
        AppDatabase::class,
        context,
        "app.db"
    )

    return database.todoDao().countAll()
}
```

Instead, reuse an existing database or DAO instance.

### Unresolved database factory

If `buildAppDatabase` or `buildInMemoryAppDatabase` cannot be resolved:

- Verify that both KSP processors are configured.
- Verify that the database declaration uses `@RoomKitDatabase`.
- Verify that the DAO declarations are valid.
- Build the project.
- Import the generated factory from the database package.
- Inspect preceding KSP and compilation errors.

An unresolved generated factory can be a consequence of an earlier compilation failure.

### Missing Koin definitions

If Koin cannot resolve a repository or ViewModel:

- Verify that the component is registered.
- Verify that the required module is loaded.
- Verify that Android context is supplied.
- Verify that component scanning includes the appropriate packages.
- Verify that the Koin compiler configuration is compatible with the project.

Koin dependency resolution errors are not necessarily RoomKit errors.

See [Troubleshooting](troubleshooting.md) for additional guidance.

---

## 23. Adopting RoomKit in an existing application

Applications already using Room 3 can adopt RoomKit incrementally.

A typical adoption process is:

1. Add the RoomKit runtime and compiler dependencies.
2. Preserve existing Room entity declarations.
3. Convert the appropriate DAO declarations to RoomKit DAO interfaces.
4. Replace supported repetitive SQL queries with RoomKit annotations.
5. Preserve native Room annotations for specialized operations.
6. Configure the database using `@RoomKitDatabase`.
7. Use the generated database factory.
8. Preserve existing database configuration and migrations.
9. Update dependency injection configuration if necessary.
10. Verify database behavior using application tests.

### Before RoomKit

```kotlin
@Dao
interface TodoDao {

    @Query("SELECT * FROM todos")
    fun observeAll(): Flow<List<TodoEntity>>

    @Query("SELECT * FROM todos WHERE id = :id")
    suspend fun findById(id: Long): TodoEntity?

    @Query("SELECT COUNT(*) FROM todos")
    suspend fun countAll(): Long

    @Query("DELETE FROM todos WHERE completed = 1")
    suspend fun deleteCompleted(): Int
}
```

### With RoomKit

```kotlin
@RoomKitDao
interface TodoDao {

    @SelectAll
    fun observeAll(): Flow<List<TodoEntity>>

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
}
```

The application continues to use the original DAO interface.

Repository and ViewModel code can remain unchanged when method signatures and behavior are preserved.

Native Room queries that are not suitable for RoomKit can remain in the DAO.

Adopting RoomKit does not require rewriting the entire application's database access layer.

---

## 24. Integration checklist

Before using RoomKit in an application, verify the following:

- Room 3 and KSP are configured.
- Both Room and RoomKit processors are installed.
- RoomKit runtime and compiler versions match.
- Entities use AndroidX Room 3 annotations.
- RoomKit DAO interfaces use `@RoomKitDao`.
- The database uses `@RoomKitDatabase`.
- DAO accessors return original interfaces.
- Generated factory functions are imported from the database package.
- Persistent database instances are reused.
- Required migrations and database configuration are preserved.
- Suspend methods execute within appropriate coroutine scopes.
- Observable queries are collected with lifecycle awareness.
- Dependency injection registers original database and DAO types.
- Database operations and migrations are tested.
- Destructive operations are validated according to application requirements.

---

## 25. General principles

- Use standard Room entities.
- Use RoomKit for common declarative database operations.
- Use native Room for specialized queries and database capabilities.
- Keep application code independent of generated implementation classes.
- Preserve existing application architecture where possible.
- Reuse database instances.
- Manage database configuration and migrations through Room.
- Keep application business logic outside the database annotation definitions.
- Validate query behavior and database changes through application tests.

RoomKit simplifies database access without requiring a new database engine, dependency injection framework, UI framework, or application architecture.

**Write the intent. Let RoomKit generate the SQL.**

## Related documentation

| Documentation | Description |
|---|---|
| [Tutorial](tutorial.md) | Getting Started with RoomKit. |
| [Installation](installation.md) | Room and RoomKit Installation. |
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