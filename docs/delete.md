# Delete reference

[README](../README.md)

All four annotations require explicit `entity` and an abstract suspend method returning Int (affected rows) or Unit. No Flow deletion methods.

```kotlin
@DeleteAll(entity = JournalEntryEntity::class)
suspend fun clear(): Int

@DeleteById(entity = JournalEntryEntity::class)
suspend fun remove(id: Long): Int

@DeleteByIds(entity = JournalEntryEntity::class)
suspend fun removeMany(ids: List<Long>): Int

@DeleteWhere(entity = JournalEntryEntity::class, property = "caption")
suspend fun removeCaption(caption: String): Int
```

DeleteAll takes no parameters and deletes every row in one table, not the schema. DeleteById supports single and composite keys with exact non-null parameter types in key order. DeleteByIds supports single-column keys only, using List, Set or Collection of non-null keys; empty input deletes nothing. DeleteWhere requires a nonblank property and follows the [condition rules](query.md#conditions).

**Destructive operations:** an empty NOT_IN collection matches every row for that predicate. If no other condition restricts the deletion, every row is deleted. Guard exclusion lists at the application boundary when this is not intended. Use native Room Delete for entity objects and native Query for more complex SQL. Room and SQLite govern transactions, cascades and triggers; affected-row counts are not a count of all cascaded changes.

## Constant predicates (planned 1.0.0-rc02)

All five WHERE-based annotations and `WhereCondition` accept `value: String`. Omit it to bind a method parameter. Constants consume no parameters; dynamic conditions bind in primary, AND, OR order, followed by pagination parameters.

```kotlin
@SelectWhere(property = "completed", value = "true")
suspend fun findCompletedTodos(): List<TodoEntity>
```

Boolean constants use lowercase `true` or `false` and equality/inequality only. Strings (including empty strings) are quoted and apostrophes escaped; control characters are rejected. Byte, Short, Int, Long, Float and Double constants are parsed and range checked; non-finite floating values are rejected. LIKE requires String. IN, NOT_IN, IS_NULL and IS_NOT_NULL do not accept constants. Custom types and raw SQL expressions are unsupported. The reserved NUL sentinel represents omission. Invalid constants produce RK1415. Use care with constant deletion predicates.
