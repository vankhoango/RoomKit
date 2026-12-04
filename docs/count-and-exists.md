# Count and Exists

[README](../README.md)

RoomKit provides two annotations for retrieving scalar results without manually writing SQL queries:

- `@Count` — Returns the number of records matching a query.
- `@Exists` — Determines whether at least one record matches a query.

Both annotations support unfiltered queries, dynamic predicates, constant predicates, comparison operators, AND and OR conditions, and observable results through Kotlin Flow.

Queries are generated at compile time and executed by Room.

## 1. Available annotations

| Annotation | Description |
|---|---|
| `@Count` | Counts all records or records matching specified conditions. |
| `@Exists` | Checks whether any records match specified conditions. |

Unlike selection annotations, `@Count` and `@Exists` require an explicit entity because their scalar return types cannot identify the target database table.

All examples in this guide use `TodoEntity` from the README.

Declare the following methods inside an interface annotated with `@RoomKitDao`.

```kotlin
import net.khoango.roomkit.*
import kotlinx.coroutines.flow.Flow
```

## 2. Return types

Both annotations support one-shot and observable queries.

| Annotation | One-shot (`suspend`) | Observable | No matching records |
|---|---|---|---|
| `@Count` | `Long` | `Flow<Long>` | `0L` |
| `@Exists` | `Boolean` | `Flow<Boolean>` | `false` |

One-shot queries execute when called and return the current result.

Observable queries return a Flow that emits updated results when Room detects relevant database changes.

Neither annotation requires a nullable return type.

---

## 3. @Count

Counts records in an entity, optionally applying filtering conditions.

Use `@Count` when you need the total number of records, the number of matching records, statistics, counters, or information for pagination.

### Count all records

```kotlin
@Count(TodoEntity::class)
suspend fun countAll(): Long
```

Equivalent SQL:

```sql
SELECT COUNT(*) FROM TodoEntity
```

Usage:

```kotlin
val total = dao.countAll()
```

If the table contains no records, the method returns `0L`.

### Observe the total count

```kotlin
@Count(TodoEntity::class)
fun observeCount(): Flow<Long>
```

Usage:

```kotlin
dao.observeCount().collect { count ->
    // Update the displayed count
}
```

The observable query emits the current count and updated results when Room detects relevant changes to the table.

This is useful for displaying counters, dashboard statistics, and other reactive UI components.

### Count records matching a property

```kotlin
@Count(
    entity = TodoEntity::class,
    property = "completed"
)
suspend fun countByStatus(
    completed: Boolean
): Long
```

Equivalent SQL:

```sql
SELECT COUNT(*) FROM TodoEntity
WHERE completed = :completed
```

Usage:

```kotlin
val completed = dao.countByStatus(true)
val pending = dao.countByStatus(false)
```

The default comparison operator is `EQUAL`.

### Observe the count of matching records

```kotlin
@Count(
    entity = TodoEntity::class,
    property = "completed"
)
fun observeCountByStatus(
    completed: Boolean
): Flow<Long>
```

Usage:

```kotlin
dao.observeCountByStatus(false).collect { count ->
    // Update the pending task count
}
```

### Count records using a constant predicate

```kotlin
@Count(
    entity = TodoEntity::class,
    property = "completed",
    value = "true"
)
suspend fun countCompleted(): Long
```

Equivalent SQL:

```sql
SELECT COUNT(*) FROM TodoEntity
WHERE completed = 1
```

Usage:

```kotlin
val completed = dao.countCompleted()
```

The filtering value is defined directly in the annotation, so no method parameter is required.

### Count pending records

```kotlin
@Count(
    entity = TodoEntity::class,
    property = "completed",
    value = "false"
)
suspend fun countPending(): Long
```

Equivalent SQL:

```sql
SELECT COUNT(*) FROM TodoEntity
WHERE completed = 0
```

Usage:

```kotlin
val pending = dao.countPending()
```

### Observe counts using constant predicates

```kotlin
@Count(
    entity = TodoEntity::class,
    property = "completed",
    value = "true"
)
fun observeCompletedCount(): Flow<Long>

@Count(
    entity = TodoEntity::class,
    property = "completed",
    value = "false"
)
fun observePendingCount(): Flow<Long>
```

Usage:

```kotlin
dao.observePendingCount().collect { count ->
    // Display the number of pending tasks
}
```

Constant predicates support both one-shot and observable queries.

### Count records using comparison operators

