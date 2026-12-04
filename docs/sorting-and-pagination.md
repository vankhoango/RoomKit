# Sorting and Pagination

[README](../README.md)

RoomKit provides declarative sorting, limiting, and pagination capabilities without requiring developers to manually write SQL statements.

These features can be used to control record ordering, retrieve a limited number of records, implement paginated lists, and combine filtering with sorting and pagination.

All queries are generated at compile time and executed by Room.

## 1. Supported annotations

| Annotation | Sorting | Limit | Offset | Dynamic pagination |
|---|---|---|---|---|
| `@SelectAll` | Yes | Yes | Yes | Yes |
| `@SelectWhere` | Yes | Yes | Yes | Yes |
| `@SelectOne` | Yes | Automatically limited to one record | No | No |
| `@SelectById` | No | No | No | No |
| `@SelectByIds` | No | No | No | No |
| `@Count` | No | No | No | No |
| `@Exists` | No | No | No | No |

Deletion annotations do not support sorting, limits, or pagination.

All examples in this guide use `TodoEntity` from the README.

Declare the following methods inside an interface annotated with `@RoomKitDao`.

```kotlin
import net.khoango.roomkit.*
import kotlinx.coroutines.flow.Flow
```

Invoke one-shot suspend methods from a coroutine.

## 2. Available parameters

| Parameter | Default | Description |
|---|---|---|
| `orderBy` | `""` | Property used for single-property sorting. |
| `descending` | `false` | Sort in descending order. |
| `sort` | `[]` | Multiple sorting conditions. |
| `limit` | `-1` | Maximum number of returned records. |
| `offset` | `0` | Number of matching records to skip. |
| `paginated` | `false` | Enable dynamic limit and offset parameters. |

The availability of each parameter depends on the annotation.

---

## 3. Single-property sorting

Single-property sorting uses the `orderBy` and `descending` parameters.

The `orderBy` parameter references a persisted Kotlin entity property rather than its SQL column name.

### Sort in ascending order

```kotlin
@SelectAll(orderBy = "title")
suspend fun getAllByTitle(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
ORDER BY title ASC
```

Usage:

```kotlin
val todos = dao.getAllByTitle()
```

Ascending order is the default sorting direction.

### Sort in descending order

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

Usage:

```kotlin
val todos = dao.getAllDescending()
```

### Sort by priority

```kotlin
@SelectAll(
    orderBy = "priority",
    descending = true
)
suspend fun getAllByPriority(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
ORDER BY priority DESC
```

Records with higher priority values appear before records with lower priority values.

### Observe sorted records

```kotlin
@SelectAll(orderBy = "title")
fun observeAllByTitle(): Flow<List<TodoEntity>>
```

Usage:

```kotlin
dao.observeAllByTitle().collect { todos ->
    // Update the UI
}
```

Room executes the observable query using the specified sorting order whenever relevant database invalidation causes the query to run again.

### Sorting properties with custom column names

Consider the following entity property:

```kotlin
@ColumnInfo(name = "completed_at")
val completedAt: Long?
```

Use the Kotlin property name in the annotation:

```kotlin
@SelectAll(
    orderBy = "completedAt",
    descending = true
)
suspend fun getAllByCompletionDate(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
ORDER BY completed_at DESC
```

RoomKit automatically resolves the corresponding database column name.

### Rules

- `orderBy` must reference a valid persisted entity property.
- Ascending order is the default.
- `descending = true` requires a sorting property.
- Single-property sorting cannot be combined with the `sort` parameter.
- Sorting follows SQLite's ordering, collation, and NULL semantics.

Without an explicit sorting condition, the order of returned records is unspecified.

---

## 4. Multiple-property sorting

Use the `sort` parameter when records must be ordered by more than one property.

Each sorting condition is declared using `SortCondition`.

### SortCondition parameters

| Parameter | Default | Description |
|---|---|---|
| `property` | Required | Persisted Kotlin entity property used for sorting. |
| `descending` | `false` | Sort this property in descending order. |

Sorting conditions are applied in declaration order.

### Sort by multiple properties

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

Records are first sorted by completion status. Records with the same completion status are then sorted by title.

### Combine ascending and descending sorting

```kotlin
@SelectAll(
    sort = [
        SortCondition(
            property = "priority",
            descending = true
        ),
        SortCondition(property = "id")
    ]
)
suspend fun getAllByPriority(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
ORDER BY priority DESC, id ASC
```

Records with higher priorities appear first.

When multiple records have the same priority, their identifiers determine the final ordering.

### Sort by three properties

```kotlin
@SelectAll(
    sort = [
        SortCondition("completed"),
        SortCondition("priority", descending = true),
        SortCondition("id")
    ]
)
suspend fun getOrganizedTodos(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
ORDER BY completed ASC, priority DESC, id ASC
```

The sorting order is:

1. Completion status in ascending order.
2. Priority in descending order.
3. Identifier in ascending order.

Each subsequent property resolves ties from the preceding sorting properties.

### Observe records with multiple sorting conditions

```kotlin
@SelectAll(
    sort = [
        SortCondition("priority", true),
        SortCondition("id")
    ]
)
fun observeSorted(): Flow<List<TodoEntity>>
```

Usage:

```kotlin
dao.observeSorted().collect { todos ->
    // Display sorted records
}
```

### Single-property vs. multiple-property sorting

Single-property sorting:

```kotlin
@SelectAll(
    orderBy = "priority",
    descending = true
)
suspend fun getAllByPriority(): List<TodoEntity>
```

Multiple-property sorting:

```kotlin
@SelectAll(
    sort = [
        SortCondition("priority", true),
        SortCondition("id")
    ]
)
suspend fun getAllByPriorityAndId(): List<TodoEntity>
```

Use single-property sorting when one property is sufficient.

Use multiple-property sorting when additional ordering rules or deterministic tie-breaking are required.

### Rules

- Sorting conditions are applied in declaration order.
- Each condition must reference a valid persisted property.
- Each property can have its own sorting direction.
- Duplicate sorting columns are not supported.
- Do not combine `sort` with a nonempty `orderBy`.
- Do not set the annotation-level `descending` parameter to `true` when using `sort`.
- Use a unique final sorting property, such as a primary key, when deterministic ordering is required.

