# AI Integration Guide

[README](../README.md) · [LLMs Reference](../llms.txt) · [Complete LLMs Reference](../llms-full.txt)

RoomKit is designed for both traditional and AI-assisted Android development.

Its declarative annotations allow developers and AI coding assistants to express common database operations through structured Kotlin declarations rather than repetitive SQL statements.

RoomKit provides a defined set of annotations, operators, parameters, and method signatures that describe database operations while preserving the capabilities of AndroidX Room.

## 1. Why RoomKit for AI-assisted development?

AI coding assistants can generate native Room queries, but doing so requires them to correctly interpret database schemas, table names, column mappings, SQL syntax, parameter bindings, and expected return types.

RoomKit allows common database operations to be expressed directly through their intent.

### Native Room

```kotlin
@Query("SELECT * FROM todos WHERE completed = 0")
fun observePending(): Flow<List<TodoEntity>>

@Query("SELECT COUNT(*) FROM todos")
suspend fun countAll(): Long

@Query("DELETE FROM todos WHERE id = :id")
suspend fun deleteById(id: Long): Int
```

### RoomKit

```kotlin
@SelectWhere(
    property = "completed",
    value = "false"
)
fun observePending(): Flow<List<TodoEntity>>

@Count(TodoEntity::class)
suspend fun countAll(): Long

@DeleteById(TodoEntity::class)
suspend fun deleteById(id: Long): Int
```

With RoomKit, the assistant describes the intended database operation, and RoomKit generates the corresponding Room query at compile time.

This approach is intended to:

- Reduce repetitive SQL generation.
- Reduce the need to manually resolve SQL table and column names.
- Provide a structured annotation API.
- Make generated database operations easier to review.
- Encourage consistent DAO declarations.
- Provide compile-time feedback for unsupported configurations.
- Preserve access to native Room for complex operations.

RoomKit does not eliminate the need for developer review, compilation, or application testing.

## 2. AI-readable documentation

RoomKit provides two documentation files specifically intended for AI coding assistants.

| File | Purpose |
|---|---|
| [llms.txt](../llms.txt) | Concise library overview, usage guidance, and documentation links. |
| [llms-full.txt](../llms-full.txt) | Comprehensive reference covering installation, integration, annotations, conditions, method signatures, restrictions, and examples. |

### llms.txt

Use `llms.txt` when introducing RoomKit to an AI assistant or providing a lightweight overview of the library.

### llms-full.txt

Use `llms-full.txt` when asking an AI assistant to generate, modify, review, or troubleshoot RoomKit code.

The complete reference provides additional context about supported APIs and their usage requirements.

### Providing documentation to an assistant

Depending on the capabilities of the AI assistant, you can:

- Provide a link to the documentation.
- Upload `llms-full.txt` directly.
- Include the documentation in the assistant's project context.
- Store the documentation alongside the application source code.
- Reference relevant documentation in project-level AI instructions.

Ensure that the documentation corresponds to the RoomKit version used by the application.

Do not assume that an AI assistant automatically discovers or reads these files.

## 3. Recommended AI-assisted workflow

When using an AI coding assistant with RoomKit:

1. Provide the RoomKit documentation.
2. Allow the assistant to inspect the existing project configuration.
3. Describe the intended database operations.
4. Specify relevant entities and application requirements.
5. Generate or modify DAO declarations.
6. Review the generated changes.
7. Build the project using both KSP processors.
8. Resolve actual compilation diagnostics.
9. Test the resulting database behavior.

For existing applications, preserve the current database schema, migrations, and configuration unless changes are explicitly requested.

## 4. General-purpose AI instructions

The following instructions can be included in an AI assistant's project context.