```kotlin
@Count(
    entity = TodoEntity::class,
    property = "priority",
    operator = WhereOperator.GREATER_THAN_OR_EQUAL
)
suspend fun countByMinimumPriority(
    minPriority: Int
): Long
```

Equivalent SQL:

```sql
SELECT COUNT(*) FROM TodoEntity
WHERE priority >= :minPriority
```

Usage:

```kotlin
val highPriorityCount = dao.countByMinimumPriority(3)
```

Counts records whose priority is greater than or equal to `3`.

### Count records matching a search pattern

```kotlin
@Count(
    entity = TodoEntity::class,
    property = "title",
    operator = WhereOperator.LIKE
)
suspend fun countMatchingTitles(
    pattern: String
): Long
```

Equivalent SQL:

```sql
SELECT COUNT(*) FROM TodoEntity
WHERE title LIKE :pattern
```

Usage:

```kotlin
val count = dao.countMatchingTitles("%shopping%")
```

Supply wildcard characters explicitly when using `LIKE`.

### Count records using IN

```kotlin
@Count(
    entity = TodoEntity::class,
    property = "priority",
    operator = WhereOperator.IN
)
suspend fun countByPriorities(
    priorities: List<Int>
): Long
```

Equivalent SQL:

```sql
SELECT COUNT(*) FROM TodoEntity
WHERE priority IN (:priorities)
```

Usage:

```kotlin
val count = dao.countByPriorities(listOf(1, 2, 3))
```

An empty collection matches no records and returns `0L` when this is the only condition.

### Count records using NOT_IN

```kotlin
@Count(
    entity = TodoEntity::class,
    property = "priority",
    operator = WhereOperator.NOT_IN
)
suspend fun countExcludingPriorities(
    priorities: Set<Int>
): Long
```

Equivalent SQL:

```sql
SELECT COUNT(*) FROM TodoEntity
WHERE priority NOT IN (:priorities)
```

Usage:

```kotlin
val count = dao.countExcludingPriorities(setOf(1, 2))
```

An empty collection matches every record for this predicate. Other filtering conditions still apply.

### Count records containing NULL values

```kotlin
@Count(
    entity = TodoEntity::class,
    property = "completedAt",
    operator = WhereOperator.IS_NULL
)
suspend fun countWithoutCompletionDate(): Long
```

Equivalent SQL:

```sql
SELECT COUNT(*) FROM TodoEntity
WHERE completedAt IS NULL
```

Usage:

```kotlin
val count = dao.countWithoutCompletionDate()
```

Null-check operators do not require method parameters.

### Count records containing non-NULL values

```kotlin
@Count(
    entity = TodoEntity::class,
    property = "completedAt",
    operator = WhereOperator.IS_NOT_NULL
)
suspend fun countWithCompletionDate(): Long
```

Equivalent SQL:

```sql
SELECT COUNT(*) FROM TodoEntity
WHERE completedAt IS NOT NULL
```

Usage:

```kotlin
val count = dao.countWithCompletionDate()
```

### Count records using AND conditions

```kotlin
@Count(
    entity = TodoEntity::class,
    property = "completed",
    and = [
        WhereCondition(
            property = "priority",
            operator = WhereOperator.GREATER_THAN
        )
    ]
)
suspend fun countByStatusAndPriority(
    completed: Boolean,
    minPriority: Int
): Long
```

Equivalent SQL:

```sql
SELECT COUNT(*) FROM TodoEntity
WHERE completed = :completed
AND priority > :minPriority
```

Usage:

```kotlin
val count = dao.countByStatusAndPriority(false, 3)
```

Both conditions must be satisfied.

### Count records using OR conditions

```kotlin
@Count(
    entity = TodoEntity::class,
    property = "priority",
    or = [
        WhereCondition(property = "priority")
    ]
)
suspend fun countByEitherPriority(
    firstPriority: Int,
    secondPriority: Int
): Long
```

Equivalent SQL:

```sql
SELECT COUNT(*) FROM TodoEntity
WHERE priority = :firstPriority
OR priority = :secondPriority
```

Usage:

```kotlin
val count = dao.countByEitherPriority(1, 5)
```

Records satisfying either condition are counted.

A record satisfying both conditions is still counted only once.

### Combine dynamic and constant predicates

```kotlin
@Count(
    entity = TodoEntity::class,
    property = "completed",
    value = "false",
    and = [
        WhereCondition(
            property = "priority",
            operator = WhereOperator.GREATER_THAN_OR_EQUAL
        )
    ]
)
suspend fun countUrgentPending(
    minPriority: Int
): Long
```