---

## 5. Sorting filtered records

Sorting can be combined with filtering conditions using `@SelectWhere`.

Filtering determines which records match the query. Sorting determines the order in which those matching records are returned.

### Filter and sort by a property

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

Usage:

```kotlin
val pending = dao.findByStatusSorted(false)
```

### Sort records matching a constant predicate

```kotlin
@SelectWhere(
    property = "completed",
    value = "false",
    orderBy = "priority",
    descending = true
)
suspend fun getPendingByPriority(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = 0
ORDER BY priority DESC
```

### Filter and sort by multiple properties

```kotlin
@SelectWhere(
    property = "completed",
    value = "false",
    sort = [
        SortCondition("priority", true),
        SortCondition("id")
    ]
)
suspend fun getPendingSorted(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = 0
ORDER BY priority DESC, id ASC
```

### Combine comparison operators and sorting

```kotlin
@SelectWhere(
    property = "priority",
    operator = WhereOperator.GREATER_THAN_OR_EQUAL,
    sort = [
        SortCondition("priority", true),
        SortCondition("id")
    ]
)
suspend fun findHighPriority(
    minPriority: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE priority >= :minPriority
ORDER BY priority DESC, id ASC
```

Usage:

```kotlin
val todos = dao.findHighPriority(3)
```

### Observe filtered and sorted records

```kotlin
@SelectWhere(
    property = "completed",
    value = "false",
    sort = [
        SortCondition("priority", true),
        SortCondition("id")
    ]
)
fun observePendingSorted(): Flow<List<TodoEntity>>
```

Usage:

```kotlin
dao.observePendingSorted().collect { todos ->
    // Display pending tasks by priority
}
```

See [Conditions](conditions.md) for supported filtering operators and logical grouping.

---

## 6. Sorting single-record queries

`@SelectOne` supports sorting to determine which record is returned when multiple records match a query.

The annotation automatically limits the result to at most one record.

### Select the first record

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

### Select the record with the highest identifier

```kotlin
@SelectOne(
    orderBy = "id",
    descending = true
)
suspend fun getLast(): TodoEntity?
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
ORDER BY id DESC
LIMIT 1
```

Higher identifiers do not necessarily represent newer records. Use an appropriate timestamp property when chronological ordering is required.

### Select the highest-priority record

```kotlin
@SelectOne(
    sort = [
        SortCondition("priority", true),
        SortCondition("id")
    ]
)
suspend fun getHighestPriority(): TodoEntity?
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
ORDER BY priority DESC, id ASC
LIMIT 1
```

If multiple records have the same highest priority, the record with the lowest identifier is selected.

### Select the highest-priority pending record

```kotlin
@SelectOne(
    property = "completed",
    value = "false",
    sort = [
        SortCondition("priority", true),
        SortCondition("id")
    ]
)
suspend fun getNextPending(): TodoEntity?
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = 0
ORDER BY priority DESC, id ASC
LIMIT 1
```

### Select the most recently completed record

```kotlin
@SelectOne(
    property = "completedAt",
    operator = WhereOperator.IS_NOT_NULL,
    sort = [
        SortCondition("completedAt", true),
        SortCondition("id", true)
    ]
)
suspend fun getMostRecentlyCompleted(): TodoEntity?
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completedAt IS NOT NULL
ORDER BY completedAt DESC, id DESC
LIMIT 1
```

This example assumes that larger completion timestamps represent more recent completion times.

### Observe the highest-priority pending record

```kotlin
@SelectOne(
    property = "completed",
    value = "false",
    sort = [
        SortCondition("priority", true),
        SortCondition("id")
    ]
)
fun observeNextPending(): Flow<TodoEntity?>
```

Usage:

```kotlin
dao.observeNextPending().collect { todo ->
    // Display the next pending task
}
```

### Rules

- `@SelectOne` always returns at most one record.
- Sorting determines which matching record is selected.
- Without sorting, the selected record is unspecified.
- Returns `null` when no records match.
- Supports both single-property and multiple-property sorting.
- Does not accept custom limits, offsets, or dynamic pagination.

---

## 7. Static limits

The `limit` parameter specifies the maximum number of records returned by a query.

Static limits are supported by `@SelectAll` and `@SelectWhere`.

### Retrieve a limited number of records

```kotlin
@SelectAll(limit = 10)
suspend fun getTen(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
LIMIT 10
```

Returns at most ten records.

Without sorting, the particular records returned are unspecified.

### Retrieve the ten highest identifiers

```kotlin
@SelectAll(
    orderBy = "id",
    descending = true,
    limit = 10
)
suspend fun getLastTen(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
ORDER BY id DESC
LIMIT 10
```

### Retrieve the five highest-priority records

```kotlin
@SelectAll(
    sort = [
        SortCondition("priority", true),
        SortCondition("id")
    ],
    limit = 5
)
suspend fun getTopFive(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
ORDER BY priority DESC, id ASC
LIMIT 5
```

### Limit filtered records

```kotlin
@SelectWhere(
    property = "completed",
    value = "false",
    sort = [
        SortCondition("priority", true),
        SortCondition("id")
    ],
    limit = 5
)
suspend fun getTopFivePending(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = 0
ORDER BY priority DESC, id ASC
LIMIT 5
```

### Observe a limited result

```kotlin
@SelectAll(
    orderBy = "id",
    descending = true,
    limit = 10
)
fun observeLastTen(): Flow<List<TodoEntity>>
```

The observable query returns at most ten records each time it executes.

### Limit values

| Value | Behavior |
|---|---|
| `-1` | No explicit SQL LIMIT is generated. |
| `0` | Returns no records. |
| Positive integer | Returns at most the specified number of records. |
| Less than `-1` | Invalid annotation configuration. |

The default limit is `-1`.

### Unlimited results

```kotlin
@SelectAll(
    orderBy = "id",
    limit = -1
)
suspend fun getAll(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
ORDER BY id ASC
```

