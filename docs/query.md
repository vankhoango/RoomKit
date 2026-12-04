# Query Reference

[README](../README.md)

RoomKit provides declarative annotations for selecting database records without manually writing SQL statements. Queries are generated at compile time and executed by Room.

All examples in this guide use `TodoEntity` from the README.

Declare the following methods inside an interface annotated with `@RoomKitDao`.

```kotlin
import net.khoango.roomkit.*
import kotlinx.coroutines.flow.Flow
```

## Available selection annotations

| Annotation | Description |
|---|---|
| `@SelectAll` | Select all records from an entity. |
| `@SelectById` | Select a single record by its primary key. |
| `@SelectByIds` | Select multiple records by their primary keys. |
| `@SelectOne` | Select a single record, optionally matching conditions. |
| `@SelectWhere` | Select multiple records matching conditions. |

RoomKit automatically determines the target entity from the method's return type.

## Return types

All selection annotations support both one-shot and observable queries.

| Annotation | One-shot (`suspend`) | Observable |
|---|---|---|
| `@SelectAll` | `List<Entity>` | `Flow<List<Entity>>` |
| `@SelectById` | `Entity?` | `Flow<Entity?>` |
| `@SelectByIds` | `List<Entity>` | `Flow<List<Entity>>` |
| `@SelectOne` | `Entity?` | `Flow<Entity?>` |
| `@SelectWhere` | `List<Entity>` | `Flow<List<Entity>>` |

One-shot queries execute when called and return the current result.

Observable queries return a `Flow` that emits updated results when Room detects relevant database changes.

When no records match a query:

- Queries returning a list return an empty list.
- Queries returning a single entity return `null`.
- Observable queries emit the corresponding empty list or `null` value.

---

## @SelectAll

Selects records from an entity without filtering conditions.

Use `@SelectAll` when you need to retrieve all records, observe a collection, or retrieve records with sorting and pagination.

### Select all records

```kotlin
@SelectAll
suspend fun getAll(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
```

Usage:

```kotlin
val todos = dao.getAll()
```

### Observe all records

```kotlin
@SelectAll
fun observeAll(): Flow<List<TodoEntity>>
```

Usage:

```kotlin
dao.observeAll().collect { todos ->
    // Update the UI
}
```

The observable query emits updated results when the underlying table changes.

### Select records in ascending order

```kotlin
@SelectAll(orderBy = "title")
suspend fun getAllByTitle(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
ORDER BY title ASC
```

### Select records in descending order

```kotlin
@SelectAll(
    orderBy = "id",
    descending = true
)
suspend fun getAllDescending(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
ORDER BY id DESC
```

### Limit the number of records

```kotlin
@SelectAll(
    orderBy = "id",
    descending = true,
    limit = 10
)
suspend fun getLatestTen(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
ORDER BY id DESC
LIMIT 10
```

### Select records using multiple sorting properties

```kotlin
@SelectAll(
    sort = [
        SortCondition("completed"),
        SortCondition("title")
    ]
)
suspend fun getSortedTodos(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
ORDER BY completed ASC, title ASC
```

### Select records with a fixed offset

```kotlin
@SelectAll(
    orderBy = "id",
    limit = 20,
    offset = 20
)
suspend fun getSecondPage(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
ORDER BY id ASC
LIMIT 20 OFFSET 20
```

### Select records with dynamic pagination

```kotlin
@SelectAll(
    orderBy = "id",
    paginated = true
)
suspend fun getPage(
    limit: Int,
    offset: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
ORDER BY id ASC
LIMIT :limit OFFSET :offset
```

Usage:

```kotlin
val firstPage = dao.getPage(20, 0)
val secondPage = dao.getPage(20, 20)
val thirdPage = dao.getPage(20, 40)
```

### Parameters

| Parameter | Default | Description |
|---|---|---|
| `orderBy` | `""` | Property used for sorting. |
| `descending` | `false` | Sort in descending order. |
| `limit` | `-1` | Maximum number of returned records. |
| `sort` | `[]` | Multiple sorting conditions. |
| `offset` | `0` | Number of records to skip. |
| `paginated` | `false` | Enable dynamic limit and offset parameters. |

See [Sorting and Pagination](sorting-and-pagination.md) for detailed rules.