Equivalent SQL:

```sql
SELECT COUNT(*) FROM TodoEntity
WHERE completed = 0
AND priority >= :minPriority
```

Usage:

```kotlin
val count = dao.countUrgentPending(4)
```

Only the dynamic priority condition requires a method parameter.

### Combine AND and OR conditions

```kotlin
@Count(
    entity = TodoEntity::class,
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
    ]
)
suspend fun countUrgentOrMatching(
    minPriority: Int,
    pattern: String
): Long
```

Equivalent SQL:

```sql
SELECT COUNT(*) FROM TodoEntity
WHERE (
    (completed = 0 AND priority > :minPriority)
    OR title LIKE :pattern
)
```

Usage:

```kotlin
val count = dao.countUrgentOrMatching(
    3,
    "%shopping%"
)
```

Counts records satisfying either the primary AND group or the alternative OR condition.

### Parameters

| Parameter | Default | Description |
|---|---|---|
| `entity` | Required | Room entity representing the target table. |
| `property` | `""` | Property used for the primary filtering condition. |
| `operator` | `WhereOperator.EQUAL` | Comparison operator. |
| `and` | `[]` | Additional AND conditions. |
| `or` | `[]` | Additional OR conditions. |
| `value` | Omitted | Optional constant filtering value. |

### Rules

- The target entity must be specified explicitly.
- The return type must be `Long` or `Flow<Long>`.
- Returns `0L` when no records match.
- Filtering conditions are optional.
- Without a primary filtering property, additional conditions and filtering parameters must be omitted.
- Constant predicates and null-check operators do not consume method parameters.
- Sorting, limits, and pagination are not supported.
- Counts matching records rather than distinct property values.

For distinct counts, grouped counts, sums, averages, and other aggregate operations, use native Room queries.

---

## 4. @Exists

Determines whether at least one record exists in an entity, optionally applying filtering conditions.

Use `@Exists` when you only need to determine whether a record or matching group of records exists, without retrieving the records or calculating their total count.

### Check whether a table contains records

```kotlin
@Exists(TodoEntity::class)
suspend fun hasItems(): Boolean
```

Equivalent SQL:

```sql
SELECT EXISTS(
    SELECT 1 FROM TodoEntity
)
```

Usage:

```kotlin
val hasItems = dao.hasItems()
```

Returns:

- `true` when the table contains at least one record.
- `false` when the table is empty.

### Observe whether a table contains records

```kotlin
@Exists(TodoEntity::class)
fun observeHasItems(): Flow<Boolean>
```

Usage:

```kotlin
dao.observeHasItems().collect { hasItems ->
    // Update the empty state
}
```

This is useful for displaying empty states, enabling UI actions, and observing whether data is available.

### Check whether a primary key exists

```kotlin
@Exists(
    entity = TodoEntity::class,
    property = "id"
)
suspend fun existsById(
    id: Long
): Boolean
```

Equivalent SQL:

```sql
SELECT EXISTS(
    SELECT 1 FROM TodoEntity
    WHERE id = :id
)
```

Usage:

```kotlin
val exists = dao.existsById(42L)
```

Use this approach when you only need to know whether a record exists and do not need the record itself.

### Observe whether a primary key exists

```kotlin
@Exists(
    entity = TodoEntity::class,
    property = "id"
)
fun observeExistsById(
    id: Long
): Flow<Boolean>
```

Usage:

```kotlin
dao.observeExistsById(42L).collect { exists ->
    // React to the record's existence
}
```

The observable query reflects whether a matching record currently exists.

### Check whether a property value exists

```kotlin
@Exists(
    entity = TodoEntity::class,
    property = "title"
)
suspend fun existsByTitle(
    title: String
): Boolean
```

Equivalent SQL:

```sql
SELECT EXISTS(
    SELECT 1 FROM TodoEntity
    WHERE title = :title
)
```

Usage:

```kotlin
val exists = dao.existsByTitle("Buy groceries")
```

This can be used to check whether a record with a particular property value already exists.

An existence check alone does not enforce uniqueness. Use appropriate database constraints when uniqueness must be guaranteed.

### Check whether matching records exist

```kotlin
@Exists(
    entity = TodoEntity::class,
    property = "completed"
)
suspend fun existsByStatus(
    completed: Boolean
): Boolean
```

Equivalent SQL:

```sql
SELECT EXISTS(
    SELECT 1 FROM TodoEntity
    WHERE completed = :completed
)
```

Usage:

```kotlin
val hasCompleted = dao.existsByStatus(true)
val hasPending = dao.existsByStatus(false)
```

### Check existence using a constant predicate

```kotlin
@Exists(
    entity = TodoEntity::class,
    property = "completed",
    value = "true"
)
suspend fun hasCompleted(): Boolean
```

Equivalent SQL:

```sql
SELECT EXISTS(
    SELECT 1 FROM TodoEntity
    WHERE completed = 1
)
```

Usage:

```kotlin
val hasCompleted = dao.hasCompleted()
```

No method parameter is required.

### Check whether pending records exist

```kotlin
@Exists(
    entity = TodoEntity::class,
    property = "completed",
    value = "false"
)
suspend fun hasPending(): Boolean
```

Equivalent SQL:

```sql
SELECT EXISTS(
    SELECT 1 FROM TodoEntity
    WHERE completed = 0
)
```

Usage:

```kotlin
val hasPending = dao.hasPending()
```

### Observe existence using constant predicates

```kotlin
@Exists(
    entity = TodoEntity::class,
    property = "completed",
    value = "true"
)
fun observeHasCompleted(): Flow<Boolean>

@Exists(
    entity = TodoEntity::class,
    property = "completed",
    value = "false"
)
fun observeHasPending(): Flow<Boolean>
```

Usage:

```kotlin
dao.observeHasPending().collect { hasPending ->
    // Enable or disable pending task actions
}
```

### Check existence using comparison operators

```kotlin
@Exists(
    entity = TodoEntity::class,
    property = "priority",
    operator = WhereOperator.GREATER_THAN_OR_EQUAL
)
suspend fun hasHighPriority(
    minPriority: Int
): Boolean
```

Equivalent SQL:

```sql
SELECT EXISTS(
    SELECT 1 FROM TodoEntity
    WHERE priority >= :minPriority
)
```

Usage:

```kotlin
val hasUrgentTasks = dao.hasHighPriority(4)
```

Returns `true` if at least one record has a priority of `4` or higher.

### Check existence using LIKE

```kotlin
@Exists(
    entity = TodoEntity::class,
    property = "title",
    operator = WhereOperator.LIKE
)
suspend fun hasMatchingTitle(
    pattern: String
): Boolean
```

Equivalent SQL:

```sql
SELECT EXISTS(
    SELECT 1 FROM TodoEntity
    WHERE title LIKE :pattern
)
```

Usage:

```kotlin
val exists = dao.hasMatchingTitle("%shopping%")
```

### Check existence using IN

```kotlin
@Exists(
    entity = TodoEntity::class,
    property = "id",
    operator = WhereOperator.IN
)
suspend fun existsAnyByIds(
    ids: List<Long>
): Boolean
```

Equivalent SQL:

```sql
SELECT EXISTS(
    SELECT 1 FROM TodoEntity
    WHERE id IN (:ids)
)
```

Usage:

```kotlin
val exists = dao.existsAnyByIds(listOf(1L, 2L, 3L))
```

Returns `true` if at least one supplied identifier matches an existing record.

This does not verify that every supplied identifier exists.

An empty collection returns `false` when this is the only condition.

### Check existence using NOT_IN

```kotlin
@Exists(
    entity = TodoEntity::class,
    property = "priority",
    operator = WhereOperator.NOT_IN
)
suspend fun hasOtherPriorities(
    priorities: Set<Int>
): Boolean
```

Equivalent SQL:

```sql
SELECT EXISTS(
    SELECT 1 FROM TodoEntity
    WHERE priority NOT IN (:priorities)
)
```

Usage:

```kotlin
val exists = dao.hasOtherPriorities(setOf(1, 2))
```

Returns `true` if at least one record satisfies the exclusion condition.

When the collection is empty and no other conditions are present, the query checks whether the table contains any records.

### Check existence of NULL values

```kotlin
@Exists(
    entity = TodoEntity::class,
    property = "completedAt",
    operator = WhereOperator.IS_NULL
)
suspend fun hasMissingCompletionDate(): Boolean
```

Equivalent SQL:

```sql
SELECT EXISTS(
    SELECT 1 FROM TodoEntity
    WHERE completedAt IS NULL
)
```

Usage:

```kotlin
val exists = dao.hasMissingCompletionDate()
```

### Check existence of non-NULL values