```text
Use AndroidX Room 3 and RoomKit according to the supplied
RoomKit documentation and llms-full.txt.

Before generating or modifying code, inspect the existing
Gradle configuration, Room version, entities, DAOs,
database declarations, and application architecture.

Use only documented RoomKit annotations, operators,
parameters, and supported method signatures.

Preserve existing database schemas, migrations, table
names, column mappings, and Room configuration unless
explicitly instructed otherwise.

Use native Room annotations for operations that RoomKit
does not support.

Reference original DAO and database types rather than
generated implementation classes.

Use persisted Kotlin property names in RoomKit filtering
and sorting annotations.

Respect parameter binding order, primary-key order,
return-type requirements, and pagination restrictions.

Validate destructive operations, particularly NOT_IN
conditions with empty collections.

Do not introduce unnecessary dependencies, database
drivers, or application architecture changes.

Build and test the generated code when the environment
permits. Report actual compilation and test results.

Do not claim that a build or test succeeded unless it
was executed successfully.
```

These instructions supplement the RoomKit documentation rather than replace it.

## 5. Creating a new application

When generating a new application, describe the application's database requirements instead of specifying every SQL statement.

### Example prompt

```text
Create an Android Todo application using Room 3 and
RoomKit 1.0.0.

Follow the supplied RoomKit documentation.

Create a TodoEntity with the following properties:

- id: Long, auto-generated primary key
- title: String
- completed: Boolean
- priority: Int
- completedAt: nullable Long

Use todos as the database table name.

Create a TodoDao supporting:

- Insert a task.
- Update a task.
- Observe all tasks ordered by ID.
- Retrieve a task by primary key.
- Observe pending tasks ordered by priority descending,
  then ID ascending.
- Count completed tasks.
- Check whether a task exists.
- Delete a task by primary key.
- Delete all completed tasks.

Use RoomKit annotations wherever supported and native
Room annotations for insertion and updates.

Create an AppDatabase and initialize it using the
generated RoomKit database factory.

Preserve the project's existing architecture and
dependency injection approach.

Build the project and report any compilation errors.
```

### Example DAO

```kotlin
@RoomKitDao
interface TodoDao {

    @Insert
    suspend fun insert(todo: TodoEntity): Long

    @Update
    suspend fun update(todo: TodoEntity): Int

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

    @Count(
        entity = TodoEntity::class,
        property = "completed",
        value = "true"
    )
    suspend fun countCompleted(): Long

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

This example illustrates how application requirements can be translated into supported RoomKit declarations.

See [Getting Started](tutorial.md) for a complete database example.

## 6. Integrating RoomKit into an existing application

AI assistants should adopt RoomKit incrementally rather than unnecessarily rewriting an existing application.

### Example prompt

```text
Review the existing Android application's Room 3
database implementation.

Identify common SQL queries that can be replaced with
supported RoomKit annotations.

Preserve:

- Entity definitions.
- Table and column names.
- Database schema version.
- Existing migrations.
- Database builder configuration.
- DAO method names and signatures where compatible.
- Repository and ViewModel behavior.
- Dependency injection configuration.

Keep native Room queries for operations that cannot be
expressed through RoomKit.

Do not migrate Room 2 to Room 3 without approval.

Do not change the database schema solely to introduce
RoomKit.

Show the proposed changes, build the project, and
verify that existing database tests continue to pass.
```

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
}
```

The original method names and return types are preserved.

Repository and ViewModel code can remain unchanged when the database behavior and DAO contracts are preserved.

Database declarations and initialization must also be adapted to the RoomKit integration requirements.

See [Integration](integration.md).

## 7. Generating individual database operations

AI assistants do not need to regenerate an entire DAO when adding a new database operation.

Provide the existing entity and DAO declarations, then describe the required behavior.

### Filtering

Example instruction:

```text
Add a suspend DAO method that retrieves pending tasks
whose priority is greater than a supplied value.

Use RoomKit constant and dynamic conditions.
```

Example result:

```kotlin
@SelectWhere(
    property = "completed",
    value = "false",
    and = [
        WhereCondition(
            "priority",
            WhereOperator.GREATER_THAN
        )
    ]
)
suspend fun findPendingAbovePriority(
    priority: Int
): List<TodoEntity>
```

### Sorting and pagination