---

## @SelectById

Selects a single record using its primary key.

RoomKit automatically identifies the entity's primary key and generates the corresponding query.

### Select a record by its primary key

```kotlin
@SelectById
suspend fun findById(id: Long): TodoEntity?
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE id = :id
```

Usage:

```kotlin
val todo = dao.findById(42L)
```

If no record exists with the specified primary key, the method returns `null`.

### Observe a record by its primary key

```kotlin
@SelectById
fun observeById(id: Long): Flow<TodoEntity?>
```

Usage:

```kotlin
dao.observeById(42L).collect { todo ->
    // Update the UI
}
```

The query observes the record associated with the specified primary key.

If the record is deleted, the observable query emits `null`.

### Select a record with a composite primary key

RoomKit also supports entities with composite primary keys.

Consider the following entity:

```kotlin
@Entity(primaryKeys = ["userId", "groupId"])
data class MembershipEntity(
    val userId: Long,
    val groupId: String,
    val role: String
)
```

Declare one method parameter for each primary-key component:

```kotlin
@SelectById
suspend fun findMembership(
    userId: Long,
    groupId: String
): MembershipEntity?
```

Equivalent SQL:

```sql
SELECT * FROM MembershipEntity
WHERE userId = :userId
AND groupId = :groupId
```

Usage:

```kotlin
val membership = dao.findMembership(1L, "admins")
```

### Rules

- The return type must be a nullable entity or `Flow` of a nullable entity.
- Each primary-key component requires one method parameter.
- Parameter types must match the corresponding primary-key property types.
- Parameters must be non-null.
- Composite primary-key parameters must follow the declared primary-key order.

`@SelectById` does not require annotation parameters.

---

## @SelectByIds

Selects multiple records using a collection of primary-key values.

This annotation is useful when retrieving selected items, loading records by known identifiers, or fetching multiple records in a single query.

### Select records using a List

```kotlin
@SelectByIds
suspend fun findByIds(
    ids: List<Long>
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE id IN (:ids)
```

Usage:

```kotlin
val todos = dao.findByIds(listOf(1L, 2L, 3L))
```

### Select records using a Set

```kotlin
@SelectByIds
suspend fun findByIdSet(
    ids: Set<Long>
): List<TodoEntity>
```

Usage:

```kotlin
val todos = dao.findByIdSet(setOf(1L, 2L, 3L))
```

### Select records using a Collection

```kotlin
@SelectByIds
suspend fun findByIdCollection(
    ids: Collection<Long>
): List<TodoEntity>
```

Usage:

```kotlin
val todos = dao.findByIdCollection(listOf(1L, 2L))
```

### Observe multiple records

```kotlin
@SelectByIds
fun observeByIds(
    ids: List<Long>
): Flow<List<TodoEntity>>
```

Usage:

```kotlin
dao.observeByIds(listOf(1L, 2L)).collect { todos ->
    // Update the UI
}
```

### Empty collections

```kotlin
val todos = dao.findByIds(emptyList())
```

An empty collection matches no records and returns an empty list.

If some primary-key values do not exist, only the matching records are returned.

### Rules

- Only entities with a single-column primary key are supported.
- The method must declare exactly one collection parameter.
- Supported collection types are `List`, `Set`, and `Collection`.
- The collection and its elements must be non-null.
- The collection element type must match the primary-key type.
- The order of returned records is not guaranteed to match the input collection order.

For composite primary keys, use `@SelectById` or an appropriate native Room query.

`@SelectByIds` does not require annotation parameters.

---

## @SelectOne

Selects at most one record, optionally matching filtering and sorting conditions.

Use `@SelectOne` when you need the first matching record, the latest record, or a single record selected by a property other than its primary key.

Unlike `@SelectById`, this annotation is not restricted to primary-key lookups.

### Select any single record

```kotlin
@SelectOne
suspend fun getOne(): TodoEntity?
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
LIMIT 1
```

Without sorting, the selected record is not guaranteed to be deterministic.

### Select the first record by primary-key order

```kotlin
@SelectOne(orderBy = "id")
suspend fun getFirst(): TodoEntity?
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
ORDER BY id ASC
LIMIT 1
```