```kotlin
@Exists(
    entity = TodoEntity::class,
    property = "completedAt",
    operator = WhereOperator.IS_NOT_NULL
)
suspend fun hasCompletionDate(): Boolean
```

Equivalent SQL:

```sql
SELECT EXISTS(
    SELECT 1 FROM TodoEntity
    WHERE completedAt IS NOT NULL
)
```

Usage:

```kotlin
val exists = dao.hasCompletionDate()
```

### Check existence using AND conditions

```kotlin
@Exists(
    entity = TodoEntity::class,
    property = "completed",
    and = [
        WhereCondition(
            property = "priority",
            operator = WhereOperator.GREATER_THAN
        )
    ]
)
suspend fun existsByStatusAndPriority(
    completed: Boolean,
    minPriority: Int
): Boolean
```

Equivalent SQL:

```sql
SELECT EXISTS(
    SELECT 1 FROM TodoEntity
    WHERE completed = :completed
    AND priority > :minPriority
)
```

Usage:

```kotlin
val exists = dao.existsByStatusAndPriority(false, 3)
```

Returns `true` if at least one record satisfies both conditions.

### Check existence using OR conditions

```kotlin
@Exists(
    entity = TodoEntity::class,
    property = "title",
    or = [
        WhereCondition(property = "title")
    ]
)
suspend fun existsByEitherTitle(
    firstTitle: String,
    secondTitle: String
): Boolean
```

Equivalent SQL:

```sql
SELECT EXISTS(
    SELECT 1 FROM TodoEntity
    WHERE title = :firstTitle
    OR title = :secondTitle
)
```

Usage:

```kotlin
val exists = dao.existsByEitherTitle(
    "Buy groceries",
    "Read a book"
)
```

### Combine dynamic and constant predicates

```kotlin
@Exists(
    entity = TodoEntity::class,
    property = "completed",
    value = "false",
    and = [
        WhereCondition(
            property = "priority",
            operator = WhereOperator.GREATER_THAN_OR_EQUAL
        )
    ]
)
suspend fun hasUrgentPending(
    minPriority: Int
): Boolean
```

Equivalent SQL:

```sql
SELECT EXISTS(
    SELECT 1 FROM TodoEntity
    WHERE completed = 0
    AND priority >= :minPriority
)
```

Usage:

```kotlin
val hasUrgentTasks = dao.hasUrgentPending(4)
```

### Combine AND and OR conditions

```kotlin
@Exists(
    entity = TodoEntity::class,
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
    ]
)
suspend fun hasUrgentOrMatching(
    minPriority: Int,
    pattern: String
): Boolean
```

Equivalent SQL:

```sql
SELECT EXISTS(
    SELECT 1 FROM TodoEntity
    WHERE (
        (completed = 0 AND priority > :minPriority)
        OR title LIKE :pattern
    )
)
```

Usage:

```kotlin
val exists = dao.hasUrgentOrMatching(
    3,
    "%shopping%"
)
```

### Parameters

| Parameter | Default | Description |
|---|---|---|
| `entity` | Required | Room entity representing the target table. |
| `property` | `""` | Property used for the primary filtering condition. |
| `operator` | `WhereOperator.EQUAL` | Comparison operator. |
| `and` | `[]` | Additional AND conditions. |
| `or` | `[]` | Additional OR conditions. |
| `value` | Omitted | Optional constant filtering value. |

### Rules

- The target entity must be specified explicitly.
- The return type must be `Boolean` or `Flow<Boolean>`.
- Returns `true` when at least one record matches.
- Returns `false` when no records match.
- Filtering conditions are optional.
- Without a primary filtering property, additional conditions and filtering parameters must be omitted.
- Constant predicates and null-check operators do not consume method parameters.
- Sorting, limits, and pagination are not supported.
- Does not retrieve matching entities or calculate their total count.

---

## 5. Supported conditions

Both `@Count` and `@Exists` support the same filtering mechanism as `@SelectWhere`, `@SelectOne`, and `@DeleteWhere`.

| Operator | SQL equivalent | Dynamic parameter |
|---|---|---|
| `EQUAL` | `=` | Matching property type |
| `NOT_EQUAL` | `!=` | Matching property type |
| `GREATER_THAN` | `>` | Matching property type |
| `GREATER_THAN_OR_EQUAL` | `>=` | Matching property type |
| `LESS_THAN` | `<` | Matching property type |
| `LESS_THAN_OR_EQUAL` | `<=` | Matching property type |
| `LIKE` | `LIKE` | String pattern |
| `IN` | `IN` | Collection of matching values |
| `NOT_IN` | `NOT IN` | Collection of matching values |
| `IS_NULL` | `IS NULL` | None |
| `IS_NOT_NULL` | `IS NOT NULL` | None |