Example instruction:

```text
Add a paginated query for pending tasks.

Sort by priority descending and ID ascending.

Accept the page size and row offset as runtime
parameters.
```

Example result:

```kotlin
@SelectWhere(
    property = "completed",
    value = "false",
    sort = [
        SortCondition("priority", true),
        SortCondition("id")
    ],
    paginated = true
)
suspend fun pagePending(
    limit: Int,
    offset: Int
): List<TodoEntity>
```

### Counting

Example instruction:

```text
Observe the number of completed tasks as Flow<Long>.
```

Example result:

```kotlin
@Count(
    entity = TodoEntity::class,
    property = "completed",
    value = "true"
)
fun observeCompletedCount(): Flow<Long>
```

### Deletion

Example instruction:

```text
Add a method that deletes completed tasks and returns
the number of affected rows.
```

Example result:

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "completed",
    value = "true"
)
suspend fun deleteCompleted(): Int
```

These examples demonstrate how natural-language requirements can be translated into declarative RoomKit operations.

## 8. API generation rules

AI assistants should follow the documented RoomKit API rather than infer unsupported capabilities.

### Supported operation annotations

| Annotation | Purpose |
|---|---|
| `@SelectAll` | Select multiple records. |
| `@SelectOne` | Select at most one record. |
| `@SelectById` | Select a record by primary key. |
| `@SelectByIds` | Select records by primary-key collection. |
| `@SelectWhere` | Select records matching conditions. |
| `@Count` | Count matching records. |
| `@Exists` | Check whether matching records exist. |
| `@DeleteAll` | Delete all records in a table. |
| `@DeleteById` | Delete a record by primary key. |
| `@DeleteByIds` | Delete records by primary-key collection. |
| `@DeleteWhere` | Delete records matching conditions. |

### Supporting declarations

- `@RoomKitDao`
- `@RoomKitDatabase`
- `WhereCondition`
- `WhereOperator`
- `SortCondition`

Do not invent annotations such as:

- `@InsertWhere`
- `@UpdateWhere`
- `@SelectJoin`
- `@SelectDistinct`
- `@GroupBy`
- `@SelectSum`
- `@SelectAverage`
- `@SelectPage`

Use native Room when the requested operation is not supported.

See [API Reference](api-reference.md) for exact declarations.

## 9. Method signature requirements

AI-generated DAO methods must use supported return types and coroutine declarations.

| Operation | One-shot result | Observable result |
|---|---|---|
| Select multiple records | `List<Entity>` | `Flow<List<Entity>>` |
| Select one record | `Entity?` | `Flow<Entity?>` |
| Count records | `Long` | `Flow<Long>` |
| Check existence | `Boolean` | `Flow<Boolean>` |
| Delete records | `Int` or `Unit` | Not supported |

One-shot RoomKit methods must be suspend methods.

Observable RoomKit methods must be non-suspend methods.

Single-record selection methods must support nullable results because a matching record may not exist.

Deletion methods must not return Flow.

## 10. Entity resolution

Selection annotations infer the entity from the supported return type.

```kotlin
@SelectAll
fun observeAll(): Flow<List<TodoEntity>>
```

Scalar queries and deletion annotations require an explicit entity.

Correct:

```kotlin
@Count(TodoEntity::class)
suspend fun countAll(): Long
```

Incorrect:

```kotlin
@Count(TodoDao::class)
suspend fun countAll(): Long
```

Always reference a Room entity rather than a DAO, repository, or database class when an annotation requires an entity.

## 11. Property and parameter rules

AI assistants must distinguish Kotlin property names from SQL column names.

Given:

```kotlin
@ColumnInfo(name = "body_text")
val content: String
```

Use:

```kotlin
@SelectWhere(property = "content")
```

Do not use:

```kotlin
@SelectWhere(property = "body_text")
```

RoomKit resolves the corresponding persisted column.

Additional requirements:

- Use supported persisted entity properties.
- Match dynamic parameter types to their corresponding property types.
- Bind parameters in primary, AND, then OR order.
- Skip parameters for constant predicates and null-check operators.
- Place dynamic pagination parameters after filtering parameters.
- Preserve composite primary-key order.
- Use supported non-null collection types and elements.
- Follow the documented logical grouping of AND and OR conditions.

See [Conditions](conditions.md).

## 12. Constant predicates

Use constant predicates when a filtering value is fixed by the intended operation.

```kotlin
@SelectWhere(
    property = "completed",
    value = "true"
)
fun observeCompleted(): Flow<List<TodoEntity>>
```

Use dynamic predicates when the value is supplied at runtime.

```kotlin
@SelectWhere(property = "completed")
fun observeByStatus(
    completed: Boolean
): Flow<List<TodoEntity>>
```

AI assistants must not:

- Supply raw SQL expressions as constant values.
- Invent unsupported constant types.
- Supply constants to `IN` or `NOT_IN`.
- Supply constants to `IS_NULL` or `IS_NOT_NULL`.
- Add method parameters for constant predicates.
- Use unsupported Boolean comparison operators.

Constant values must follow the documented property-type and operator restrictions.

See [Conditions](conditions.md).

## 13. Sorting and pagination requirements

AI-generated pagination queries should use deterministic ordering.

For example:

```kotlin
@SelectAll(
    sort = [
        SortCondition("priority", true),
        SortCondition("id")
    ],
    paginated = true
)
suspend fun pageAll(
    limit: Int,
    offset: Int
): List<TodoEntity>
```

The primary key provides a unique tie-breaker when multiple records have the same priority.

AI assistants must not:

- Combine single-property sorting with multiple-property sorting.
- Invent runtime sorting parameters.
- Combine dynamic pagination with non-default static limits or offsets.
- Omit sorting when dynamic pagination is enabled.
- Treat an offset as a page number.
- Generate PagingSource return types using RoomKit annotations.

Applications must validate runtime pagination values.

See [Sorting and Pagination](sorting-and-pagination.md).

## 14. Destructive operation safety

AI-generated deletion operations require particular attention.

An assistant should distinguish between deleting:

- One record.
- A collection of records.
- Records matching specific conditions.
- Every record in a table.

For example:

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "id",
    operator = WhereOperator.NOT_IN
)
suspend fun deleteExcept(
    retainedIds: List<Long>
): Int
```