Because `-1` is the default, the `limit` parameter can be omitted.

### Zero limit

```kotlin
@SelectAll(limit = 0)
suspend fun getEmptyResult(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
LIMIT 0
```

The method returns an empty list.

### Rules

- Static limits must be `-1`, zero, or a positive integer.
- A positive limit defines the maximum result size, not a guaranteed result size.
- Sorting is recommended when retrieving a specific subset of records.
- Static limits cannot be combined with dynamic pagination.
- Static limits are not supported by `@SelectOne`, which already applies its own limit.

---

## 8. Static offsets

The `offset` parameter specifies how many matching records are skipped before returning results.

Static offsets are supported by `@SelectAll` and `@SelectWhere`.

A positive static offset requires both a static limit and explicit sorting.

### Retrieve the first page

```kotlin
@SelectAll(
    orderBy = "id",
    limit = 20
)
suspend fun getFirstPage(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
ORDER BY id ASC
LIMIT 20
```

### Retrieve the second page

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

The first twenty records are skipped, and up to twenty subsequent records are returned.

### Retrieve the third page

```kotlin
@SelectAll(
    orderBy = "id",
    limit = 20,
    offset = 40
)
suspend fun getThirdPage(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
ORDER BY id ASC
LIMIT 20 OFFSET 40
```

### Understanding offsets

For a page size of twenty:

| Page number | Limit | Offset |
|---|---:|---:|
| 1 | 20 | 0 |
| 2 | 20 | 20 |
| 3 | 20 | 40 |
| 4 | 20 | 60 |
| 5 | 20 | 80 |

An offset represents the number of records to skip, not the page number.

### Offset with filtering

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

The offset skips matching pending records rather than arbitrary records from the entire table.

### Offset with multiple sorting properties

```kotlin
@SelectAll(
    sort = [
        SortCondition("priority", true),
        SortCondition("id")
    ],
    limit = 20,
    offset = 20
)
suspend fun getSecondPriorityPage(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
ORDER BY priority DESC, id ASC
LIMIT 20 OFFSET 20
```

### Observe a fixed page

```kotlin
@SelectAll(
    orderBy = "id",
    limit = 20,
    offset = 20
)
fun observeSecondPage(): Flow<List<TodoEntity>>
```

The observable query continues to represent the same limit and offset, but the records occupying that page may change when the database changes.

### Offset values

| Value | Behavior |
|---|---|
| `0` | Starts from the beginning of the matching result. |
| Positive integer | Skips the specified number of matching records. |
| Negative integer | Invalid annotation configuration. |

If the offset exceeds the number of matching records, the query returns an empty list.

### Rules

- Static offsets must be non-negative.
- A positive offset requires a static limit.
- A positive offset requires explicit sorting.
- Static offsets cannot be combined with dynamic pagination.
- Offsets are applied to the filtered and ordered result.
- Static offsets are not supported by `@SelectOne`.

---

## 9. Dynamic pagination

Dynamic pagination allows the limit and offset to be supplied when a DAO method is called.

Enable dynamic pagination using:

```kotlin
paginated = true
```

Dynamic pagination is supported by `@SelectAll` and `@SelectWhere`.

Unlike static pagination, dynamic pagination allows the same DAO method to retrieve different pages.

### Retrieve a dynamic page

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

### Change the page size

The same method can retrieve different page sizes.

```kotlin
val smallPage = dao.getPage(10, 0)
val mediumPage = dao.getPage(20, 0)
val largePage = dao.getPage(50, 0)
```

The page size is determined by the supplied limit.

### Dynamic pagination in descending order

```kotlin
@SelectAll(
    orderBy = "id",
    descending = true,
    paginated = true
)
suspend fun getDescendingPage(
    limit: Int,
    offset: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
ORDER BY id DESC
LIMIT :limit OFFSET :offset
```

### Dynamic pagination with multiple sorting properties

```kotlin
@SelectAll(
    sort = [
        SortCondition("priority", true),
        SortCondition("id")
    ],
    paginated = true
)
suspend fun getPriorityPage(
    limit: Int,
    offset: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
ORDER BY priority DESC, id ASC
LIMIT :limit OFFSET :offset
```

Usage:

```kotlin
val todos = dao.getPriorityPage(20, 40)
```

### Observe a dynamic page

```kotlin
@SelectAll(
    orderBy = "id",
    paginated = true
)
fun observePage(
    limit: Int,
    offset: Int
): Flow<List<TodoEntity>>
```

Usage:

```kotlin
dao.observePage(20, 40).collect { todos ->
    // Display the third page
}
```

The supplied limit and offset remain fixed for that observable query.

To observe a different page, call the DAO method with different pagination values.

### Rules

- Dynamic pagination requires `paginated = true`.
- Explicit sorting is required.
- The final two method parameters must be non-null `Int` values.
- The first pagination parameter represents the limit.
- The second pagination parameter represents the offset.
- Dynamic pagination cannot be combined with a non-default static limit or offset.
- Both one-shot and observable queries are supported.
- Runtime pagination values must be validated by the application.

---

## 10. Dynamic pagination with filtering

Dynamic pagination can be combined with all supported filtering conditions in `@SelectWhere`.

### Paginate records matching a property

```kotlin
@SelectWhere(
    property = "title",
    orderBy = "id",
    paginated = true
)
suspend fun getPageByTitle(
    title: String,
    limit: Int,
    offset: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE title = :title
ORDER BY id ASC
LIMIT :limit OFFSET :offset
```

Usage:

```kotlin
val todos = dao.getPageByTitle(
    "Shopping",
    20,
    0
)
```

### Paginate records by status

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

### Paginate records using a constant predicate

```kotlin
@SelectWhere(
    property = "completed",
    value = "false",
    orderBy = "id",
    paginated = true
)
suspend fun getPendingPage(
    limit: Int,
    offset: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = 0
ORDER BY id ASC
LIMIT :limit OFFSET :offset
```

The constant predicate does not require a method parameter.

### Paginate search results