### Select the record with the highest ID

```kotlin
@SelectOne(
    orderBy = "id",
    descending = true
)
suspend fun getLatest(): TodoEntity?
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
ORDER BY id DESC
LIMIT 1
```

This example assumes that higher IDs represent newer records. Use a timestamp property when chronological ordering is required.

### Select a record by a property

```kotlin
@SelectOne(property = "title")
suspend fun findByTitle(title: String): TodoEntity?
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE title = :title
LIMIT 1
```

Usage:

```kotlin
val todo = dao.findByTitle("Buy groceries")
```

### Select the latest matching record

```kotlin
@SelectOne(
    property = "completed",
    orderBy = "id",
    descending = true
)
suspend fun getLatestByStatus(
    completed: Boolean
): TodoEntity?
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = :completed
ORDER BY id DESC
LIMIT 1
```

Usage:

```kotlin
val latestCompleted = dao.getLatestByStatus(true)
val latestPending = dao.getLatestByStatus(false)
```

### Select a record using a constant predicate

```kotlin
@SelectOne(
    property = "completed",
    value = "true",
    orderBy = "id",
    descending = true
)
suspend fun getLatestCompleted(): TodoEntity?
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = 1
ORDER BY id DESC
LIMIT 1
```

Usage:

```kotlin
val todo = dao.getLatestCompleted()
```

The filtering value is defined directly in the annotation, so no method parameter is required.

### Observe a single matching record

```kotlin
@SelectOne(
    property = "completed",
    value = "false",
    orderBy = "id"
)
fun observeFirstPending(): Flow<TodoEntity?>
```

Usage:

```kotlin
dao.observeFirstPending().collect { todo ->
    // Update the UI
}
```

### Parameters

| Parameter | Description |
|---|---|
| `property` | Property used for filtering. Optional. |
| `operator` | Comparison operator. Defaults to `EQUAL`. |
| `and` | Additional AND conditions. |
| `or` | Additional OR conditions. |
| `value` | Optional constant filtering value. |
| `orderBy` | Property used for sorting. |
| `descending` | Sort in descending order. Defaults to `false`. |
| `sort` | Multiple sorting conditions. |

### Rules

- Returns at most one record.
- Returns `null` when no records match.
- Automatically applies `LIMIT 1`.
- Filtering conditions are optional.
- Sorting is recommended when multiple records may match.
- Does not guarantee that the filtering property is unique.

Use `@SelectById` when selecting a record by its primary key.

---

## @SelectWhere

Selects multiple records matching one or more filtering conditions.

This annotation supports comparison operators, dynamic parameters, constant predicates, AND and OR conditions, sorting, limits, and pagination.

### Select records by a property

```kotlin
@SelectWhere(property = "title")
suspend fun findByTitle(
    title: String
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE title = :title
```

Usage:

```kotlin
val todos = dao.findByTitle("Buy groceries")
```

The default comparison operator is `EQUAL`.

### Select records by a Boolean property

```kotlin
@SelectWhere(property = "completed")
suspend fun findByStatus(
    completed: Boolean
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = :completed
```

Usage:

```kotlin
val completed = dao.findByStatus(true)
val pending = dao.findByStatus(false)
```

### Observe matching records

```kotlin
@SelectWhere(property = "completed")
fun observeByStatus(
    completed: Boolean
): Flow<List<TodoEntity>>
```

Usage:

```kotlin
dao.observeByStatus(false).collect { todos ->
    // Update the UI
}
```

### Select records using a constant predicate

```kotlin
@SelectWhere(
    property = "completed",
    value = "true"
)
suspend fun getCompleted(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = 1
```

Usage:

```kotlin
val completed = dao.getCompleted()
```

### Observe records using a constant predicate

```kotlin
@SelectWhere(
    property = "completed",
    value = "false"
)
fun observePending(): Flow<List<TodoEntity>>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = 0
```

Usage:

```kotlin
dao.observePending().collect { todos ->
    // Update the UI
}
```

### Search records using LIKE

```kotlin
@SelectWhere(
    property = "title",
    operator = WhereOperator.LIKE
)
suspend fun searchByTitle(
    pattern: String
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE title LIKE :pattern
```

Usage:

```kotlin
val todos = dao.searchByTitle("%groceries%")
```

Provide SQL wildcard characters in the parameter when needed.

For example:

| Pattern | Meaning |
|---|---|
| `"Buy%"` | Starts with Buy. |
| `"%groceries"` | Ends with groceries. |
| `"%groceries%"` | Contains groceries. |

### Select records using AND conditions

```kotlin
@SelectWhere(
    property = "completed",
    and = [
        WhereCondition(property = "title")
    ]
)
suspend fun findByStatusAndTitle(
    completed: Boolean,
    title: String
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = :completed
AND title = :title
```

Usage:

```kotlin
val todos = dao.findByStatusAndTitle(
    false,
    "Buy groceries"
)
```

Both conditions must be satisfied.

### Select records using OR conditions

```kotlin
@SelectWhere(
    property = "title",
    or = [
        WhereCondition(property = "title")
    ]
)
suspend fun findByEitherTitle(
    firstTitle: String,
    secondTitle: String
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE title = :firstTitle
OR title = :secondTitle
```

Usage:

```kotlin
val todos = dao.findByEitherTitle(
    "Buy groceries",
    "Read a book"
)
```

At least one condition must be satisfied.

### Combine dynamic and constant predicates

```kotlin
@SelectWhere(
    property = "completed",
    value = "false",
    and = [
        WhereCondition(
            property = "title",
            operator = WhereOperator.LIKE
        )
    ]
)
suspend fun searchPending(
    pattern: String
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = 0
AND title LIKE :pattern
```

Usage:

```kotlin
val todos = dao.searchPending("%groceries%")
```

Only dynamic conditions require method parameters.

### Combine AND and OR conditions

```kotlin
@SelectWhere(
    property = "completed",
    value = "false",
    and = [
        WhereCondition(
            property = "title",
            operator = WhereOperator.LIKE
        )
    ],
    or = [
        WhereCondition(property = "id")
    ]
)
suspend fun searchPendingOrFindById(
    pattern: String,
    id: Long
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE (
    (completed = 0 AND title LIKE :pattern)
    OR id = :id
)
```

Usage:

```kotlin
val todos = dao.searchPendingOrFindById(
    "%groceries%",
    42L
)
```

The primary condition and additional AND conditions form a group. Additional OR conditions are evaluated against that group.

### Select records using IN

```kotlin
@SelectWhere(
    property = "title",
    operator = WhereOperator.IN
)
suspend fun findByTitles(
    titles: List<String>
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE title IN (:titles)
```

Usage:

```kotlin
val todos = dao.findByTitles(
    listOf("Buy groceries", "Read a book")
)
```

### Select records using NOT IN

```kotlin
@SelectWhere(
    property = "title",
    operator = WhereOperator.NOT_IN
)
suspend fun excludeTitles(
    titles: List<String>
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE title NOT IN (:titles)
```

Usage:

```kotlin
val todos = dao.excludeTitles(
    listOf("Buy groceries", "Read a book")
)
```

An empty collection used with `IN` matches no records. An empty collection used with `NOT_IN` matches all records when it is the only filtering condition.

### Select matching records with sorting

```kotlin
@SelectWhere(
    property = "completed",
    orderBy = "title"
)
suspend fun findByStatusSorted(
    completed: Boolean
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = :completed
ORDER BY title ASC
```

### Select matching records with a limit

```kotlin
@SelectWhere(
    property = "completed",
    value = "false",
    orderBy = "id",
    descending = true,
    limit = 10
)
suspend fun getLatestPending(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = 0
ORDER BY id DESC
LIMIT 10
```

### Select matching records with multiple sorting properties

```kotlin
@SelectWhere(
    property = "completed",
    value = "false",
    sort = [
        SortCondition("title"),
        SortCondition("id", descending = true)
    ]
)
suspend fun getPendingSorted(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = 0
ORDER BY title ASC, id DESC
```

### Select matching records with a fixed offset

```kotlin
@SelectWhere(
    property = "completed",
    value = "false",
    orderBy = "id",
    limit = 20,
    offset = 20
)
suspend fun getSecondPendingPage(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = 0
ORDER BY id ASC
LIMIT 20 OFFSET 20
```

### Select matching records with dynamic pagination

