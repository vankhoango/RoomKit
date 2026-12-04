# Conditions

[README](../README.md)

RoomKit provides declarative filtering conditions that allow developers to express database query requirements without manually writing SQL.

Conditions support comparison operators, dynamic method parameters, constant values, null checks, collection-based filtering, and combinations of AND and OR expressions.

All conditions are translated into SQL at compile time and processed by Room.

## 1. Supported annotations

Filtering conditions are supported by the following annotations:

| Annotation | Purpose | Property required |
|---|---|---|
| `@SelectWhere` | Select multiple matching records. | Yes |
| `@SelectOne` | Select a single matching record. | No |
| `@Count` | Count matching records. | No |
| `@Exists` | Check whether matching records exist. | No |
| `@DeleteWhere` | Delete matching records. | Yes |

When `property` is omitted from `@SelectOne`, `@Count`, or `@Exists`, the query operates without filtering conditions. In this case, additional conditions and filtering parameters must also be omitted.

All five annotations share the same filtering mechanism.

## 2. Condition parameters

| Parameter | Default | Description |
|---|---|---|
| `property` | Annotation-dependent | Persisted Kotlin entity property used for filtering. |
| `operator` | `WhereOperator.EQUAL` | Comparison operator. |
| `value` | Omitted | Optional constant comparison value. |
| `and` | `[]` | Additional conditions combined using AND. |
| `or` | `[]` | Additional conditions combined using OR. |

Use Kotlin property names rather than SQL column names. RoomKit resolves the corresponding database column automatically.

For example, consider a property with a custom column name:

```kotlin
@ColumnInfo(name = "completed_at")
val completedAt: Long?
```

Reference the Kotlin property in RoomKit annotations:

```kotlin
@SelectWhere(
    property = "completedAt",
    operator = WhereOperator.IS_NULL
)
suspend fun findUnfinished(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed_at IS NULL
```

## 3. Comparison operators

RoomKit provides the following operators through `WhereOperator`.

| Operator | SQL equivalent | Required parameter |
|---|---|---|
| `EQUAL` | `=` | Matching property type |
| `NOT_EQUAL` | `!=` | Matching property type |
| `GREATER_THAN` | `>` | Matching property type |
| `GREATER_THAN_OR_EQUAL` | `>=` | Matching property type |
| `LESS_THAN` | `<` | Matching property type |
| `LESS_THAN_OR_EQUAL` | `<=` | Matching property type |
| `LIKE` | `LIKE` | `String` |
| `IN` | `IN` | Collection of matching values |
| `NOT_IN` | `NOT IN` | Collection of matching values |
| `IS_NULL` | `IS NULL` | None |
| `IS_NOT_NULL` | `IS NOT NULL` | None |

All examples below use `TodoEntity` from the README.

Declare the methods inside an interface annotated with `@RoomKitDao`.

```kotlin
import net.khoango.roomkit.*
import kotlinx.coroutines.flow.Flow
```

Invoke one-shot `suspend` methods from a coroutine.

---

## 4. Equality operators

### EQUAL

Selects records whose property equals the supplied value.