All supported constant predicate types and restrictions also apply.

See [Conditions](conditions.md) for the complete operator reference, constant predicates, null handling, collection rules, and logical grouping.

## 6. Parameter binding

Dynamic method parameters are bound in the following order:

1. Primary filtering condition.
2. Additional AND conditions, in declaration order.
3. Additional OR conditions, in declaration order.

Constant predicates and null-check operators are skipped because they do not require method parameters.

For example:

```kotlin
@Count(
    entity = TodoEntity::class,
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
    ]
)
suspend fun countMatching(
    minPriority: Int,
    pattern: String
): Long
```

The parameters are bound as follows:

| Condition | Method parameter |
|---|---|
| `completed = false` | None |
| `completedAt IS NULL` | None |
| `priority >` | `minPriority` |
| `title LIKE` | `pattern` |

Equivalent SQL:

```sql
SELECT COUNT(*) FROM TodoEntity
WHERE (
    (
        completed = 0
        AND completedAt IS NULL
        AND priority > :minPriority
    )
    OR title LIKE :pattern
)
```

The same binding rules apply to `@Exists`.

## 7. Count vs. Exists

Although both annotations retrieve scalar results, they serve different purposes.

| Feature | `@Count` | `@Exists` |
|---|---|---|
| Purpose | Determine how many records match. | Determine whether any records match. |
| Return type | `Long` | `Boolean` |
| No matching records | `0L` | `false` |
| SQL operation | `COUNT(*)` | `EXISTS` |
| Observable result | `Flow<Long>` | `Flow<Boolean>` |
| Dynamic predicates | Supported | Supported |
| Constant predicates | Supported | Supported |
| Combined conditions | Supported | Supported |

### Prefer Exists for existence checks

Avoid calculating a total count when you only need to know whether matching records exist.

Using Count:

```kotlin
@Count(
    entity = TodoEntity::class,
    property = "completed",
    value = "false"
)
suspend fun countPending(): Long
```

```kotlin
val hasPending = dao.countPending() > 0L
```

Using Exists:

```kotlin
@Exists(
    entity = TodoEntity::class,
    property = "completed",
    value = "false"
)
suspend fun hasPending(): Boolean
```

```kotlin
val hasPending = dao.hasPending()
```

The second approach expresses the intended operation directly.

SQL EXISTS can stop searching after finding a matching record, whereas COUNT determines the total number of matching records. Actual performance depends on the query, indexes, database contents, and SQLite's query planner.

### Prefer Count when the total matters

Use `@Count` when displaying statistics, calculating pagination information, or determining how many records satisfy a business rule.

```kotlin
val pendingCount = dao.countPending()
```

### Prefer selection annotations when records are needed

If you need the actual record, use an appropriate selection annotation.

```kotlin
@SelectById
suspend fun findById(id: Long): TodoEntity?
```

```kotlin
val todo = dao.findById(42L)
```

There is no need to execute a separate existence query before retrieving a record if the nullable selection result already provides the required information.

---

## 8. Practical usage

### Dashboard statistics

```kotlin
@Count(TodoEntity::class)
fun observeTotalCount(): Flow<Long>

@Count(
    entity = TodoEntity::class,
    property = "completed",
    value = "true"
)
fun observeCompletedCount(): Flow<Long>

@Count(
    entity = TodoEntity::class,
    property = "completed",
    value = "false"
)
fun observePendingCount(): Flow<Long>
```

These methods can be used to display reactive statistics for total, completed, and pending tasks.

### Combine observable counts

```kotlin
data class TodoStatistics(
    val total: Long,
    val completed: Long,
    val pending: Long
)
```

Combine the observable queries using Kotlin Flow:

```kotlin
import kotlinx.coroutines.flow.combine

val statistics = combine(
    dao.observeTotalCount(),
    dao.observeCompletedCount(),
    dao.observePendingCount()
) { total, completed, pending ->
    TodoStatistics(
        total = total,
        completed = completed,
        pending = pending
    )
}
```

Collect the combined result in the application:

```kotlin
statistics.collect { stats ->
    // Update dashboard statistics
}
```

These are independent observable queries. Their emissions are not guaranteed to represent the same database snapshot. Use an appropriate native Room query or transaction when atomic consistency is required.

