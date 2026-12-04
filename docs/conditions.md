# Conditions and operators

[README](../README.md)

SelectWhere requires `property`; SelectOne, Count and Exists allow an empty property for unfiltered queries (no conditions or filter parameters). DeleteWhere requires a property. All five accept `operator = EQUAL`, `and = []`, `or = []`.

| WhereOperator | SQL / parameter |
|---|---|
| EQUAL, NOT_EQUAL | =, != / matching property type |
| GREATER_THAN, GREATER_THAN_OR_EQUAL | >, >= / matching property type |
| LESS_THAN, LESS_THAN_OR_EQUAL | <, <= / matching property type |
| LIKE | LIKE / String pattern with caller-supplied wildcards |
| IN, NOT_IN | IN, NOT IN / List, Set or Collection of matching non-null elements |
| IS_NULL, IS_NOT_NULL | IS NULL, IS NOT NULL / no parameter |

Use persisted Kotlin property names, not SQL column names. Bind parameters in primary, AND, then OR order, skipping null-check and constant conditions. Scalar parameters must be non-null and match the property type ignoring property nullability. OR alternatives apply to the entire primary AND group: `(primary AND extra) OR alternative`. Arbitrary nested expressions require native SQL.

```kotlin
@SelectWhere("title", and = [WhereCondition("id", WhereOperator.GREATER_THAN)],
    or = [WhereCondition("completedAt", WhereOperator.IS_NULL)])
suspend fun alternatives(title: String, minId: Long): List<TodoEntity>

@SelectWhere("title", operator = WhereOperator.IN)
suspend fun matching(titles: List<String>): List<TodoEntity>
```

Empty IN matches nothing; empty NOT_IN matches every row for that predicate. Other conditions still apply. SQL NULL semantics remain unchanged.

## Constant predicates

All five WHERE-based annotations and `WhereCondition` accept `value: String`. Omit it to bind a method parameter. Constants consume no parameters; dynamic conditions bind in primary, AND, OR order, followed by pagination parameters.

```kotlin
@SelectWhere(property = "completed", value = "true")
suspend fun findCompletedTodos(): List<TodoEntity>
```

Boolean constants use lowercase `true` or `false` and equality/inequality only. Strings (including empty strings) are quoted and apostrophes escaped; control characters are rejected. Byte, Short, Int, Long, Float and Double constants are parsed and range checked; non-finite floating values are rejected. LIKE requires String. IN, NOT_IN, IS_NULL and IS_NOT_NULL do not accept constants. Custom types and raw SQL expressions are unsupported. The reserved NUL sentinel (`"\u0000"`) represents omission; do not supply it as a literal value. An explicit empty string is a valid String constant. Invalid constants produce RK1415. Use care with constant deletion predicates.

## Operator recipes
All methods below belong in TodoDao. Invoke suspend methods from a coroutine.

### EQUAL

```kotlin
@SelectWhere(property = "completed", operator = WhereOperator.EQUAL)
suspend fun findEqual(flag: Boolean): List<TodoEntity>
```
Call: `dao.findEqual(true)`.

### NOT_EQUAL

```kotlin
@SelectWhere(property = "priority", operator = WhereOperator.NOT_EQUAL)
suspend fun findNotEqual(p: Int): List<TodoEntity>
```
Call: `dao.findNotEqual(2)`.

### GREATER_THAN

```kotlin
@SelectWhere(property = "priority", operator = WhereOperator.GREATER_THAN)
suspend fun findGreaterThan(p: Int): List<TodoEntity>
```
Call: `dao.findGreaterThan(3)`.

### GREATER_THAN_OR_EQUAL

```kotlin
@SelectWhere(property = "priority", operator = WhereOperator.GREATER_THAN_OR_EQUAL)
suspend fun findGreaterThanOrEqual(p: Int): List<TodoEntity>
```
Call: `dao.findGreaterThanOrEqual(3)`.

### LESS_THAN

```kotlin
@SelectWhere(property = "priority", operator = WhereOperator.LESS_THAN)
suspend fun findLessThan(p: Int): List<TodoEntity>
```
Call: `dao.findLessThan(3)`.

### LESS_THAN_OR_EQUAL

```kotlin
@SelectWhere(property = "priority", operator = WhereOperator.LESS_THAN_OR_EQUAL)
suspend fun findLessThanOrEqual(p: Int): List<TodoEntity>
```
Call: `dao.findLessThanOrEqual(3)`.

### LIKE

```kotlin
@SelectWhere(property = "title", operator = WhereOperator.LIKE)
suspend fun findLike(pattern: String): List<TodoEntity>
```
Call: `dao.findLike("%shopping%")`.

### IN

```kotlin
@SelectWhere(property = "priority", operator = WhereOperator.IN)
suspend fun findIn(values: List<Int>): List<TodoEntity>
```
Call: `dao.findIn(listOf(1, 2))`.

### NOT_IN

```kotlin
@SelectWhere(property = "priority", operator = WhereOperator.NOT_IN)
suspend fun findNotIn(values: Set<Int>): List<TodoEntity>
```
Call: `dao.findNotIn(setOf(1, 2))`.

### IS_NULL

```kotlin
@SelectWhere(property = "completedAt", operator = WhereOperator.IS_NULL)
suspend fun findIsNull(): List<TodoEntity>
```
Call: `dao.findIsNull()`.

### IS_NOT_NULL

```kotlin
@SelectWhere(property = "completedAt", operator = WhereOperator.IS_NOT_NULL)
suspend fun findIsNotNull(): List<TodoEntity>
```
Call: `dao.findIsNotNull()`.

## Mixed conditions

```kotlin
@SelectWhere(
    property = "completed", value = "false",
    and = [WhereCondition("priority", WhereOperator.GREATER_THAN)],
    or = [WhereCondition("title", WhereOperator.LIKE)]
)
suspend fun urgentOrMatching(minPriority: Int, pattern: String): List<TodoEntity>
```
`dao.urgentOrMatching(3, "%shopping%")` matches `(completed = 0 AND priority > 3) OR title LIKE '%shopping%'`.