```kotlin
@SelectWhere(
    property = "completed",
    operator = WhereOperator.EQUAL
)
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

`EQUAL` is the default operator, so it can be omitted.

```kotlin
@SelectWhere(property = "completed")
suspend fun findByStatus(
    completed: Boolean
): List<TodoEntity>
```

Both declarations produce equivalent queries.

### NOT_EQUAL

Selects records whose property does not equal the supplied value.

```kotlin
@SelectWhere(
    property = "priority",
    operator = WhereOperator.NOT_EQUAL
)
suspend fun excludePriority(
    priority: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE priority != :priority
```

Usage:

```kotlin
val todos = dao.excludePriority(2)
```

This returns records whose priority is not equal to `2`.

---

## 5. Comparison operators

### GREATER_THAN

Selects records whose property is greater than the supplied value.

```kotlin
@SelectWhere(
    property = "priority",
    operator = WhereOperator.GREATER_THAN
)
suspend fun findAbovePriority(
    priority: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE priority > :priority
```

Usage:

```kotlin
val todos = dao.findAbovePriority(3)
```

Matches priorities greater than `3`, excluding `3`.

### GREATER_THAN_OR_EQUAL

Selects records whose property is greater than or equal to the supplied value.

```kotlin
@SelectWhere(
    property = "priority",
    operator = WhereOperator.GREATER_THAN_OR_EQUAL
)
suspend fun findAtLeastPriority(
    priority: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE priority >= :priority
```

Usage:

```kotlin
val todos = dao.findAtLeastPriority(3)
```

Matches priorities of `3` or higher.

### LESS_THAN

Selects records whose property is less than the supplied value.

```kotlin
@SelectWhere(
    property = "priority",
    operator = WhereOperator.LESS_THAN
)
suspend fun findBelowPriority(
    priority: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE priority < :priority
```

Usage:

```kotlin
val todos = dao.findBelowPriority(3)
```

Matches priorities lower than `3`, excluding `3`.

### LESS_THAN_OR_EQUAL

Selects records whose property is less than or equal to the supplied value.

```kotlin
@SelectWhere(
    property = "priority",
    operator = WhereOperator.LESS_THAN_OR_EQUAL
)
suspend fun findAtMostPriority(
    priority: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE priority <= :priority
```

Usage:

```kotlin
val todos = dao.findAtMostPriority(3)
```

Matches priorities of `3` or lower.

---

## 6. Pattern matching

### LIKE

Selects records whose string property matches a SQL pattern.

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
val todos = dao.searchByTitle("%shopping%")
```

RoomKit does not automatically add wildcard characters. The caller supplies the complete pattern.

### Supported wildcards

| Wildcard | Meaning |
|---|---|
| `%` | Zero or more characters. |
| `_` | Exactly one character. |

### Common search patterns

| Pattern | Description |
|---|---|
| `"shopping"` | Matches the complete pattern without wildcards. |
| `"shopping%"` | Starts with shopping. |
| `"%shopping"` | Ends with shopping. |
| `"%shopping%"` | Contains shopping. |
| `"Task_"` | Task followed by exactly one character. |

For example:

```kotlin
val startsWith = dao.searchByTitle("Buy%")
val endsWith = dao.searchByTitle("%groceries")
val contains = dao.searchByTitle("%shopping%")
```

### Observable search

```kotlin
@SelectWhere(
    property = "title",
    operator = WhereOperator.LIKE
)
fun observeSearch(
    pattern: String
): Flow<List<TodoEntity>>
```

Usage:

```kotlin
dao.observeSearch("%shopping%").collect { todos ->
    // Update search results
}
```

Pattern matching follows SQLite's LIKE semantics. RoomKit does not introduce a separate search engine or change SQLite's case-matching behavior.

---

## 7. Collection-based conditions

### IN

Selects records whose property matches any value in a supplied collection.

```kotlin
@SelectWhere(
    property = "priority",
    operator = WhereOperator.IN
)
suspend fun findByPriorities(
    priorities: List<Int>
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE priority IN (:priorities)
```

Usage:

```kotlin
val todos = dao.findByPriorities(
    listOf(1, 2, 3)
)
```

Matches records whose priority is `1`, `2`, or `3`.

### NOT_IN

Selects records whose property does not match any value in a supplied collection.

```kotlin
@SelectWhere(
    property = "priority",
    operator = WhereOperator.NOT_IN
)
suspend fun excludePriorities(
    priorities: Set<Int>
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE priority NOT IN (:priorities)
```

Usage:

```kotlin
val todos = dao.excludePriorities(
    setOf(1, 2)
)
```

Excludes records whose priority is `1` or `2`, subject to SQL NULL semantics.

### Supported collection types

Both operators accept:

- `List<T>`
- `Set<T>`
- `Collection<T>`

The collection must be non-null, and its elements must be non-null and match the corresponding entity property type.

For example:

```kotlin
@SelectWhere(
    property = "title",
    operator = WhereOperator.IN
)
suspend fun findByTitles(
    titles: Collection<String>
): List<TodoEntity>
```

Usage:

```kotlin
val todos = dao.findByTitles(
    listOf("Buy groceries", "Read a book")
)
```

### Empty collections

| Condition | Empty collection behavior |
|---|---|
| `IN` | Matches no records for that predicate. |
| `NOT_IN` | Matches every record for that predicate. |

```kotlin
val none = dao.findByPriorities(emptyList())
val all = dao.excludePriorities(emptySet())
```

When combined with other conditions, the remaining conditions and logical grouping still apply.

**Warning:** An empty collection used with `NOT_IN` in a deletion query can cause unintended deletion of records. Validate collection inputs before executing destructive operations.

RoomKit does not automatically split large collections into multiple queries. SQLite and Room binding limits still apply.

---

## 8. Null-check operators

### IS_NULL

Selects records whose property contains a SQL NULL value.

```kotlin
@SelectWhere(
    property = "completedAt",
    operator = WhereOperator.IS_NULL
)
suspend fun findWithoutCompletionDate(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completedAt IS NULL
```

Usage:

```kotlin
val todos = dao.findWithoutCompletionDate()
```

### IS_NOT_NULL

Selects records whose property does not contain a SQL NULL value.

```kotlin
@SelectWhere(
    property = "completedAt",
    operator = WhereOperator.IS_NOT_NULL
)
suspend fun findWithCompletionDate(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completedAt IS NOT NULL
```

Usage:

```kotlin
val todos = dao.findWithCompletionDate()
```

### Null-check rules

Null-check operators do not require method parameters or constant values.

Use `IS_NULL` and `IS_NOT_NULL` instead of passing `null` to an equality or inequality condition.

For nullable entity properties, dynamic comparison parameters must still be non-null.

For example:

```kotlin
@SelectWhere(property = "completedAt")
suspend fun findByCompletionDate(
    completedAt: Long
): List<TodoEntity>
```

Although the entity property is nullable, the filtering parameter is non-null.

RoomKit preserves SQLite's NULL semantics. An ordinary comparison against a NULL property does not automatically behave like a null check.

---

## 9. Dynamic predicates

A dynamic predicate obtains its comparison value from a DAO method parameter.

```kotlin
@SelectWhere(property = "priority")
suspend fun findByPriority(
    priority: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE priority = :priority
```

The same method can be called with different values:

```kotlin
val lowPriority = dao.findByPriority(1)
val highPriority = dao.findByPriority(5)
```

Dynamic predicates are the default behavior when `value` is omitted.

Use dynamic predicates when filtering values are determined at runtime, such as:

- User input.
- Search patterns.
- Selected identifiers.
- Filter settings.
- Date and time ranges.
- Application state.

Dynamic parameters are bound through Room rather than concatenated into SQL strings.

---

## 10. Constant predicates

A constant predicate defines its comparison value directly in the annotation using the `value` parameter.

Constant predicates are supported by:

- `@SelectWhere`
- `@SelectOne`
- `@Count`
- `@Exists`
- `@DeleteWhere`
- `WhereCondition`

The `value` parameter accepts a `String`. RoomKit interprets the supplied value according to the corresponding entity property's Kotlin type.

Constant predicates do not require DAO method parameters.

### Boolean constants

Select completed records:

```kotlin
@SelectWhere(
    property = "completed",
    value = "true"
)
suspend fun findCompleted(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = 1
```

Select pending records:

```kotlin
@SelectWhere(
    property = "completed",
    value = "false"
)
suspend fun findPending(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = 0
```

Usage:

```kotlin
val completed = dao.findCompleted()
val pending = dao.findPending()
```

Boolean constants must use lowercase `"true"` or `"false"` and support only `EQUAL` and `NOT_EQUAL`.

### Integer constants

```kotlin
@SelectWhere(
    property = "priority",
    value = "3"
)
suspend fun findNormalPriority(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE priority = 3
```

Constants can also be used with comparison operators.

```kotlin
@SelectWhere(
    property = "priority",
    operator = WhereOperator.GREATER_THAN_OR_EQUAL,
    value = "4"
)
suspend fun findHighPriority(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE priority >= 4
```

### Long constants

```kotlin
@SelectWhere(
    property = "id",
    operator = WhereOperator.GREATER_THAN,
    value = "100"
)
suspend fun findAfterId100(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE id > 100
```

The value is interpreted as a `Long` because the entity's `id` property is a `Long`.

### Floating-point constants

RoomKit supports `Float` and `Double` constant values.

For an entity containing a persisted `Double` property named `score`:

```kotlin
@SelectWhere(
    property = "score",
    operator = WhereOperator.GREATER_THAN_OR_EQUAL,
    value = "4.5"
)
suspend fun findHighlyRated(): List<RatedItemEntity>
```

Equivalent SQL:

```sql
SELECT * FROM RatedItemEntity
WHERE score >= 4.5
```

Non-finite floating-point values, such as `NaN` and infinity, are not supported.

### String constants

```kotlin
@SelectWhere(
    property = "title",
    value = "Shopping"
)
suspend fun findShopping(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE title = 'Shopping'
```

RoomKit automatically quotes string constants.

Do not include SQL quotation marks in the annotation value.

### Empty string constants

An empty string is a valid constant.

```kotlin
@SelectWhere(
    property = "title",
    value = ""
)
suspend fun findEmptyTitles(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE title = ''
```

An explicitly supplied empty string is different from omitting the `value` parameter.

### Strings containing apostrophes

```kotlin
@SelectWhere(
    property = "title",
    value = "Today's tasks"
)
suspend fun findTodaysTasks(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE title = 'Today''s tasks'
```

RoomKit automatically escapes apostrophes when generating SQL string literals.

### Constant LIKE patterns

```kotlin
@SelectWhere(
    property = "title",
    operator = WhereOperator.LIKE,
    value = "%shopping%"
)
suspend fun findShoppingTasks(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE title LIKE '%shopping%'
```

No method parameter is required because the search pattern is fixed.

### Observable constant predicates

```kotlin
@SelectWhere(
    property = "completed",
    value = "false"
)
fun observePending(): Flow<List<TodoEntity>>
```

Usage:

```kotlin
dao.observePending().collect { todos ->
    // Update the UI
}
```

Constant predicates support both one-shot and observable queries.

### Supported constant types

| Kotlin property type | Example value |
|---|---|
| `Boolean` | `"true"`, `"false"` |
| `Byte` | `"10"` |
| `Short` | `"100"` |
| `Int` | `"42"` |
| `Long` | `"100000"` |
| `Float` | `"1.5"` |
| `Double` | `"3.14159"` |
| `String` | `"Shopping"` |

Numeric constants are parsed and checked against the corresponding property type.

### Supported operators for constants

| Operator | Constant supported |
|---|---|
| `EQUAL` | Yes |
| `NOT_EQUAL` | Yes |
| `GREATER_THAN` | Yes, for supported numeric and string types |
| `GREATER_THAN_OR_EQUAL` | Yes, for supported numeric and string types |
| `LESS_THAN` | Yes, for supported numeric and string types |
| `LESS_THAN_OR_EQUAL` | Yes, for supported numeric and string types |
| `LIKE` | Yes, for String properties |
| `IN` | No |
| `NOT_IN` | No |
| `IS_NULL` | No |
| `IS_NOT_NULL` | No |

### Constant predicate restrictions

- Constants must be valid for the corresponding property type.
- Boolean constants support equality and inequality only.
- Numeric constants must be within the property's supported range.
- Non-finite floating-point values are rejected.
- String constants may be empty but cannot contain unsupported control characters.
- Custom types and raw SQL expressions are not supported.
- Collection-based operators require dynamic collection parameters.
- Null-check operators do not accept constant values.
- The reserved NUL character represents an omitted value internally and should not be supplied explicitly.

Invalid constant predicates produce the compiler diagnostic `RK1415`.

Use native Room queries when a condition requires SQL functions, expressions, or unsupported constant types.

---

## 11. Combining conditions

RoomKit supports multiple filtering conditions through `and` and `or`.

Additional conditions are declared using `WhereCondition`.

### WhereCondition parameters

| Parameter | Default | Description |
|---|---|---|
| `property` | Required | Persisted Kotlin entity property. |
| `operator` | `WhereOperator.EQUAL` | Comparison operator. |
| `value` | Omitted | Optional constant comparison value. |

Each additional condition can use a dynamic parameter, a constant value, or a null-check operator.

### AND conditions

Use `and` when all specified conditions must be satisfied.

```kotlin
@SelectWhere(
    property = "completed",
    and = [
        WhereCondition(
            property = "priority",
            operator = WhereOperator.GREATER_THAN
        )
    ]
)
suspend fun findByStatusAndPriority(
    completed: Boolean,
    minPriority: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = :completed
AND priority > :minPriority
```

Usage:

```kotlin
val todos = dao.findByStatusAndPriority(false, 3)
```

Matches pending records whose priority is greater than `3`.

### Multiple AND conditions

```kotlin
@SelectWhere(
    property = "completed",
    and = [
        WhereCondition(
            property = "priority",
            operator = WhereOperator.GREATER_THAN_OR_EQUAL
        ),
        WhereCondition(
            property = "title",
            operator = WhereOperator.LIKE
        )
    ]
)
suspend fun searchByStatusAndPriority(
    completed: Boolean,
    minPriority: Int,
    pattern: String
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = :completed
AND priority >= :minPriority
AND title LIKE :pattern
```

Usage:

```kotlin
val todos = dao.searchByStatusAndPriority(
    false,
    3,
    "%shopping%"
)
```

All three conditions must be satisfied.

### OR conditions

Use `or` when at least one alternative condition must be satisfied.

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

### Multiple OR conditions

```kotlin
@SelectWhere(
    property = "priority",
    or = [
        WhereCondition(property = "priority"),
        WhereCondition(property = "priority")
    ]
)
suspend fun findByAnyPriority(
    first: Int,
    second: Int,
    third: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE priority = :first
OR priority = :second
OR priority = :third
```

Usage:

```kotlin
val todos = dao.findByAnyPriority(1, 3, 5)
```

For multiple equality comparisons against the same property, consider using `IN` instead.

### Combining AND and OR

```kotlin
@SelectWhere(
    property = "completed",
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
suspend fun findUrgentOrMatching(
    completed: Boolean,
    minPriority: Int,
    pattern: String
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE (
    (completed = :completed AND priority > :minPriority)
    OR title LIKE :pattern
)
```

Usage:

```kotlin
val todos = dao.findUrgentOrMatching(
    false,
    3,
    "%shopping%"
)
```

Matches either:

- Pending records whose priority is greater than `3`.
- Records whose title contains shopping, regardless of completion status or priority.

### Logical grouping

RoomKit combines conditions using the following structure:

```sql
(
    (primary AND condition1 AND condition2)
    OR alternative1
    OR alternative2
)
```

The primary condition and all `and` conditions form a single group. Each `or` condition is an alternative to that entire group.

RoomKit does not support arbitrary nested logical expressions.

For expressions such as:

```sql
A AND (B OR C)
```

or:

```sql
(A AND B) OR (C AND D)
```

use a native Room `@Query` when the required expression cannot be represented by RoomKit's grouping rules.

---

## 12. Combining dynamic and constant predicates

Dynamic and constant predicates can be freely combined within the supported condition structure.

### Constant primary condition with dynamic AND

```kotlin
@SelectWhere(
    property = "completed",
    value = "false",
    and = [
        WhereCondition(
            property = "priority",
            operator = WhereOperator.GREATER_THAN
        )
    ]
)
suspend fun findUrgentPending(
    minPriority: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = 0
AND priority > :minPriority
```

Usage:

```kotlin
val todos = dao.findUrgentPending(3)
```

Only the dynamic priority condition requires a method parameter.

### Dynamic primary condition with constant AND

```kotlin
@SelectWhere(
    property = "priority",
    operator = WhereOperator.GREATER_THAN,
    and = [
        WhereCondition(
            property = "completed",
            value = "false"
        )
    ]
)
suspend fun findPendingAbovePriority(
    minPriority: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE priority > :minPriority
AND completed = 0
```

### Multiple constant conditions

```kotlin
@SelectWhere(
    property = "completed",
    value = "false",
    and = [
        WhereCondition(
            property = "priority",
            operator = WhereOperator.GREATER_THAN_OR_EQUAL,
            value = "4"
        )
    ]
)
suspend fun findHighPriorityPending(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = 0
AND priority >= 4
```

No method parameters are required.

### Constant OR conditions

```kotlin
@SelectWhere(
    property = "priority",
    value = "1",
    or = [
        WhereCondition(
            property = "priority",
            value = "5"
        )
    ]
)
suspend fun findExtremePriorities(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE priority = 1
OR priority = 5
```

### Combining constants, dynamic values, and null checks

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
    ]
)
suspend fun findPendingOrMatching(
    minPriority: Int,
    pattern: String
): List<TodoEntity>
```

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
```

Usage:

```kotlin
val todos = dao.findPendingOrMatching(
    3,
    "%shopping%"
)
```

The Boolean constant and null-check condition do not consume method parameters.

---

## 13. Range conditions

Although RoomKit does not provide a dedicated `BETWEEN` operator, inclusive ranges can be expressed using two comparison conditions.

### Inclusive range

```kotlin
@SelectWhere(
    property = "priority",
    operator = WhereOperator.GREATER_THAN_OR_EQUAL,
    and = [
        WhereCondition(
            property = "priority",
            operator = WhereOperator.LESS_THAN_OR_EQUAL
        )
    ]
)
suspend fun findPriorityRange(
    minimum: Int,
    maximum: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE priority >= :minimum
AND priority <= :maximum
```

Usage:

```kotlin
val todos = dao.findPriorityRange(2, 4)
```

Matches priorities from `2` through `4`, including both boundaries.

### Exclusive range

```kotlin
@SelectWhere(
    property = "priority",
    operator = WhereOperator.GREATER_THAN,
    and = [
        WhereCondition(
            property = "priority",
            operator = WhereOperator.LESS_THAN
        )
    ]
)
suspend fun findExclusivePriorityRange(
    minimum: Int,
    maximum: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE priority > :minimum
AND priority < :maximum
```

### Fixed range

```kotlin
@SelectWhere(
    property = "priority",
    operator = WhereOperator.GREATER_THAN_OR_EQUAL,
    value = "2",
    and = [
        WhereCondition(
            property = "priority",
            operator = WhereOperator.LESS_THAN_OR_EQUAL,
            value = "4"
        )
    ]
)
suspend fun findMediumPriorities(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE priority >= 2
AND priority <= 4
```

---

## 14. Parameter binding

RoomKit binds dynamic method parameters according to the order in which conditions are declared.

The binding order is:

1. Primary condition.
2. Additional AND conditions, in declaration order.
3. Additional OR conditions, in declaration order.
4. Dynamic pagination parameters, when enabled.

Constant predicates and null-check operators are skipped because they do not require method parameters.

For example:

```kotlin
@SelectWhere(
    property = "completed",
    value = "false",
    and = [
        WhereCondition(
            property = "priority",
            operator = WhereOperator.GREATER_THAN
        ),
        WhereCondition(
            property = "completedAt",
            operator = WhereOperator.IS_NULL
        )
    ],
    or = [
        WhereCondition(
            property = "title",
            operator = WhereOperator.LIKE
        ),
        WhereCondition(property = "id")
    ]
)
suspend fun findMatching(
    minPriority: Int,
    pattern: String,
    id: Long
): List<TodoEntity>
```

The parameters are bound as follows:

| Condition | Method parameter |
|---|---|
| `completed = false` | None |
| `priority >` | `minPriority` |
| `completedAt IS NULL` | None |
| `title LIKE` | `pattern` |
| `id =` | `id` |

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE (
    (
        completed = 0
        AND priority > :minPriority
        AND completedAt IS NULL
    )
    OR title LIKE :pattern
    OR id = :id
)
```

### Parameter names

Method parameter names do not need to match entity property names.

```kotlin
@SelectWhere(property = "priority")
suspend fun findByPriority(
    requestedPriority: Int
): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE priority = :requestedPriority
```

RoomKit uses condition order and parameter types to establish bindings.

### Parameter types

Dynamic scalar parameters must match the corresponding Kotlin property type, ignoring property nullability.

| Property type | Parameter type |
|---|---|
| `Boolean` | `Boolean` |
| `Int` | `Int` |
| `Long` | `Long` |
| `String` | `String` |
| `Long?` | `Long` |
| `String?` | `String` |

All filtering parameters must be non-null.

Collection-based conditions require supported collections containing non-null elements of the corresponding property type.

---

## 15. Conditions with sorting and pagination

Conditions can be combined with sorting, limits, and pagination in annotations that support these features.

### Filter and sort

```kotlin
@SelectWhere(
    property = "completed",
    value = "false",
    orderBy = "priority",
    descending = true
)
suspend fun findPendingByPriority(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = 0
ORDER BY priority DESC
```

### Filter and limit

```kotlin
@SelectWhere(
    property = "completed",
    value = "false",
    orderBy = "id",
    descending = true,
    limit = 10
)
suspend fun findLatestPending(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = 0
ORDER BY id DESC
LIMIT 10
```

### Filter and paginate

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
    orderBy = "id",
    paginated = true
)
suspend fun findPendingPage(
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
ORDER BY id ASC
LIMIT :limit OFFSET :offset
```

Usage:

```kotlin
val firstPage = dao.findPendingPage(3, 20, 0)
val secondPage = dao.findPendingPage(3, 20, 20)
```

Dynamic pagination parameters must appear after all dynamic filtering parameters.

See [Sorting and Pagination](sorting-and-pagination.md) for detailed requirements.

---

## 16. Conditions across different annotations

The same filtering mechanism can be used for selection, counting, existence checks, and deletion.

### Select multiple matching records

```kotlin
@SelectWhere(
    property = "completed",
    value = "true"
)
suspend fun findCompleted(): List<TodoEntity>
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = 1
```

### Select a single matching record

```kotlin
@SelectOne(
    property = "completed",
    value = "true",
    orderBy = "id",
    descending = true
)
suspend fun findLatestCompleted(): TodoEntity?
```

Equivalent SQL:

```sql
SELECT * FROM TodoEntity
WHERE completed = 1
ORDER BY id DESC
LIMIT 1
```

### Count matching records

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

### Check whether matching records exist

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

### Delete matching records

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "completed",
    value = "true"
)
suspend fun deleteCompleted(): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE completed = 1
```

Usage:

```kotlin
val completed = dao.findCompleted()
val latest = dao.findLatestCompleted()
val count = dao.countCompleted()
val exists = dao.hasCompleted()
val deleted = dao.deleteCompleted()
```

The condition remains consistent across all five operations. Only the operation and result type change.

---

## 17. Safety considerations

### Prefer dynamic predicates for runtime values

Use method parameters for values originating from user input or application state.

Use constant predicates for fixed business rules, predefined filters, and reusable DAO operations.

### Review deletion conditions carefully

Conditions used with `@DeleteWhere` determine which records will be permanently removed.

Pay particular attention to:

- Empty collections used with `NOT_IN`.
- OR conditions that broaden the matching result.
- Constant predicates that match many records.
- Incorrect comparison boundaries.
- Unexpected NULL values.

Consider selecting or counting matching records before executing a potentially destructive deletion. If the check and deletion must operate on the same database state, perform them within an appropriate transaction.

### Understand logical grouping

An OR condition applies to the entire primary AND group.

For example:

```sql
(completed = 0 AND priority > 3)
OR title LIKE '%shopping%'
```

This can match completed records if their titles contain shopping.

Always ensure that the generated logical expression reflects the intended business rule.

### Use native Room queries when necessary

RoomKit is designed to simplify common filtering operations.

Continue using native Room `@Query` for requirements such as:

- Arbitrarily nested logical expressions.
- SQL functions and calculated expressions.
- Subqueries.
- Joins.
- Specialized pattern matching.
- Comparisons between columns.
- Complex SQL expressions.

RoomKit and native Room queries can coexist within the same DAO.

---

## 18. General rules

- Reference persisted Kotlin property names, not SQL column names.
- Use `WhereOperator.EQUAL` or omit the operator for equality comparisons.
- Use dynamic method parameters for runtime filtering values.
- Use `value` for fixed comparison values.
- Use `WhereCondition` for additional AND and OR conditions.
- Keep method parameters non-null and compatible with the corresponding property types.
- Bind dynamic parameters in primary, AND, then OR order.
- Do not declare parameters for constant predicates or null-check operators.
- Use `List`, `Set`, or `Collection` for collection-based conditions.
- Supply wildcard characters explicitly when using `LIKE`.
- Use `IS_NULL` and `IS_NOT_NULL` to test nullable properties.
- Place dynamic pagination parameters after all dynamic filtering parameters.
- Remember that RoomKit preserves SQLite's comparison and NULL semantics.

The equivalent SQL statements in this guide illustrate query behavior. Generated SQL may differ in identifier quoting, formatting, and parentheses without changing its meaning.

## Related documentation

| Documentation | Description |
|---|---|
| [Tutorial](tutorial.md) | Getting Started with RoomKit. |
| [Installation](installation.md) | Room and RoomKit Installation. |
| [Integration](integration.md) | Integrate RoomKit into real-world applications. |
| [Queries](query.md) | Explore all selection annotations. |
| [Count and Exists](count-and-exists.md) | Explore scalar and observable queries. |
| [Deletions](delete.md) | Explore supported deletion operations. |
| [Sorting and Pagination](sorting-and-pagination.md) | Sort records and retrieve pages of data. |
| [Limitations](limitations.md) | Understand supported and unsupported capabilities. |
| [API Reference](api-reference.md) | Explore public annotation declarations. |
| [AI Integration](ai-integration.md) | Use RoomKit with AI coding assistants. |

RoomKit simplifies common database operations without replacing Room or restricting access to its capabilities.

**Write the intent. Let RoomKit generate the SQL.**