### Display an empty state

```kotlin
@Exists(TodoEntity::class)
fun observeHasItems(): Flow<Boolean>
```

```kotlin
import kotlinx.coroutines.flow.map

val showEmptyState = dao.observeHasItems()
    .map { hasItems -> !hasItems }
```

The resulting Flow can be used to control whether an empty-state component is displayed.

### Calculate pagination information

Define a count query:

```kotlin
@Count(
    entity = TodoEntity::class,
    property = "completed",
    value = "false"
)
suspend fun countPending(): Long
```

Define a corresponding paginated selection query:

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

Usage:

```kotlin
val pageSize = 20
val total = dao.countPending()

val pageCount = total / pageSize +
    if (total % pageSize == 0L) 0L else 1L

val firstPage = dao.getPendingPage(pageSize, 0)
```

Keep the filtering conditions consistent between the count and selection queries.

The count represents all matching records, not just the records returned by a particular page.

See [Sorting and Pagination](sorting-and-pagination.md) for more information.

### Check whether an action is available

```kotlin
@Exists(
    entity = TodoEntity::class,
    property = "completed",
    value = "true"
)
fun observeCanClearCompleted(): Flow<Boolean>
```

Use the result to determine whether a Clear Completed action should be enabled.

### Check for existing records before insertion

```kotlin
@Exists(
    entity = TodoEntity::class,
    property = "title"
)
suspend fun existsByTitle(title: String): Boolean
```

```kotlin
if (dao.existsByTitle("Buy groceries")) {
    // Inform the user that a matching task exists
}
```

This is useful for application-level validation.

However, an existence check followed by an insertion does not guarantee uniqueness because another operation may insert a matching record between the two calls.

Use database uniqueness constraints when duplicate records must be prevented.

### Count records before deletion

```kotlin
@Count(
    entity = TodoEntity::class,
    property = "completed",
    value = "true"
)
suspend fun countCompleted(): Long

@DeleteWhere(
    entity = TodoEntity::class,
    property = "completed",
    value = "true"
)
suspend fun deleteCompleted(): Int
```

Usage:

```kotlin
val count = dao.countCompleted()

// Display the number of records in a confirmation dialog.
```

After confirmation:

```kotlin
val deleted = dao.deleteCompleted()
```

The deletion result reports the actual number of affected records.

The earlier count may differ from the deletion result if the database changes between the two operations.

Use an appropriate transaction when counting and deleting must operate on the same database state.

---

## 9. Common mistakes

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

The `entity` parameter must reference a Room entity, not a DAO, database, repository, or ViewModel.

The same requirement applies to `@Exists`.

### Using an incorrect Count return type

Incorrect:

```kotlin
@Count(TodoEntity::class)
suspend fun countAll(): Int
```

Correct:

```kotlin
@Count(TodoEntity::class)
suspend fun countAll(): Long
```

RoomKit requires `Long` for one-shot counts and `Flow<Long>` for observable counts.

### Using an incorrect Exists return type

Incorrect:

```kotlin
@Exists(TodoEntity::class)
suspend fun hasItems(): Int
```

Correct:

```kotlin
@Exists(TodoEntity::class)
suspend fun hasItems(): Boolean
```

RoomKit requires `Boolean` for one-shot existence checks and `Flow<Boolean>` for observable existence checks.

### Using nullable scalar return types

Incorrect:

```kotlin
@Count(TodoEntity::class)
suspend fun countAll(): Long?

@Exists(TodoEntity::class)
suspend fun hasItems(): Boolean?
```

Correct:

```kotlin
@Count(TodoEntity::class)
suspend fun countAll(): Long

@Exists(TodoEntity::class)
suspend fun hasItems(): Boolean
```

Empty results are represented by `0L` and `false`, not `null`.

### Declaring observable methods as suspend

Incorrect:

```kotlin
@Count(TodoEntity::class)
suspend fun observeCount(): Flow<Long>
```

Correct:

```kotlin
@Count(TodoEntity::class)
fun observeCount(): Flow<Long>
```

Observable methods must be non-suspend.

### Declaring one-shot methods without suspend

Incorrect:

```kotlin
@Exists(TodoEntity::class)
fun hasItems(): Boolean
```

Correct:

```kotlin
@Exists(TodoEntity::class)
suspend fun hasItems(): Boolean
```

One-shot scalar queries must use suspend methods.

### Providing a parameter for a constant predicate

Incorrect:

```kotlin
@Count(
    entity = TodoEntity::class,
    property = "completed",
    value = "true"
)
suspend fun countCompleted(completed: Boolean): Long
```

Correct:

```kotlin
@Count(
    entity = TodoEntity::class,
    property = "completed",
    value = "true"
)
suspend fun countCompleted(): Long
```

Constant predicates do not consume method parameters.

### Omitting a required dynamic parameter

Incorrect:

```kotlin
@Exists(
    entity = TodoEntity::class,
    property = "id"
)
suspend fun existsById(): Boolean
```

Correct:

```kotlin
@Exists(
    entity = TodoEntity::class,
    property = "id"
)
suspend fun existsById(id: Long): Boolean
```

Dynamic predicates require a corresponding method parameter.

### Declaring a parameter for an unfiltered query

Incorrect:

```kotlin
@Count(TodoEntity::class)
suspend fun countAll(completed: Boolean): Long
```

Correct:

```kotlin
@Count(TodoEntity::class)
suspend fun countAll(): Long
```

Without a filtering property, no filtering parameters are required.

### Declaring additional conditions without a primary property

Incorrect:

```kotlin
@Exists(
    entity = TodoEntity::class,
    and = [
        WhereCondition(property = "completed")
    ]
)
suspend fun hasCompleted(completed: Boolean): Boolean
```

Correct:

```kotlin
@Exists(
    entity = TodoEntity::class,
    property = "completed"
)
suspend fun hasCompleted(completed: Boolean): Boolean
```

Additional conditions require a primary filtering property.

---

## 10. Choosing the right annotation

| Requirement | Recommended annotation |
|---|---|
| Determine the total number of records | `@Count` |
| Count matching records | `@Count` with conditions |
| Observe a record count | `@Count` with `Flow<Long>` |
| Check whether a table contains records | `@Exists` |
| Check whether a primary key exists | `@Exists` with a primary-key condition |
| Check whether matching records exist | `@Exists` with conditions |
| Observe whether matching records exist | `@Exists` with `Flow<Boolean>` |
| Check whether any supplied IDs exist | `@Exists` with `IN` |
| Retrieve a matching record | `@SelectOne` or `@SelectById` |
| Retrieve multiple matching records | `@SelectWhere` |
| Count distinct values | Native Room `@Query` |
| Count records grouped by a property | Native Room `@Query` |
| Calculate sums or averages | Native Room `@Query` |

## 11. General rules

- Declare methods inside an interface annotated with `@RoomKitDao`.
- Methods must be abstract, non-generic, and non-extension methods.
- Always specify a valid Room entity using the `entity` parameter.
- Use `Long` or `Flow<Long>` for Count results.
- Use `Boolean` or `Flow<Boolean>` for Exists results.
- Use suspend methods for one-shot queries.
- Use non-suspend methods for observable queries.
- Do not use nullable scalar return types.
- Reference persisted Kotlin property names rather than SQL column names.
- Keep dynamic method parameters non-null and compatible with the corresponding property types.
- Bind dynamic parameters in primary, AND, then OR order.
- Do not declare parameters for constant predicates or null-check operators.
- Omit additional conditions and filtering parameters for unfiltered queries.
- Use `@Exists` when only existence matters.
- Use `@Count` when the total number of matching records matters.
- Continue using native Room queries for unsupported aggregate operations and complex SQL expressions.

The equivalent SQL statements in this guide illustrate query behavior. Generated SQL may differ in identifier quoting, formatting, and parentheses without changing its meaning.

## Related documentation

| Documentation | Description |
|---|---|
| [Tutorial](tutorial.md) | Getting Started with RoomKit. |
| [Installation](installation.md) | Room and RoomKit Installation. |
| [Integration](integration.md) | Integrate RoomKit into real-world applications. |
| [Queries](query.md) | Explore all selection annotations. |
| [Conditions](conditions.md) | Use comparison operators, constants, AND, and OR conditions. |
| [Deletions](delete.md) | Explore supported deletion operations. |
| [Sorting and Pagination](sorting-and-pagination.md) | Sort records and retrieve pages of data. |
| [Limitations](limitations.md) | Understand supported and unsupported capabilities. |
| [API Reference](api-reference.md) | Explore public annotation declarations. |
| [AI Integration](ai-integration.md) | Use RoomKit with AI coding assistants. |

RoomKit simplifies common database operations without replacing Room or restricting access to its capabilities.

**Write the intent. Let RoomKit generate the SQL.**