```kotlin
@SelectWhere(
    property = "completed",
    orderBy = "id",
    paginated = true
)
suspend fun getPageByStatus(
    completed: Boolean,
    limit: Int,
    offset: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = :completed
ORDER BY id ASC
LIMIT :limit OFFSET :offset
```

Usage:

```kotlin
val firstPage = dao.getPageByStatus(false, 20, 0)
val secondPage = dao.getPageByStatus(false, 20, 20)
```

Dynamic pagination parameters must appear after all dynamic filtering parameters.

### Parameters

| Parameter | Default | Description |
|---|---|---|
| `property` | Required | Property used for the primary filtering condition. |
| `operator` | `EQUAL` | Comparison operator. |
| `and` | `[]` | Additional AND conditions. |
| `or` | `[]` | Additional OR conditions. |
| `value` | Omitted | Optional constant filtering value. |
| `orderBy` | `""` | Property used for sorting. |
| `descending` | `false` | Sort in descending order. |
| `limit` | `-1` | Maximum number of returned records. |
| `sort` | `[]` | Multiple sorting conditions. |
| `offset` | `0` | Number of records to skip. |
| `paginated` | `false` | Enable dynamic limit and offset parameters. |

See [Conditions](conditions.md) for the complete list of comparison operators, null checks, constant predicates, and parameter binding rules.

---

## Choosing the right annotation

| Requirement | Recommended annotation |
|---|---|
| Retrieve all records | `@SelectAll` |
| Observe all records | `@SelectAll` with `Flow` |
| Retrieve a record by its primary key | `@SelectById` |
| Observe a record by its primary key | `@SelectById` with `Flow` |
| Retrieve multiple records by primary keys | `@SelectByIds` |
| Retrieve a record using a composite primary key | `@SelectById` |
| Retrieve the first or latest record | `@SelectOne` with sorting |
| Retrieve one record matching a condition | `@SelectOne` |
| Retrieve multiple matching records | `@SelectWhere` |
| Search records by a property | `@SelectWhere` |
| Retrieve records matching a constant value | `@SelectWhere` with `value` |
| Retrieve a single record matching a constant value | `@SelectOne` with `value` |
| Retrieve paginated records | `@SelectAll` or `@SelectWhere` |

## General rules

- Declare selection methods inside a `@RoomKitDao` interface.
- Methods must be abstract, non-generic, and non-extension methods.
- Method parameters must be non-null.
- Use `suspend` methods for one-shot queries.
- Use non-suspend methods returning `Flow` for observable queries.
- Use nullable entity return types for single-record queries.
- Use non-null lists of non-null entities for multiple-record queries.
- Reference entity properties rather than database column names in RoomKit annotations.
- Dynamic filtering parameters must match the corresponding property types.
- Dynamic parameters follow the order of the primary condition, additional AND conditions, and additional OR conditions.
- Constant predicates and null-check operators do not consume method parameters.
- Dynamic pagination parameters must appear last.
- Use deterministic sorting when record order matters.
- Continue using native Room queries for operations that cannot be expressed using RoomKit annotations.

The equivalent SQL statements in this guide illustrate query behavior. Generated SQL may differ in identifier quoting, formatting, and parentheses without changing its meaning.

## Related documentation

| Documentation | Description |
|---|---|
| [Tutorial](tutorial.md) | Getting Started with RoomKit. |
| [Installation](installation.md) | Room and RoomKit Installation. |
| [Integration](integration.md) | Integrate RoomKit into real-world applications. |
| [Conditions](conditions.md) | Use comparison operators, constants, AND, and OR conditions. |
| [Count and Exists](count-and-exists.md) | Explore scalar and observable queries. |
| [Deletions](delete.md) | Explore supported deletion operations. |
| [Sorting and Pagination](sorting-and-pagination.md) | Sort records and retrieve pages of data. |
| [Limitations](limitations.md) | Understand supported and unsupported capabilities. |
| [API Reference](api-reference.md) | Explore public annotation declarations. |
| [AI Integration](ai-integration.md) | Use RoomKit with AI coding assistants. |

RoomKit simplifies common database operations without replacing Room or restricting access to its capabilities.

**Write the intent. Let RoomKit generate the SQL.**