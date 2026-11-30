# Delete API reference

[Back to README](../README.md)

Both annotations require an explicit Room entity, an abstract non-generic non-extension suspend method, and a non-null Int or Unit result. Int reports the affected row count; Unit discards it. No Flow return types.

## DeleteAll(entity)

No parameters. Generates an unconditional DELETE FROM the entity table. An empty table returns zero. Does not drop the table or promise to reset auto-increment counters. Foreign-key restrictions, cascades and triggers follow SQLite/Room behavior. Use only when deleting every row is intended.

```kotlin
@DeleteAll(entity = JournalEntryEntity::class)
suspend fun clear()
```

## DeleteById(entity)

Exactly one ordinary non-vararg, non-null parameter matching the single primary-key type. Resolves the primary-key column, including supported ColumnInfo mappings. Generates DELETE FROM ... WHERE key = :parameter. Invalid key metadata fails processing rather than generating an unfiltered delete.

```kotlin
@DeleteById(entity = JournalEntryEntity::class)
suspend fun removeEntry(entryId: Long): Int
```

A missing key returns zero; a matching key normally returns one. Repeating deletion of the same key returns zero unless a row was reinserted. Do not interpret the count as a count of all cascaded changes.

## Choosing a deletion API

| Need | Use |
|---|---|
| Delete by scalar primary key | RoomKit DeleteById |
| Delete all rows of one entity table | RoomKit DeleteAll |
| Delete an existing entity object or collection | Room Delete |
| Delete using multiple conditions or a list of IDs | Room Query |
| Clear all database tables | Room database-level API |

Native Room example for conditional deletion:

```kotlin
@Query("DELETE FROM journal_entries WHERE caption = :caption")
suspend fun deleteByCaption(caption: String): Int
```

RoomKit has no DeleteWhere annotation in this baseline. Apply application-level authorization, confirmation and transaction boundaries where appropriate. Room invalidates affected observable queries after committed changes; do not rely on an exact emission count for arbitrary workloads.

### DeleteAll

**Room**

```kotlin
@Query("DELETE FROM journal_entries")
suspend fun deleteAll(): Int
```

**RoomKit**

```kotlin
@DeleteAll(entity = JournalEntryEntity::class)
suspend fun deleteAll(): Int
```

### DeleteById

**Room**

```kotlin
@Query("DELETE FROM journal_entries WHERE id = :id")
suspend fun deleteById(id: Long): Int
```

**RoomKit**

```kotlin
@DeleteById(entity = JournalEntryEntity::class)
suspend fun deleteById(id: Long): Int
```
