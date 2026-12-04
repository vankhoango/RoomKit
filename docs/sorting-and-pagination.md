# Sorting and pagination

[README](../README.md)

## Sorting and pagination

SelectAll, SelectWhere and SelectOne accept `orderBy = ""`, `descending = false`, `sort = []`. Use either single-property sorting or `sort = [SortCondition("title"), SortCondition("id", true)]`, not both. Descending requires a property. Avoid duplicate sort columns. Without sorting, order and SelectOne row choice are unspecified.

SelectAll and SelectWhere also accept `limit = -1`, `offset = 0`, `paginated = false`. -1 omits LIMIT, zero returns no rows, lower values are invalid. Positive static offset requires a static limit and sorting. Dynamic pagination requires sorting and two final non-null Int parameters (limit then offset); do not combine with static limit/offset. Validate dynamic values in the app and use a unique tie-breaker for stable pages.

```kotlin
@SelectAll(orderBy = "id", limit = 20, offset = 20)
suspend fun secondPage(): List<TodoEntity>

@SelectWhere("title", orderBy = "id", paginated = true)
suspend fun page(title: String, limit: Int, offset: Int): List<TodoEntity>
```

SelectOne always selects at most one row. Room controls Flow invalidation; emissions are not a per-write event log.


## Multiple columns

```kotlin
@SelectAll(sort = [SortCondition("priority", true), SortCondition("id")])
fun observeSorted(): Flow<List<TodoEntity>>
```

## Dynamic page

```kotlin
@SelectAll(orderBy = "id", paginated = true)
suspend fun pageAll(limit: Int, offset: Int): List<TodoEntity>
```
Call `dao.pageAll(20, 40)` for the third page. Offset is a row count, not a page number.