An empty `NOT_IN` collection matches every row for that predicate.

If the intended behavior is to preserve existing data when the exclusion list is empty, guard the operation:

```kotlin
if (retainedIds.isNotEmpty()) {
    dao.deleteExcept(retainedIds)
}
```

AI assistants should not introduce unrestricted deletion operations unless they are explicitly required by the application's intended behavior.

Compile-time validation does not guarantee that a deletion operation is safe for the application's business requirements.

See [Delete Reference](delete.md).

## 15. Native Room interoperability

RoomKit should not be forced into operations that require native Room.

Continue using native Room annotations such as:

- `@Insert`
- `@Update`
- `@Upsert`
- `@Delete`
- `@Query`
- `@Transaction`

For example, a custom aggregate query should remain a native Room query:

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

AI assistants should use native Room for joins, projections, relationships, complex expressions, unsupported aggregations, and other operations outside RoomKit's supported capabilities.

See [Limitations](limitations.md).

## 16. Database initialization and generated code

AI assistants should use the generated database factories.

```kotlin
val database = buildAppDatabase(
    AppDatabase::class,
    context.applicationContext,
    "app.db"
)
```

For isolated tests:

```kotlin
val database = buildInMemoryAppDatabase(
    AppDatabase::class,
    context
)
```

Import generated factory functions from the package containing the original database declaration.

Application code should depend on original developer-defined types:

```kotlin
val dao: TodoDao = database.todoDao()
```

AI assistants must not manually create, modify, or depend directly on generated RoomKit implementation classes.

If generated declarations are unresolved, inspect the preceding KSP and compilation diagnostics before attempting to change application code.

