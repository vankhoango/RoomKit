# Delete reference

[README](../README.md)

All four annotations require explicit `entity` and an abstract suspend method returning Int (affected rows) or Unit. No Flow deletion methods.

```kotlin
@DeleteAll(entity = TodoEntity::class)
suspend fun clear(): Int

@DeleteById(entity = TodoEntity::class)
suspend fun remove(id: Long): Int

@DeleteByIds(entity = TodoEntity::class)
suspend fun removeMany(ids: List<Long>): Int

@DeleteWhere(entity = TodoEntity::class, property = "title")
suspend fun removeCaption(title: String): Int
```

DeleteAll takes no parameters and deletes every row in one table, not the schema. DeleteById supports single and composite keys with exact non-null parameter types in key order. DeleteByIds supports single-column keys only, using List, Set or Collection of non-null keys; empty input deletes nothing. DeleteWhere requires a nonblank property and follows the [condition rules](conditions.md).

**Destructive operations:** an empty NOT_IN collection matches every row for that predicate. If no other condition restricts the deletion, every row is deleted. Guard exclusion lists at the application boundary when this is not intended. Use native Room Delete for entity objects and native Query for more complex SQL. Room and SQLite govern transactions, cascades and triggers; affected-row counts are not a count of all cascaded changes.


## Practical deletion recipes

### Delete entity (native Room)

```kotlin
@Delete
suspend fun delete(item: TodoEntity)
```
Call: `dao.delete(item)`.

### Delete completed by parameter

```kotlin
@DeleteWhere(entity = TodoEntity::class, property = "completed")
suspend fun deleteByStatus(completed: Boolean): Int
```
Call: `dao.deleteByStatus(true)`.

### Delete completed (RC02 / SNAPSHOT)

```kotlin
@DeleteWhere(entity = TodoEntity::class, property = "completed", value = "true")
suspend fun deleteCompleted(): Int
```
Call: `dao.deleteCompleted()`.

### Delete selected priorities

```kotlin
@DeleteWhere(entity = TodoEntity::class, property = "priority", operator = WhereOperator.IN)
suspend fun deletePriorities(priorities: List<Int>): Int
```
Call: `dao.deletePriorities(listOf(1, 2))`.

### Delete except retained IDs

```kotlin
@DeleteWhere(entity = TodoEntity::class, property = "id", operator = WhereOperator.NOT_IN)
suspend fun deleteExcept(ids: List<Long>): Int
```
Call: `if (ids.isNotEmpty()) dao.deleteExcept(ids)`.

`dao.remove(42L)` deletes one key; `dao.removeMany(listOf(1L, 2L))` deletes matching keys; `dao.clear()` deletes every row. Confirm destructive actions in the app.