```kotlin
@SelectWhere(
    property = "title",
    operator = WhereOperator.LIKE,
    sort = [
        SortCondition("title"),
        SortCondition("id")
    ],
    paginated = true
)
suspend fun searchPage(
    pattern: String,
    limit: Int,
    offset: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE title LIKE :pattern
ORDER BY title ASC, id ASC
LIMIT :limit OFFSET :offset
```

Usage:

```kotlin
val results = dao.searchPage(
    "%shopping%",
    20,
    0
)
```

### Paginate records using collection conditions

```kotlin
@SelectWhere(
    property = "priority",
    operator = WhereOperator.IN,
    sort = [
        SortCondition("priority", true),
        SortCondition("id")
    ],
    paginated = true
)
suspend fun getPageByPriorities(
    priorities: List<Int>,
    limit: Int,
    offset: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE priority IN (:priorities)
ORDER BY priority DESC, id ASC
LIMIT :limit OFFSET :offset
```

Usage:

```kotlin
val todos = dao.getPageByPriorities(
    listOf(3, 4, 5),
    20,
    0
)
```

### Paginate records using null checks

```kotlin
@SelectWhere(
    property = "completedAt",
    operator = WhereOperator.IS_NOT_NULL,
    sort = [
        SortCondition("completedAt", true),
        SortCondition("id")
    ],
    paginated = true
)
suspend fun getCompletedPage(
    limit: Int,
    offset: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completedAt IS NOT NULL
ORDER BY completedAt DESC, id ASC
LIMIT :limit OFFSET :offset
```

Null-check operators do not require filtering parameters.

### Paginate records using combined conditions

```kotlin
@SelectWhere(
    property = "completed",
    value = "false",
    and = [
        WhereCondition(
            property = "priority",
            operator = WhereOperator.GREATER_THAN_OR_EQUAL
        )
    ],
    sort = [
        SortCondition("priority", true),
        SortCondition("id")
    ],
    paginated = true
)
suspend fun getUrgentPendingPage(
    minPriority: Int,
    limit: Int,
    offset: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = 0
AND priority >= :minPriority
ORDER BY priority DESC, id ASC
LIMIT :limit OFFSET :offset
```

Usage:

```kotlin
val firstPage = dao.getUrgentPendingPage(3, 20, 0)
val secondPage = dao.getUrgentPendingPage(3, 20, 20)
```

### Combine AND, OR, and pagination

```kotlin
@SelectWhere(
    property = "completed",
    value = "false",
    and = [
        WhereCondition(
            property = "priority",
            operator = WhereOperator.GREATER_THAN
        )
    ],
    or = [
        WhereCondition(
            property = "title",
            operator = WhereOperator.LIKE
        )
    ],
    orderBy = "id",
    paginated = true
)
suspend fun getMatchingPage(
    minPriority: Int,
    pattern: String,
    limit: Int,
    offset: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE (
    (completed = 0 AND priority > :minPriority)
    OR title LIKE :pattern
)
ORDER BY id ASC
LIMIT :limit OFFSET :offset
```

Usage:

```kotlin
val todos = dao.getMatchingPage(
    3,
    "%shopping%",
    20,
    0
)
```

Filtering is applied before sorting and pagination.

---

## 11. Dynamic parameter binding

When dynamic pagination is enabled, method parameters must follow this order:

1. Dynamic primary filtering condition.
2. Dynamic AND conditions, in declaration order.
3. Dynamic OR conditions, in declaration order.
4. Pagination limit.
5. Pagination offset.

Constant predicates and null-check operators do not consume method parameters.

For example:

```kotlin
@SelectWhere(
    property = "completed",
    value = "false",
    and = [
        WhereCondition(
            property = "completedAt",
            operator = WhereOperator.IS_NULL
        ),
        WhereCondition(
            property = "priority",
            operator = WhereOperator.GREATER_THAN
        )
    ],
    or = [
        WhereCondition(
            property = "title",
            operator = WhereOperator.LIKE
        )
    ],
    orderBy = "id",
    paginated = true
)
suspend fun getMatchingPage(
    minPriority: Int,
    pattern: String,
    limit: Int,
    offset: Int
): List<TodoEntity>
```

The parameters are bound as follows:

| Condition or operation | Method parameter |
|---|---|
| `completed = false` | None |
| `completedAt IS NULL` | None |
| `priority >` | `minPriority` |
| `title LIKE` | `pattern` |
| LIMIT | `limit` |
| OFFSET | `offset` |

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE (
    (
        completed = 0
        AND completedAt IS NULL
        AND priority > :minPriority
    )
    OR title LIKE :pattern
)
ORDER BY id ASC
LIMIT :limit OFFSET :offset
```

### Pagination parameter names

The pagination parameters do not have to be named `limit` and `offset`.

For example:

```kotlin
@SelectAll(
    orderBy = "id",
    paginated = true
)
suspend fun getPage(
    pageSize: Int,
    skip: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
ORDER BY id ASC
LIMIT :pageSize OFFSET :skip
```

The final two parameter positions determine their purpose.

Both parameters must have the non-null `Int` type.

---

## 12. Static vs. dynamic pagination

| Feature | Static pagination | Dynamic pagination |
|---|---|---|
| Limit source | Annotation | Method parameter |
| Offset source | Annotation | Method parameter |
| Values determined | Compile time | Runtime |
| Reusable for different pages | No | Yes |
| Sorting required | When offset is positive | Always |
| Observable queries | Supported | Supported |

### Static pagination

```kotlin
@SelectAll(
    orderBy = "id",
    limit = 20,
    offset = 40
)
suspend fun getThirdPage(): List<TodoEntity>
```

Use static pagination when the required limit and offset are fixed.

### Dynamic pagination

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

Use dynamic pagination when the application determines the page size and page position at runtime.

For most paginated interfaces, dynamic pagination provides greater flexibility.

---

## 13. Stable ordering

Stable ordering is important when implementing pagination.

If multiple records have identical sorting values, their relative order is not guaranteed unless additional sorting conditions resolve those ties.

Consider the following records:

| ID | Priority | Title |
|---:|---:|---|
| 1 | 5 | Buy groceries |
| 2 | 5 | Read a book |
| 3 | 3 | Clean the room |
| 4 | 5 | Finish homework |
| 5 | 3 | Go shopping |

### Sorting by a non-unique property

```kotlin
@SelectAll(
    orderBy = "priority",
    descending = true,
    paginated = true
)
suspend fun getPriorityPage(
    limit: Int,
    offset: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
ORDER BY priority DESC
LIMIT :limit OFFSET :offset
```

Records with priority `5` appear before records with priority `3`.

However, the relative ordering of records sharing the same priority is unspecified.

### Add a unique tie-breaker

```kotlin
@SelectAll(
    sort = [
        SortCondition("priority", true),
        SortCondition("id")
    ],
    paginated = true
)
suspend fun getStablePriorityPage(
    limit: Int,
    offset: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
ORDER BY priority DESC, id ASC
LIMIT :limit OFFSET :offset
```

The resulting order is deterministic for an unchanged database state:

| Position | ID | Priority | Title |
|---:|---:|---:|---|
| 1 | 1 | 5 | Buy groceries |
| 2 | 2 | 5 | Read a book |
| 3 | 4 | 5 | Finish homework |
| 4 | 3 | 3 | Clean the room |
| 5 | 5 | 3 | Go shopping |

### Composite primary keys as tie-breakers

For entities with composite primary keys, include enough sorting properties to uniquely identify each record.

For example:

```kotlin
@SelectAll(
    sort = [
        SortCondition("role"),
        SortCondition("userId"),
        SortCondition("groupId")
    ],
    paginated = true
)
suspend fun getMembershipPage(
    limit: Int,
    offset: Int
): List<MembershipEntity>
```

This example assumes that `MembershipEntity` has a composite primary key consisting of `userId` and `groupId`.

### Database changes between pages

Deterministic sorting does not guarantee that separate page requests observe an unchanged database state.

Records may be inserted, deleted, or updated between page requests.

As a result:

- Records may move between pages.
- A record may appear in more than one page.
- A record may be skipped.
- The number of available pages may change.

These are characteristics of offset-based pagination rather than RoomKit-specific behavior.

Use an appropriate transaction, cursor-based pagination, or another application-level strategy when stronger consistency is required.

---

## 14. Calculating pagination values

Applications are responsible for calculating and validating dynamic pagination values.

### Calculate an offset from a page index

For zero-based page indexes:

```kotlin
val pageSize = 20
val pageIndex = 2

val offset = pageIndex * pageSize
```

Usage:

```kotlin
val todos = dao.getPage(pageSize, offset)
```

A page index of `2` represents the third page.

### Calculate an offset from a page number

For one-based page numbers:

```kotlin
val pageSize = 20
val pageNumber = 3

val offset = (pageNumber - 1) * pageSize
```

Usage:

```kotlin
val todos = dao.getPage(pageSize, offset)
```

Both examples produce an offset of `40`.

### Validate pagination values

A reusable application-level helper can validate the page size and page index before executing a query.

```kotlin
fun calculateOffset(
    pageIndex: Int,
    pageSize: Int
): Int {
    require(pageIndex >= 0) {
        "Page index must be non-negative"
    }

    require(pageSize > 0) {
        "Page size must be positive"
    }

    val offset = pageIndex.toLong() * pageSize

    require(offset <= Int.MAX_VALUE.toLong()) {
        "Offset exceeds the supported Int range"
    }

    return offset.toInt()
}
```

Usage:

```kotlin
val pageSize = 20
val offset = calculateOffset(
    pageIndex = 2,
    pageSize = pageSize
)

val todos = dao.getPage(pageSize, offset)
```

Using `Long` during the calculation prevents silent integer overflow before converting the result to `Int`.

### Validate dynamic limits and offsets

```kotlin
require(limit > 0) {
    "Limit must be positive"
}

require(offset >= 0) {
    "Offset must be non-negative"
}

val todos = dao.getPage(limit, offset)
```

RoomKit validates the annotation configuration and method parameter types at compile time.

Runtime parameter values are supplied directly to the generated query.

SQLite treats negative LIMIT and OFFSET values differently from RoomKit's static annotation validation rules. Applications should therefore reject unintended negative values before executing dynamic pagination queries.

---

## 15. Counting records for pagination

Pagination often requires knowing the total number of matching records.

Use `@Count` together with a paginated selection query.

### Count all records

```kotlin
@Count(TodoEntity::class)
suspend fun countAll(): Long

@SelectAll(
    orderBy = "id",
    paginated = true
)
suspend fun getPage(
    limit: Int,
    offset: Int
): List<TodoEntity>
```

Usage:

```kotlin
val total = dao.countAll()
val pageSize = 20

val pageCount = total / pageSize +
    if (total % pageSize == 0L) 0L else 1L

val firstPage = dao.getPage(pageSize, 0)
```

### Count filtered records

```kotlin
@Count(
    entity = TodoEntity::class,
    property = "completed",
    value = "false"
)
suspend fun countPending(): Long

@SelectWhere(
    property = "completed",
    value = "false",
    orderBy = "id",
    paginated = true
)
suspend fun getPendingPage(
    limit: Int,
    offset: Int
): List<TodoEntity>
```

Usage:

```kotlin
val total = dao.countPending()
val pageSize = 20

val pageCount = total / pageSize +
    if (total % pageSize == 0L) 0L else 1L

val todos = dao.getPendingPage(pageSize, 0)
```

The count and selection queries must use equivalent filtering conditions.

Sorting is unnecessary for count queries because the total number of matching records does not depend on their order.

### Determine whether another page exists

When the total count is available:

```kotlin
val hasNextPage =
    offset.toLong() + todos.size < total
```

Alternatively, retrieve one additional record:

```kotlin
val pageSize = 20

val result = dao.getPage(
    pageSize + 1,
    offset
)

val hasNextPage = result.size > pageSize
val items = result.take(pageSize)
```

This approach determines whether another matching record exists without executing a separate count query.

Validate the page size before adding one to it.

### Count and page consistency

Count and selection methods execute as separate queries.

Database contents may change between these operations, causing the total count and page contents to represent different database states.

Use an appropriate Room transaction when the count and page must be retrieved consistently within the same database operation.

See [Count and Exists](count-and-exists.md) for additional scalar query examples.

---

## 16. Observable sorting and pagination

Sorting and pagination can be used with observable queries returning `Flow`.

### Observe a sorted collection

```kotlin
@SelectAll(
    sort = [
        SortCondition("priority", true),
        SortCondition("id")
    ]
)
fun observeSorted(): Flow<List<TodoEntity>>
```

### Observe a limited collection

```kotlin
@SelectAll(
    orderBy = "id",
    descending = true,
    limit = 10
)
fun observeLastTen(): Flow<List<TodoEntity>>
```

### Observe a dynamic page

```kotlin
@SelectAll(
    orderBy = "id",
    paginated = true
)
fun observePage(
    limit: Int,
    offset: Int
): Flow<List<TodoEntity>>
```

### Observe a filtered page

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
fun observePendingPage(
    limit: Int,
    offset: Int
): Flow<List<TodoEntity>>
```

### Observe the currently selected page

The application can use Kotlin Flow operators to switch between observable pages.

```kotlin
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest

@OptIn(ExperimentalCoroutinesApi::class)
fun observeSelectedPage(
    dao: TodoDao,
    pageIndex: MutableStateFlow<Int>,
    pageSize: Int
): Flow<List<TodoEntity>> {
    return pageIndex.flatMapLatest { index ->
        dao.observePage(
            pageSize,
            calculateOffset(index, pageSize)
        )
    }
}
```

Usage:

```kotlin
val pageIndex = MutableStateFlow(0)

val todos = observeSelectedPage(
    dao = dao,
    pageIndex = pageIndex,
    pageSize = 20
)
```

Change the selected page:

```kotlin
pageIndex.value = 2
```

The application switches to observing the third page.

### Observable query behavior

Room controls query invalidation and execution.

An observable page represents the current result of a query with a particular limit, offset, and sorting configuration.

When the underlying database changes, records may enter or leave the observed page.

Flow emissions should not be interpreted as a per-write database event log.

RoomKit does not introduce a separate observation mechanism.

---

## 17. Practical recipes

### Display pending tasks by priority

```kotlin
@SelectWhere(
    property = "completed",
    value = "false",
    sort = [
        SortCondition("priority", true),
        SortCondition("id")
    ]
)
fun observePendingByPriority(): Flow<List<TodoEntity>>
```

### Display recently completed tasks

```kotlin
@SelectWhere(
    property = "completedAt",
    operator = WhereOperator.IS_NOT_NULL,
    sort = [
        SortCondition("completedAt", true),
        SortCondition("id", true)
    ],
    limit = 10
)
fun observeRecentlyCompleted(): Flow<List<TodoEntity>>
```

### Display the next task

```kotlin
@SelectOne(
    property = "completed",
    value = "false",
    sort = [
        SortCondition("priority", true),
        SortCondition("id")
    ]
)
fun observeNextTask(): Flow<TodoEntity?>
```

### Display a paginated task list

```kotlin
@SelectAll(
    sort = [
        SortCondition("priority", true),
        SortCondition("id")
    ],
    paginated = true
)
suspend fun getTodoPage(
    limit: Int,
    offset: Int
): List<TodoEntity>
```

### Display paginated search results

```kotlin
@SelectWhere(
    property = "title",
    operator = WhereOperator.LIKE,
    sort = [
        SortCondition("title"),
        SortCondition("id")
    ],
    paginated = true
)
suspend fun searchTodos(
    pattern: String,
    limit: Int,
    offset: Int
): List<TodoEntity>
```

### Retrieve a batch of records for processing

```kotlin
@SelectAll(
    orderBy = "id",
    limit = 100
)
suspend fun getBatch(): List<TodoEntity>
```

This can be useful when an operation should process a limited number of records at a time.

The method does not automatically track which records have already been processed. The application must manage processing state or use additional filtering conditions.

### Retrieve records after a known identifier

Offset-based pagination is not always necessary.

For an entity with an ordered `Long` primary key, a comparison condition can be used to retrieve records after a known identifier.

```kotlin
@SelectWhere(
    property = "id",
    operator = WhereOperator.GREATER_THAN,
    orderBy = "id",
    limit = 20
)
suspend fun getAfterId(
    lastId: Long
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE id > :lastId
ORDER BY id ASC
LIMIT 20
```

Usage:

```kotlin
val nextPage = dao.getAfterId(lastSeenId)
```

This is a simple form of keyset pagination.

It can avoid increasingly large offsets when traversing records in primary-key order.

More complex cursor-based pagination involving multiple sorting properties may require native Room queries.

---

## 18. Performance considerations

RoomKit generates standard SQL queries that are executed by Room and SQLite.

Query performance depends on database structure, indexes, filtering conditions, sorting properties, result size, and SQLite's query planner.

### Use appropriate indexes

Frequently filtered or sorted properties may benefit from database indexes.

For example:

```kotlin
@Entity(
    indices = [
        Index(value = ["completed", "priority", "id"])
    ]
)
data class TodoEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val completed: Boolean = false,
    val priority: Int = 0,
    val completedAt: Long? = null
)
```

Choose indexes according to actual query patterns.

An index that benefits one query may not benefit another query, especially when filtering and sorting directions differ.

RoomKit does not automatically create database indexes.

### Avoid unnecessarily large result sets

Use limits or pagination when only a subset of records is needed.

```kotlin
@SelectAll(
    orderBy = "id",
    limit = 20
)
suspend fun getFirstTwenty(): List<TodoEntity>
```

This avoids returning every record when the application only requires the first twenty.

### Avoid unnecessarily large offsets

Large offsets may require SQLite to traverse many matching records before returning the requested page.

For sequential navigation through large datasets, consider keyset pagination where appropriate.

```kotlin
@SelectWhere(
    property = "id",
    operator = WhereOperator.GREATER_THAN,
    orderBy = "id",
    limit = 20
)
suspend fun getAfterId(
    lastId: Long
): List<TodoEntity>
```

Actual performance depends on the available indexes and query execution plan.

### Use native Room queries for specialized requirements

RoomKit is designed to simplify common sorting and pagination operations.

Continue using native Room `@Query` when the application requires:

- Sorting by SQL expressions.
- Sorting by calculated values.
- Custom collations.
- Explicit NULL ordering.
- Sorting by aggregated results.
- Sorting across joined tables.
- Complex cursor-based pagination.
- Window functions.
- Other specialized SQL operations.

---

## 19. Android Paging integration

RoomKit's pagination support generates ordinary Room queries using SQL LIMIT and OFFSET.

It does not provide a separate pagination framework.

The `paginated` parameter does not automatically generate a PagingSource, Pager, or PagingData.

For example:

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

This method retrieves a page of records, but the application remains responsible for:

- Loading subsequent pages.
- Managing loading and error states.
- Refreshing results.
- Tracking the current page.
- Detecting the end of the result set.
- Handling database changes between page requests.

Applications using Android Paging can implement their own integration or use native Room queries with the appropriate PagingSource support.

RoomKit does not replace Android Paging.

---

## 20. Common mistakes

### Using a SQL column name instead of a Kotlin property name

Consider the following property:

```kotlin
@ColumnInfo(name = "completed_at")
val completedAt: Long?
```

Incorrect:

```kotlin
@SelectAll(orderBy = "completed_at")
suspend fun getSorted(): List<TodoEntity>
```

Correct:

```kotlin
@SelectAll(orderBy = "completedAt")
suspend fun getSorted(): List<TodoEntity>
```

RoomKit resolves the corresponding SQL column name automatically.

### Using an unknown sorting property

Incorrect:

```kotlin
@SelectAll(orderBy = "unknownProperty")
suspend fun getSorted(): List<TodoEntity>
```

Correct:

```kotlin
@SelectAll(orderBy = "title")
suspend fun getSorted(): List<TodoEntity>
```

Sorting properties must exist on the target entity and be persisted.

### Using descending without a sorting property

Incorrect:

```kotlin
@SelectAll(descending = true)
suspend fun getSorted(): List<TodoEntity>
```

Correct:

```kotlin
@SelectAll(
    orderBy = "id",
    descending = true
)
suspend fun getSorted(): List<TodoEntity>
```

A sorting direction requires a corresponding sorting property.

### Combining single-property and multiple-property sorting

Incorrect:

```kotlin
@SelectAll(
    orderBy = "title",
    sort = [
        SortCondition("priority")
    ]
)
suspend fun getSorted(): List<TodoEntity>
```

Correct:

```kotlin
@SelectAll(
    sort = [
        SortCondition("title"),
        SortCondition("priority")
    ]
)
suspend fun getSorted(): List<TodoEntity>
```

Use either `orderBy` or `sort`, not both.

### Using annotation-level descending with multiple sorting properties

Incorrect:

```kotlin
@SelectAll(
    descending = true,
    sort = [
        SortCondition("priority"),
        SortCondition("id")
    ]
)
suspend fun getSorted(): List<TodoEntity>
```

Correct:

```kotlin
@SelectAll(
    sort = [
        SortCondition("priority", true),
        SortCondition("id", true)
    ]
)
suspend fun getSorted(): List<TodoEntity>
```

When using `sort`, specify the sorting direction separately for each condition.

### Declaring duplicate sorting properties

Incorrect:

```kotlin
@SelectAll(
    sort = [
        SortCondition("priority"),
        SortCondition("priority", true)
    ]
)
suspend fun getSorted(): List<TodoEntity>
```

Correct:

```kotlin
@SelectAll(
    sort = [
        SortCondition("priority", true),
        SortCondition("id")
    ]
)
suspend fun getSorted(): List<TodoEntity>
```

Duplicate sorting columns are not supported.

### Using an invalid static limit

Incorrect:

```kotlin
@SelectAll(limit = -5)
suspend fun getItems(): List<TodoEntity>
```

Correct:

```kotlin
@SelectAll(limit = 5)
suspend fun getItems(): List<TodoEntity>
```

Static limits must be `-1`, zero, or a positive integer.

### Using a negative static offset

Incorrect:

```kotlin
@SelectAll(
    orderBy = "id",
    limit = 20,
    offset = -10
)
suspend fun getItems(): List<TodoEntity>
```

Correct:

```kotlin
@SelectAll(
    orderBy = "id",
    limit = 20,
    offset = 10
)
suspend fun getItems(): List<TodoEntity>
```

Static offsets must be non-negative.

### Using an offset without a limit

Incorrect:

```kotlin
@SelectAll(
    orderBy = "id",
    offset = 20
)
suspend fun getItems(): List<TodoEntity>
```

Correct:

```kotlin
@SelectAll(
    orderBy = "id",
    limit = 20,
    offset = 20
)
suspend fun getItems(): List<TodoEntity>
```

A positive static offset requires a static limit.

### Using a positive offset without sorting

Incorrect:

```kotlin
@SelectAll(
    limit = 20,
    offset = 20
)
suspend fun getItems(): List<TodoEntity>
```

Correct:

```kotlin
@SelectAll(
    orderBy = "id",
    limit = 20,
    offset = 20
)
suspend fun getItems(): List<TodoEntity>
```

A positive static offset requires explicit sorting.

### Enabling dynamic pagination without sorting

Incorrect:

```kotlin
@SelectAll(paginated = true)
suspend fun getPage(
    limit: Int,
    offset: Int
): List<TodoEntity>
```

Correct:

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

Dynamic pagination requires explicit sorting.

### Combining static limits with dynamic pagination

Incorrect:

```kotlin
@SelectAll(
    orderBy = "id",
    limit = 20,
    paginated = true
)
suspend fun getPage(
    limit: Int,
    offset: Int
): List<TodoEntity>
```

Correct:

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

Dynamic pagination obtains its limit from a method parameter.

### Combining static offsets with dynamic pagination

Incorrect:

```kotlin
@SelectAll(
    orderBy = "id",
    offset = 20,
    paginated = true
)
suspend fun getPage(
    limit: Int,
    offset: Int
): List<TodoEntity>
```

Correct:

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

Dynamic pagination obtains its offset from a method parameter.

### Omitting pagination parameters

Incorrect:

```kotlin
@SelectAll(
    orderBy = "id",
    paginated = true
)
suspend fun getPage(
    limit: Int
): List<TodoEntity>
```

Correct:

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

Dynamic pagination requires both parameters.

### Using incorrect pagination parameter types

Incorrect:

```kotlin
@SelectAll(
    orderBy = "id",
    paginated = true
)
suspend fun getPage(
    limit: Long,
    offset: Long
): List<TodoEntity>
```

Correct:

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

Both pagination parameters must use the `Int` type.

### Using nullable pagination parameters

Incorrect:

```kotlin
@SelectAll(
    orderBy = "id",
    paginated = true
)
suspend fun getPage(
    limit: Int?,
    offset: Int?
): List<TodoEntity>
```

Correct:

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

Pagination parameters must be non-null.

### Declaring pagination parameters before filtering parameters

Incorrect:

```kotlin
@SelectWhere(
    property = "completed",
    orderBy = "id",
    paginated = true
)
suspend fun getPage(
    limit: Int,
    offset: Int,
    completed: Boolean
): List<TodoEntity>
```

Correct:

```kotlin
@SelectWhere(
    property = "completed",
    orderBy = "id",
    paginated = true
)
suspend fun getPage(
    completed: Boolean,
    limit: Int,
    offset: Int
): List<TodoEntity>
```

Pagination parameters must appear after all dynamic filtering parameters.

### Reversing pagination parameter positions

Incorrect for the intended parameter meanings:

```kotlin
@SelectAll(
    orderBy = "id",
    paginated = true
)
suspend fun getPage(
    offset: Int,
    limit: Int
): List<TodoEntity>
```

Correct:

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

RoomKit binds pagination parameters by position rather than by name.

Because both parameters have the same type, reversing their intended meanings may not produce a compilation error but can produce incorrect results.

### Treating the offset as a page number

Incorrect when requesting the third page with twenty records per page:

```kotlin
val todos = dao.getPage(20, 3)
```

Correct:

```kotlin
val todos = dao.getPage(20, 40)
```

The offset represents the number of records to skip.

### Assuming sorting by a non-unique property is deterministic

Potentially unstable ordering:

```kotlin
@SelectAll(
    orderBy = "priority",
    paginated = true
)
suspend fun getPage(
    limit: Int,
    offset: Int
): List<TodoEntity>
```

Recommended:

```kotlin
@SelectAll(
    sort = [
        SortCondition("priority"),
        SortCondition("id")
    ],
    paginated = true
)
suspend fun getPage(
    limit: Int,
    offset: Int
): List<TodoEntity>
```

Use a unique tie-breaker to make ordering deterministic for an unchanged database state.

---

## 21. Choosing the right approach

| Requirement | Recommended approach |
|---|---|
| Sort by one property | `orderBy` |
| Sort one property in descending order | `orderBy` with `descending = true` |
| Sort by multiple properties | `sort` |
| Retrieve a fixed number of records | Static `limit` |
| Retrieve a fixed page | Static `limit` and `offset` |
| Retrieve different pages at runtime | `paginated = true` |
| Paginate filtered records | `@SelectWhere` with dynamic pagination |
| Observe a sorted collection | Sorting with `Flow<List<Entity>>` |
| Observe a page | Dynamic pagination with `Flow<List<Entity>>` |
| Retrieve the first or highest-ranked record | `@SelectOne` with sorting |
| Determine the total number of pages | `@Count` with matching conditions |
| Ensure deterministic ordering | Add a unique sorting tie-breaker |
| Traverse records after a known key | `@SelectWhere` with a comparison condition and limit |
| Sort by complex SQL expressions | Native Room `@Query` |
| Use PagingSource or PagingData | Android Paging integration |

## 22. General rules

- Use persisted Kotlin property names rather than SQL column names.
- Use either single-property or multiple-property sorting.
- Do not combine `orderBy` with `sort`.
- Specify individual sorting directions through `SortCondition` when using multiple sorting properties.
- Do not declare duplicate sorting columns.
- Do not rely on implicit database ordering.
- Use a unique tie-breaker when deterministic ordering is required.
- Static limits must be `-1`, zero, or positive.
- Static offsets must be non-negative.
- Positive static offsets require a static limit and explicit sorting.
- Dynamic pagination requires explicit sorting.
- Dynamic pagination cannot be combined with non-default static limits or offsets.
- Dynamic pagination requires two final non-null `Int` parameters.
- The limit parameter must precede the offset parameter.
- Place pagination parameters after all dynamic filtering parameters.
- Validate dynamic pagination values at the application boundary.
- Remember that offsets represent record counts, not page numbers.
- Keep filtering conditions consistent between count and pagination queries.
- Remember that `@SelectOne` automatically limits its result to one record.
- Account for database changes between separate page requests.
- Use appropriate indexes based on actual query patterns.
- Continue using native Room queries for unsupported sorting and pagination requirements.

The equivalent SQL statements in this guide illustrate query behavior. Generated SQL may differ in identifier quoting, formatting, and parentheses without changing its meaning.

## Related documentation

| Documentation | Description |
|---|---|
| [Tutorial](tutorial.md) | Getting Started with RoomKit. |
| [Installation](installation.md) | Room and RoomKit Installation. |
| [Integration](integration.md) | Integrate RoomKit into real-world applications. |
| [Queries](query.md) | Explore all selection annotations. |
| [Conditions](conditions.md) | Use comparison operators, constants, AND, and OR conditions. |
| [Count and Exists](count-and-exists.md) | Explore scalar and observable queries. |
| [Deletions](delete.md) | Explore supported deletion operations. |
| [Limitations](limitations.md) | Understand supported and unsupported capabilities. |
| [API Reference](api-reference.md) | Explore public annotation declarations. |
| [AI Integration](ai-integration.md) | Use RoomKit with AI coding assistants. |

RoomKit simplifies common database operations without replacing Room or restricting access to its capabilities.

**Write the intent. Let RoomKit generate the SQL.**