## 17. Dependency and compatibility rules

Before generating RoomKit code, verify the application's actual dependency configuration.

- Use AndroidX Room 3.
- Use compatible Kotlin and KSP versions.
- Configure both Room and RoomKit processors.
- Keep RoomKit runtime and compiler versions identical.
- Use artifact versions available from the configured repositories.
- Preserve existing Room database configuration.
- Do not introduce a separate SQLite driver solely because RoomKit is being used.
- Do not silently migrate Room 2 applications to Room 3.

Use the correct package imports:

```kotlin
import androidx.room3.*
import net.khoango.roomkit.*
```

See [Installation](installation.md).

## 18. Reviewing AI-generated code

Before accepting AI-generated RoomKit code, verify the following:

### Dependencies

- [ ] The project uses Room 3.
- [ ] Both KSP processors are configured.
- [ ] RoomKit artifact versions match.
- [ ] No unnecessary dependencies have been introduced.

### Database declarations

- [ ] Entities use standard Room annotations.
- [ ] RoomKit DAOs use `@RoomKitDao`.
- [ ] Database declarations use `@RoomKitDatabase`.
- [ ] Original DAO and database types are preserved.
- [ ] Generated factory functions are imported correctly.
- [ ] Existing migrations and database configuration are preserved.

### Query declarations

- [ ] All annotations and arguments exist in the documented API.
- [ ] Filtering and sorting use Kotlin property names.
- [ ] Method parameter types and order are correct.
- [ ] Constant predicates follow supported rules.
- [ ] Single-record results are nullable.
- [ ] Suspend and Flow signatures are correct.
- [ ] Pagination uses deterministic ordering.
- [ ] Destructive operations match the intended behavior.

### Verification

- [ ] The project compiles successfully.
- [ ] Relevant database tests pass.
- [ ] Existing migrations are verified where applicable.
- [ ] Application behavior matches the original requirements.

## 19. Compilation and troubleshooting

AI assistants should use actual compiler diagnostics when resolving errors.

When compilation fails:

1. Inspect the first relevant KSP or compilation error.
2. Identify the affected declaration.
3. Compare the declaration against the documented API.
4. Correct the underlying problem.
5. Rebuild the project.
6. Run relevant tests when possible.

Do not suppress compiler errors merely to make a build appear successful.

Do not invent annotation parameters or modify generated source code to bypass validation.

When the assistant cannot execute the build, it should clearly state that the generated code has not been compiled or tested.

See [Troubleshooting](troubleshooting.md).

## 20. Developer responsibility

AI-generated code should be reviewed with the same care as manually written code.

RoomKit provides compile-time validation for supported database declarations, while Room validates the generated queries.

Neither RoomKit nor an AI coding assistant can independently guarantee that a valid query satisfies the application's business requirements.

Developers remain responsible for:

- Database design.
- Application business logic.
- Data integrity.
- Authorization.
- Transaction boundaries.
- Migration correctness.
- Deletion safety.
- Runtime performance.
- Testing and verification.

RoomKit is intended to make common database operations easier to express, generate, understand, and review.

It does not guarantee error-free AI-generated code or replace developer judgment.

## General principles

- Describe the intended database operation.
- Provide accurate entity and application context.
- Use the documented RoomKit API.
- Preserve native Room capabilities.
- Avoid unnecessary architectural changes.
- Review generated code.
- Verify compilation and application behavior.

**Write the intent. Let RoomKit generate the SQL.**

## Related documentation

- [Installation](installation.md)
- [Getting Started](tutorial.md)
- [Integration](integration.md)
- [Queries](query.md)
- [Conditions](conditions.md)
- [Count and Exists](count-and-exists.md)
- [Deletions](delete.md)
- [Sorting and Pagination](sorting-and-pagination.md)
- [API Reference](api-reference.md)
- [Limitations](limitations.md)
- [LLMs Reference](../llms.txt)
- [Complete LLMs Reference](../llms-full.txt)