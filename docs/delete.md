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
