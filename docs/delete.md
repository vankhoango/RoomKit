# Delete Reference

[README](../README.md)

RoomKit provides declarative annotations for deleting database records without manually writing SQL statements.

Deletion operations support primary-key lookups, collection-based deletion, comparison operators, dynamic predicates, constant predicates, and combined filtering conditions.

All deletion queries are generated at compile time and executed by Room.

## 1. Available deletion annotations

| Annotation | Description |
|---|---|
| `@DeleteAll` | Delete all records from an entity. |
| `@DeleteById` | Delete a record by its primary key. |
| `@DeleteByIds` | Delete multiple records by their primary keys. |
| `@DeleteWhere` | Delete records matching specified conditions. |

All four annotations require an explicit Room entity through the `entity` parameter.

Unlike selection annotations, deletion annotations cannot infer the target entity from the method's return type.

All examples in this guide use `TodoEntity` from the README.

Declare the following methods inside an interface annotated with `@RoomKitDao`.

```kotlin
import net.khoango.roomkit.*
```

Invoke deletion methods from a coroutine.

## 2. Return types

Deletion methods support two return types:

| Return type | Description |
|---|---|
| `Int` | Returns the number of directly affected records. |
| `Unit` | Performs the deletion without returning the affected-row count. |

### Return the affected-row count

```kotlin
@DeleteAll(TodoEntity::class)
suspend fun deleteAll(): Int
```

Usage:

```kotlin
val deleted = dao.deleteAll()
```

If no records are deleted, the method returns `0`.

### Ignore the affected-row count

```kotlin
@DeleteAll(TodoEntity::class)
suspend fun clearAll(): Unit
```

The explicit `Unit` return type can also be omitted:

```kotlin
@DeleteAll(TodoEntity::class)
suspend fun clearAll()
```

Usage:

```kotlin
dao.clearAll()
```

Use `Int` when the application needs to know how many records were deleted. Use `Unit` when the result is not needed.

All deletion methods must be suspend methods.

Deletion operations do not support `Flow` return types because they modify database contents rather than observe query results.

---

## 3. @DeleteAll

Deletes every record from the specified entity.

Use `@DeleteAll` when clearing a table, resetting application data, removing cached records, or implementing a confirmed bulk deletion operation.

### Delete all records

```kotlin
@DeleteAll(entity = TodoEntity::class)
suspend fun deleteAll(): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
```

Usage:

```kotlin
val deleted = dao.deleteAll()
```

The method returns the number of directly deleted records.

### Delete all records without returning a count

```kotlin
@DeleteAll(TodoEntity::class)
suspend fun clearAll()
```

Usage:

```kotlin
dao.clearAll()
```

### Clear records after confirmation

```kotlin
if (confirmed) {
    dao.deleteAll()
}
```

Applications should request confirmation when clearing important user data.

### Parameters

| Parameter | Default | Description |
|---|---|---|
| `entity` | Required | Room entity representing the target table. |

### Rules

- The target entity must be specified explicitly.
- The method must not declare any parameters.
- The return type must be `Int` or `Unit`.
- Deletes every record from the target table.
- Does not drop the table or remove its schema.
- Does not automatically reset generated primary-key sequences.
- Does not accept filtering conditions, sorting, limits, or pagination.

Foreign-key constraints, cascading operations, and triggers remain governed by Room and SQLite.

**Warning:** `@DeleteAll` is an unfiltered deletion operation. Use `@DeleteWhere` when only specific records should be removed.

---

## 4. @DeleteById

Deletes a record using its primary key.

RoomKit automatically identifies the primary key of the specified entity and generates the corresponding deletion query.

Use `@DeleteById` when the primary-key value is available and retrieving the complete entity is unnecessary.

### Delete a record by its primary key

```kotlin
@DeleteById(entity = TodoEntity::class)
suspend fun deleteById(id: Long): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE id = :id
```

Usage:

```kotlin
val deleted = dao.deleteById(42L)
```

The result is:

- `1` when the matching record is deleted.
- `0` when no matching record exists.

### Delete a record without returning a count

```kotlin
@DeleteById(TodoEntity::class)
suspend fun removeById(id: Long)
```

Usage:

```kotlin
dao.removeById(42L)
```

### Handle a missing record

```kotlin
val deleted = dao.deleteById(42L)

if (deleted == 0) {
    // The record does not exist
}
```

A separate existence query is not required when the affected-row count provides the necessary information.

### Delete a record with a composite primary key

RoomKit supports entities with composite primary keys.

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
@DeleteById(entity = MembershipEntity::class)
suspend fun deleteMembership(
    userId: Long,
    groupId: String
): Int
```

Equivalent SQL:

```sql
DELETE FROM MembershipEntity
WHERE userId = :userId
AND groupId = :groupId
```

Usage:

```kotlin
val deleted = dao.deleteMembership(
    1L,
    "admins"
)
```

All primary-key components must match the target record.

### Primary-key parameter order

Composite primary-key parameters must follow the order in which the primary-key components are declared.

For example:

```kotlin
@Entity(primaryKeys = ["userId", "groupId"])
```

The corresponding method parameters must follow this order:

```kotlin
@DeleteById(MembershipEntity::class)
suspend fun deleteMembership(
    userId: Long,
    groupId: String
): Int
```

Method parameter names do not need to match the primary-key property names. Parameter order and types determine the bindings.

When multiple primary-key components have the same type, developers must ensure that their values are supplied in the correct order.

### Parameters

| Parameter | Default | Description |
|---|---|---|
| `entity` | Required | Room entity representing the target table. |

### Rules

- The target entity must be specified explicitly.
- Supports single-column and composite primary keys.
- Each primary-key component requires one method parameter.
- Parameter types must match the corresponding primary-key property types.
- Parameters must be non-null.
- Composite primary-key parameters must follow the declared key order.
- The return type must be `Int` or `Unit`.
- Does not require retrieving the entity before deletion.
- Does not accept additional filtering conditions.

Use `@DeleteWhere` when deletion requires conditions beyond the primary key.

---

## 5. @DeleteByIds

Deletes multiple records using a collection of primary-key values.

Use `@DeleteByIds` when removing selected records, processing known identifiers, or performing collection-based deletion in a single query.

### Delete records using a List

```kotlin
@DeleteByIds(entity = TodoEntity::class)
suspend fun deleteByIds(
    ids: List<Long>
): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE id IN (:ids)
```

Usage:

```kotlin
val deleted = dao.deleteByIds(
    listOf(1L, 2L, 3L)
)
```

Only records whose primary keys match the supplied values are deleted.

### Delete records using a Set

```kotlin
@DeleteByIds(TodoEntity::class)
suspend fun deleteByIdSet(
    ids: Set<Long>
): Int
```

Usage:

```kotlin
val deleted = dao.deleteByIdSet(
    setOf(1L, 2L, 3L)
)
```

### Delete records using a Collection

```kotlin
@DeleteByIds(TodoEntity::class)
suspend fun deleteByIdCollection(
    ids: Collection<Long>
): Int
```

Usage:

```kotlin
val deleted = dao.deleteByIdCollection(
    listOf(1L, 2L)
)
```

### Delete multiple records without returning a count

```kotlin
@DeleteByIds(TodoEntity::class)
suspend fun removeMany(ids: List<Long>)
```

Usage:

```kotlin
dao.removeMany(listOf(1L, 2L))
```

### Empty collections

```kotlin
val deleted = dao.deleteByIds(emptyList())
```

An empty collection matches no records.

No records are deleted, and the method returns `0`.

### Missing primary keys

```kotlin
val deleted = dao.deleteByIds(
    listOf(1L, 2L, 999L)
)
```

If some primary keys do not exist, only the existing matching records are deleted.

Missing primary keys do not contribute to the affected-row count.

### Duplicate primary keys

```kotlin
val deleted = dao.deleteByIds(
    listOf(1L, 1L, 2L)
)
```

Repeated primary-key values do not cause the same record to be deleted multiple times.

The affected-row count represents deleted records, not the number of supplied identifiers.

### Supported collection types

| Collection type | Supported |
|---|---|
| `List<T>` | Yes |
| `Set<T>` | Yes |
| `Collection<T>` | Yes |

The collection and its elements must be non-null.

The collection element type must match the entity's primary-key type.

### Parameters

| Parameter | Default | Description |
|---|---|---|
| `entity` | Required | Room entity representing the target table. |

### Rules

- Only entities with a single-column primary key are supported.
- The method must declare exactly one collection parameter.
- The collection and its elements must be non-null.
- The element type must match the primary-key type.
- Empty collections delete no records.
- Missing identifiers are ignored.
- Duplicate identifiers do not increase the affected-row count.
- The return type must be `Int` or `Unit`.
- Composite primary keys are not supported by this annotation.

RoomKit does not automatically split large collections into multiple queries. SQLite and Room binding limits still apply.

For bulk deletion involving composite primary keys, use an appropriate native Room query or execute individual `@DeleteById` operations within a transaction.

---

## 6. @DeleteWhere

Deletes records matching one or more filtering conditions.

Use `@DeleteWhere` when records must be removed according to application state, property values, comparison operators, or predefined business rules.

This annotation supports the same filtering mechanism as `@SelectWhere`, `@SelectOne`, `@Count`, and `@Exists`.

Unlike those annotations that allow unfiltered queries, `@DeleteWhere` requires a nonblank primary filtering property.

### Delete records matching a property

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "title"
)
suspend fun deleteByTitle(
    title: String
): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE title = :title
```

Usage:

```kotlin
val deleted = dao.deleteByTitle("Buy groceries")
```

The default comparison operator is `EQUAL`.

All matching records are deleted, not just the first matching record.

### Delete records by status

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "completed"
)
suspend fun deleteByStatus(
    completed: Boolean
): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE completed = :completed
```

Usage:

```kotlin
val deleted = dao.deleteByStatus(true)
```

The same method can delete completed or pending records depending on the supplied parameter.

### Delete records without returning a count

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "title"
)
suspend fun removeByTitle(title: String)
```

Usage:

```kotlin
dao.removeByTitle("Buy groceries")
```

### Delete records using a constant predicate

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
val deleted = dao.deleteCompleted()
```

The filtering value is defined directly in the annotation, so no method parameter is required.

### Delete pending records

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "completed",
    value = "false"
)
suspend fun deletePending(): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE completed = 0
```

Usage:

```kotlin
val deleted = dao.deletePending()
```

### Delete records using a numeric constant

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "priority",
    value = "0"
)
suspend fun deleteZeroPriority(): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE priority = 0
```

### Delete records using a string constant

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "title",
    value = "Draft"
)
suspend fun deleteDrafts(): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE title = 'Draft'
```

RoomKit interprets constant values according to the corresponding entity property type.

String constants are automatically quoted, and apostrophes are escaped.

### Delete records containing empty strings

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "title",
    value = ""
)
suspend fun deleteEmptyTitles(): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE title = ''
```

An explicitly supplied empty string is a valid constant and is different from omitting the `value` parameter.

---

## 7. Deletion using comparison operators

`@DeleteWhere` supports all comparison operators provided by `WhereOperator`.

### EQUAL

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "priority",
    operator = WhereOperator.EQUAL
)
suspend fun deleteByPriority(
    priority: Int
): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE priority = :priority
```

Usage:

```kotlin
val deleted = dao.deleteByPriority(2)
```

Deletes records whose priority equals `2`.

### NOT_EQUAL

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "priority",
    operator = WhereOperator.NOT_EQUAL
)
suspend fun deleteOtherPriorities(
    priority: Int
): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE priority != :priority
```

Usage:

```kotlin
val deleted = dao.deleteOtherPriorities(2)
```

Deletes records whose priority is not equal to `2`, subject to SQL NULL semantics.

### GREATER_THAN

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "priority",
    operator = WhereOperator.GREATER_THAN
)
suspend fun deleteAbovePriority(
    priority: Int
): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE priority > :priority
```

Usage:

```kotlin
val deleted = dao.deleteAbovePriority(3)
```

Deletes records whose priority is greater than `3`.

### GREATER_THAN_OR_EQUAL

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "priority",
    operator = WhereOperator.GREATER_THAN_OR_EQUAL
)
suspend fun deleteAtLeastPriority(
    priority: Int
): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE priority >= :priority
```

Usage:

```kotlin
val deleted = dao.deleteAtLeastPriority(3)
```

Deletes records whose priority is `3` or higher.

### LESS_THAN

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "priority",
    operator = WhereOperator.LESS_THAN
)
suspend fun deleteBelowPriority(
    priority: Int
): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE priority < :priority
```

Usage:

```kotlin
val deleted = dao.deleteBelowPriority(3)
```

Deletes records whose priority is lower than `3`.

### LESS_THAN_OR_EQUAL

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "priority",
    operator = WhereOperator.LESS_THAN_OR_EQUAL
)
suspend fun deleteAtMostPriority(
    priority: Int
): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE priority <= :priority
```

Usage:

```kotlin
val deleted = dao.deleteAtMostPriority(3)
```

Deletes records whose priority is `3` or lower.

### LIKE

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "title",
    operator = WhereOperator.LIKE
)
suspend fun deleteMatchingTitles(
    pattern: String
): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE title LIKE :pattern
```

Usage:

```kotlin
val deleted = dao.deleteMatchingTitles("%draft%")
```

RoomKit does not automatically add wildcard characters.

Supply the complete SQL pattern explicitly.

**Warning:** Broad patterns such as `"%"` can match every non-null string value in the target property.

### IN

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "priority",
    operator = WhereOperator.IN
)
suspend fun deletePriorities(
    priorities: List<Int>
): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE priority IN (:priorities)
```

Usage:

```kotlin
val deleted = dao.deletePriorities(
    listOf(1, 2)
)
```

Deletes records whose priority is either `1` or `2`.

An empty collection matches no records for this predicate.

### NOT_IN

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "priority",
    operator = WhereOperator.NOT_IN
)
suspend fun deleteExceptPriorities(
    priorities: Set<Int>
): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE priority NOT IN (:priorities)
```

Usage:

```kotlin
val deleted = dao.deleteExceptPriorities(
    setOf(1, 2)
)
```

Deletes records whose priority is not included in the supplied collection, subject to SQL NULL semantics.

**Warning:** An empty collection used with `NOT_IN` matches every record for that predicate. If no other condition restricts the deletion, every record in the table is deleted.

### IS_NULL

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "completedAt",
    operator = WhereOperator.IS_NULL
)
suspend fun deleteWithoutCompletionDate(): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE completedAt IS NULL
```

Usage:

```kotlin
val deleted = dao.deleteWithoutCompletionDate()
```

Deletes records whose completion date is NULL.

No method parameter is required.

### IS_NOT_NULL

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "completedAt",
    operator = WhereOperator.IS_NOT_NULL
)
suspend fun deleteWithCompletionDate(): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE completedAt IS NOT NULL
```

Usage:

```kotlin
val deleted = dao.deleteWithCompletionDate()
```

Deletes records whose completion date is not NULL.

No method parameter is required.

See [Conditions](conditions.md) for the complete operator reference and parameter requirements.

---

## 8. Deletion using combined conditions

Multiple deletion conditions can be declared using `WhereCondition` with the `and` and `or` parameters.

### Delete records using AND conditions

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "completed",
    and = [
        WhereCondition(
            property = "priority",
            operator = WhereOperator.LESS_THAN
        )
    ]
)
suspend fun deleteByStatusAndPriority(
    completed: Boolean,
    maxPriority: Int
): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE completed = :completed
AND priority < :maxPriority
```

Usage:

```kotlin
val deleted = dao.deleteByStatusAndPriority(
    true,
    3
)
```

Only completed records whose priority is lower than `3` are deleted.

Both conditions must be satisfied.

### Delete records using multiple AND conditions

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "completed",
    value = "true",
    and = [
        WhereCondition(
            property = "priority",
            operator = WhereOperator.LESS_THAN
        ),
        WhereCondition(
            property = "completedAt",
            operator = WhereOperator.LESS_THAN
        )
    ]
)
suspend fun deleteOldLowPriorityCompleted(
    maxPriority: Int,
    cutoff: Long
): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE completed = 1
AND priority < :maxPriority
AND completedAt < :cutoff
```

Usage:

```kotlin
val deleted = dao.deleteOldLowPriorityCompleted(
    3,
    cutoffTimestamp
)
```

All three conditions must be satisfied.

### Delete records using OR conditions

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "title",
    or = [
        WhereCondition(property = "title")
    ]
)
suspend fun deleteByEitherTitle(
    firstTitle: String,
    secondTitle: String
): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE title = :firstTitle
OR title = :secondTitle
```

Usage:

```kotlin
val deleted = dao.deleteByEitherTitle(
    "Draft",
    "Temporary"
)
```

Records matching either title are deleted.

### Delete records using multiple OR conditions

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "priority",
    or = [
        WhereCondition(property = "priority"),
        WhereCondition(property = "priority")
    ]
)
suspend fun deleteAnyPriority(
    first: Int,
    second: Int,
    third: Int
): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE priority = :first
OR priority = :second
OR priority = :third
```

Usage:

```kotlin
val deleted = dao.deleteAnyPriority(1, 2, 3)
```

For multiple equality comparisons against the same property, consider using `IN` instead.

### Combine dynamic and constant predicates

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "completed",
    value = "true",
    and = [
        WhereCondition(
            property = "completedAt",
            operator = WhereOperator.LESS_THAN
        )
    ]
)
suspend fun deleteCompletedBefore(
    cutoff: Long
): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE completed = 1
AND completedAt < :cutoff
```

Usage:

```kotlin
val deleted = dao.deleteCompletedBefore(
    cutoffTimestamp
)
```

Only the dynamic completion-date condition requires a method parameter.

### Combine multiple constant predicates

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "completed",
    value = "true",
    and = [
        WhereCondition(
            property = "priority",
            operator = WhereOperator.LESS_THAN,
            value = "3"
        )
    ]
)
suspend fun deleteLowPriorityCompleted(): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE completed = 1
AND priority < 3
```

No method parameters are required.

### Combine constant predicates and null checks

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "completed",
    value = "true",
    and = [
        WhereCondition(
            property = "completedAt",
            operator = WhereOperator.IS_NULL
        )
    ]
)
suspend fun deleteCompletedWithoutDate(): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE completed = 1
AND completedAt IS NULL
```

This deletes completed records that do not have a completion date.

Neither condition consumes a method parameter.

### Combine AND and OR conditions

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "completed",
    value = "true",
    and = [
        WhereCondition(
            property = "priority",
            operator = WhereOperator.LESS_THAN
        )
    ],
    or = [
        WhereCondition(
            property = "title",
            operator = WhereOperator.LIKE
        )
    ]
)
suspend fun deleteCompletedOrMatching(
    maxPriority: Int,
    pattern: String
): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE (
    (completed = 1 AND priority < :maxPriority)
    OR title LIKE :pattern
)
```

Usage:

```kotlin
val deleted = dao.deleteCompletedOrMatching(
    3,
    "%temporary%"
)
```

This deletes either:

- Completed records whose priority is lower than `3`.
- Records whose title matches the supplied pattern, regardless of completion status or priority.

### Logical grouping

RoomKit combines conditions using the following structure:

```sql
(
    (primary AND condition1 AND condition2)
    OR alternative1
    OR alternative2
)
```

The primary condition and all additional AND conditions form a single group.

Each OR condition is an alternative to that entire group.

**Warning:** Adding an OR condition can significantly broaden the set of records selected for deletion.

Use native Room queries when arbitrary nested logical expressions are required.

---

## 9. Deletion using range conditions

RoomKit does not provide a dedicated `BETWEEN` operator. Range conditions can be expressed using comparison operators and additional AND conditions.

### Delete records within an inclusive range

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "priority",
    operator = WhereOperator.GREATER_THAN_OR_EQUAL,
    and = [
        WhereCondition(
            property = "priority",
            operator = WhereOperator.LESS_THAN_OR_EQUAL
        )
    ]
)
suspend fun deletePriorityRange(
    minimum: Int,
    maximum: Int
): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE priority >= :minimum
AND priority <= :maximum
```

Usage:

```kotlin
val deleted = dao.deletePriorityRange(2, 4)
```

Deletes records whose priority is between `2` and `4`, including both boundaries.

### Delete records within an exclusive range

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "priority",
    operator = WhereOperator.GREATER_THAN,
    and = [
        WhereCondition(
            property = "priority",
            operator = WhereOperator.LESS_THAN
        )
    ]
)
suspend fun deleteExclusivePriorityRange(
    minimum: Int,
    maximum: Int
): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE priority > :minimum
AND priority < :maximum
```

### Delete records outside a range

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "priority",
    operator = WhereOperator.LESS_THAN,
    or = [
        WhereCondition(
            property = "priority",
            operator = WhereOperator.GREATER_THAN
        )
    ]
)
suspend fun deleteOutsidePriorityRange(
    minimum: Int,
    maximum: Int
): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE priority < :minimum
OR priority > :maximum
```

Usage:

```kotlin
val deleted = dao.deleteOutsidePriorityRange(1, 5)
```

Deletes records whose priority is outside the inclusive range from `1` through `5`.

Validate range boundaries before executing destructive operations.

---

## 10. DeleteWhere parameters

| Parameter | Default | Description |
|---|---|---|
| `entity` | Required | Room entity representing the target table. |
| `property` | Required | Persisted Kotlin property used for the primary filtering condition. |
| `operator` | `WhereOperator.EQUAL` | Comparison operator. |
| `and` | `[]` | Additional AND conditions. |
| `or` | `[]` | Additional OR conditions. |
| `value` | Omitted | Optional constant filtering value. |

### Rules

- The target entity must be specified explicitly.
- The primary filtering property must be nonblank.
- Use persisted Kotlin property names rather than SQL column names.
- Dynamic method parameters must match the corresponding property types.
- Method parameters must be non-null.
- Constant predicates and null-check operators do not consume method parameters.
- Additional conditions use `WhereCondition`.
- The return type must be `Int` or `Unit`.
- Sorting, limits, and pagination are not supported.
- Every record matching the complete filtering expression is deleted.

See [Conditions](conditions.md) for supported operators, constant types, and logical grouping.

---

## 11. Parameter binding

Dynamic method parameters are bound in the following order:

1. Primary filtering condition.
2. Additional AND conditions, in declaration order.
3. Additional OR conditions, in declaration order.

Constant predicates and null-check operators are skipped because they do not require method parameters.

For example:

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "completed",
    value = "true",
    and = [
        WhereCondition(
            property = "completedAt",
            operator = WhereOperator.IS_NOT_NULL
        ),
        WhereCondition(
            property = "priority",
            operator = WhereOperator.LESS_THAN
        )
    ],
    or = [
        WhereCondition(
            property = "title",
            operator = WhereOperator.LIKE
        )
    ]
)
suspend fun deleteMatching(
    maxPriority: Int,
    pattern: String
): Int
```

The parameters are bound as follows:

| Condition | Method parameter |
|---|---|
| `completed = true` | None |
| `completedAt IS NOT NULL` | None |
| `priority <` | `maxPriority` |
| `title LIKE` | `pattern` |

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE (
    (
        completed = 1
        AND completedAt IS NOT NULL
        AND priority < :maxPriority
    )
    OR title LIKE :pattern
)
```

### Parameter names

Method parameter names do not need to match entity property names.

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "priority"
)
suspend fun deleteByPriority(
    requestedPriority: Int
): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE priority = :requestedPriority
```

RoomKit uses condition order and parameter types to establish bindings.

---

## 12. Native Room Delete

RoomKit does not replace native Room deletion annotations.

Use Room's `@Delete` annotation when the entity object is already available.

```kotlin
import androidx.room3.Delete
```

### Delete an entity object

```kotlin
@Delete
suspend fun delete(item: TodoEntity)
```

Usage:

```kotlin
dao.delete(item)
```

Room identifies the record to delete using the entity's primary key.

### Delete an entity and return the affected-row count

```kotlin
@Delete
suspend fun delete(item: TodoEntity): Int
```

Usage:

```kotlin
val deleted = dao.delete(item)
```

### Delete multiple entity objects

```kotlin
@Delete
suspend fun deleteItems(
    items: List<TodoEntity>
): Int
```

Usage:

```kotlin
val deleted = dao.deleteItems(selectedTodos)
```

### Delete by entity vs. delete by primary key

Native Room:

```kotlin
@Delete
suspend fun delete(item: TodoEntity): Int
```

RoomKit:

```kotlin
@DeleteById(TodoEntity::class)
suspend fun deleteById(id: Long): Int
```

Use native Room `@Delete` when the entity object is already available.

Use RoomKit `@DeleteById` when only the primary-key value is available.

There is no need to retrieve a complete entity solely for the purpose of deleting it by its primary key.

Both approaches can coexist within the same DAO.

---

## 13. Practical deletion recipes

### Delete a selected record

```kotlin
@DeleteById(TodoEntity::class)
suspend fun deleteById(id: Long): Int
```

Usage:

```kotlin
val deleted = dao.deleteById(selectedId)
```

This is useful when a UI action provides the selected record's identifier.

### Delete multiple selected records

```kotlin
@DeleteByIds(TodoEntity::class)
suspend fun deleteSelected(
    ids: List<Long>
): Int
```

Usage:

```kotlin
val deleted = dao.deleteSelected(selectedIds)
```

This is useful for multi-selection interfaces and bulk deletion actions.

### Clear completed tasks

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "completed",
    value = "true"
)
suspend fun clearCompleted(): Int
```

Usage:

```kotlin
val deleted = dao.clearCompleted()
```

### Remove old completed tasks

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "completed",
    value = "true",
    and = [
        WhereCondition(
            property = "completedAt",
            operator = WhereOperator.LESS_THAN
        )
    ]
)
suspend fun deleteCompletedBefore(
    cutoff: Long
): Int
```

For example, when completion dates are stored as epoch milliseconds:

```kotlin
val retentionMillis =
    30L * 24 * 60 * 60 * 1000

val cutoff =
    System.currentTimeMillis() - retentionMillis

val deleted = dao.deleteCompletedBefore(cutoff)
```

This removes completed tasks older than the specified 30-day retention period.

Ensure that the cutoff value uses the same time representation as the persisted property.

### Delete records except retained identifiers

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "id",
    operator = WhereOperator.NOT_IN
)
suspend fun deleteExcept(
    retainedIds: List<Long>
): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE id NOT IN (:retainedIds)
```

Usage:

```kotlin
val retainedIds = listOf(1L, 2L, 3L)

if (retainedIds.isNotEmpty()) {
    dao.deleteExcept(retainedIds)
}
```

This deletes every record except those whose identifiers appear in the retained collection.

The non-empty check prevents accidental deletion of the entire table when an empty retained collection is not intended.

### Delete records except retained identifiers within a condition

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "completed",
    value = "true",
    and = [
        WhereCondition(
            property = "id",
            operator = WhereOperator.NOT_IN
        )
    ]
)
suspend fun deleteCompletedExcept(
    retainedIds: List<Long>
): Int
```

Equivalent SQL:

```sql
DELETE FROM TodoEntity
WHERE completed = 1
AND id NOT IN (:retainedIds)
```

Usage:

```kotlin
val deleted = dao.deleteCompletedExcept(
    listOf(1L, 2L)
)
```

Only completed records outside the retained collection are deleted.

If the collection is empty, all completed records are deleted, but pending records remain unaffected.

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

// Display the count in a confirmation dialog.
```

After confirmation:

```kotlin
val deleted = dao.deleteCompleted()
```

Keep the filtering conditions consistent between the count and deletion methods.

The earlier count may differ from the deletion result if database contents change between the two operations.

### Observe whether deletion is available

```kotlin
@Exists(
    entity = TodoEntity::class,
    property = "completed",
    value = "true"
)
fun observeCanClearCompleted(): Flow<Boolean>
```

Use the observable result to enable or disable a Clear Completed action.

```kotlin
dao.observeCanClearCompleted().collect { available ->
    // Update the action's enabled state
}
```

Import `kotlinx.coroutines.flow.Flow` when declaring observable queries.

### Observe records after deletion

```kotlin
@SelectAll
fun observeAll(): Flow<List<TodoEntity>>

@DeleteById(TodoEntity::class)
suspend fun deleteById(id: Long): Int
```

Room's observable queries react to relevant database changes.

After a successful deletion, Room invalidates the affected table and active observable queries can emit updated results.

Deletion methods themselves do not need to return a Flow.

---

## 14. Transactions and affected-row counts

RoomKit generates deletion queries that are executed through Room.

Transaction behavior, foreign-key constraints, cascading operations, and database triggers remain governed by Room and SQLite.

### Multiple deletion operations

When multiple deletion operations must succeed or fail together, execute them within an appropriate Room transaction.

For example, an application may need to remove related records from several tables as a single logical operation.

Without a transaction covering the entire operation, an earlier deletion may succeed even if a later deletion fails.

### Foreign-key constraints

Deletion may be rejected when it violates a foreign-key constraint.

When cascading deletion is configured in the database schema, deleting a parent record may also delete related child records.

RoomKit does not introduce or modify foreign-key behavior.

### Database triggers

Existing SQLite triggers may execute additional database operations in response to a deletion.

RoomKit does not change trigger behavior.

### Affected-row counts

Deletion methods returning `Int` report the number of records directly affected by the deletion statement.

The result should not be interpreted as the total number of database changes caused by cascading operations or triggers.

For example, deleting one parent record may also delete several related child records. The returned affected-row count does not necessarily include those additional deletions.

### Database failures

Deletion methods can fail because of database constraints, connection problems, transaction failures, or other Room and SQLite errors.

RoomKit does not replace normal database exception handling.

A return value of `0` indicates that no records were directly deleted. It is not a general indication of database failure.

---

## 15. Safety considerations

Deletion operations permanently remove records unless an application provides its own recovery, backup, or soft-deletion mechanism.

RoomKit validates supported annotation declarations and generates SQL, but it cannot determine whether a valid deletion query reflects the application's intended business rule.

### Empty NOT_IN collections

Consider the following declaration:

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "id",
    operator = WhereOperator.NOT_IN
)
suspend fun deleteExcept(ids: List<Long>): Int
```

Calling:

```kotlin
dao.deleteExcept(emptyList())
```

Deletes every record in the table because an empty `NOT_IN` collection matches every record for that predicate.

Guard the input when an empty collection should not trigger deletion:

```kotlin
if (ids.isNotEmpty()) {
    dao.deleteExcept(ids)
}
```

Alternatively, explicitly reject empty collections at the application boundary:

```kotlin
require(ids.isNotEmpty()) {
    "Retained identifiers must not be empty"
}

dao.deleteExcept(ids)
```

Choose the behavior that matches the application's requirements.

### Empty collection behavior

| Operation | Empty collection behavior |
|---|---|
| `@DeleteByIds` | Deletes no records. |
| `@DeleteWhere` with `IN` | Matches no records for that predicate. |
| `@DeleteWhere` with `NOT_IN` | Matches every record for that predicate. |

Other conditions and logical grouping still apply.

For example, an empty `IN` predicate does not prevent deletion when an alternative OR condition matches records.

### Broad LIKE patterns

Consider the following method:

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "title",
    operator = WhereOperator.LIKE
)
suspend fun deleteMatchingTitles(
    pattern: String
): Int
```

Calling:

```kotlin
dao.deleteMatchingTitles("%")
```

Can delete every record whose title is non-null.

Validate patterns before using them in destructive operations.

### Review OR conditions carefully

Consider the following logical expression:

```sql
(completed = 1 AND priority < 3)
OR title LIKE '%temporary%'
```

A pending record can still be deleted if its title matches the pattern.

An OR condition applies to the entire primary AND group, not only to the immediately preceding condition.

### Review constant predicates carefully

Constant predicates make fixed deletion operations concise:

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "completed",
    value = "true"
)
suspend fun deleteCompleted(): Int
```

However, a valid constant predicate may match many records.

Ensure that the fixed value and comparison operator accurately represent the intended operation.

### Confirm destructive actions

For important user data, consider providing:

- Confirmation dialogs.
- A preview of matching records.
- The number of records expected to be deleted.
- Appropriate backup or recovery mechanisms.
- Undo functionality where supported by the application.

RoomKit does not automatically provide confirmation, undo, or recovery functionality.

### Use soft deletion when recovery is required

If records must remain recoverable, consider storing a deletion status or deletion timestamp instead of physically deleting them.

For example:

```kotlin
val deleted: Boolean = false
```

Use native Room update operations or an appropriate native Room query to implement soft deletion.

RoomKit's deletion annotations perform physical deletion rather than soft deletion.

---

## 16. Common mistakes

### Specifying a DAO instead of an entity

Incorrect:

```kotlin
@DeleteAll(TodoDao::class)
suspend fun deleteAll(): Int
```

Correct:

```kotlin
@DeleteAll(TodoEntity::class)
suspend fun deleteAll(): Int
```

The `entity` parameter must reference a valid Room entity.

### Using an unsupported return type

Incorrect:

```kotlin
@DeleteAll(TodoEntity::class)
suspend fun deleteAll(): Long
```

Correct:

```kotlin
@DeleteAll(TodoEntity::class)
suspend fun deleteAll(): Int
```

Deletion methods support only `Int` and `Unit`.

### Using a nullable return type

Incorrect:

```kotlin
@DeleteById(TodoEntity::class)
suspend fun deleteById(id: Long): Int?
```

Correct:

```kotlin
@DeleteById(TodoEntity::class)
suspend fun deleteById(id: Long): Int
```

When no records match, the affected-row count is `0`, not `null`.

### Declaring a deletion method without suspend

Incorrect:

```kotlin
@DeleteAll(TodoEntity::class)
fun deleteAll(): Int
```

Correct:

```kotlin
@DeleteAll(TodoEntity::class)
suspend fun deleteAll(): Int
```

All RoomKit deletion methods must be suspend methods.

### Using Flow for deletion

Incorrect:

```kotlin
@DeleteAll(TodoEntity::class)
fun deleteAll(): Flow<Int>
```

Correct:

```kotlin
@DeleteAll(TodoEntity::class)
suspend fun deleteAll(): Int
```

Use observable selection, count, or existence queries to observe database changes.

### Declaring parameters for DeleteAll

Incorrect:

```kotlin
@DeleteAll(TodoEntity::class)
suspend fun deleteAll(completed: Boolean): Int
```

Correct:

```kotlin
@DeleteAll(TodoEntity::class)
suspend fun deleteAll(): Int
```

Use `@DeleteWhere` when filtering is required.

### Using an incorrect primary-key type

Assuming `TodoEntity.id` is a `Long`.

Incorrect:

```kotlin
@DeleteById(TodoEntity::class)
suspend fun deleteById(id: Int): Int
```

Correct:

```kotlin
@DeleteById(TodoEntity::class)
suspend fun deleteById(id: Long): Int
```

Primary-key parameter types must match the corresponding entity property types.

### Using nullable primary-key parameters

Incorrect:

```kotlin
@DeleteById(TodoEntity::class)
suspend fun deleteById(id: Long?): Int
```

Correct:

```kotlin
@DeleteById(TodoEntity::class)
suspend fun deleteById(id: Long): Int
```

Primary-key parameters must be non-null.

### Using nullable collection elements

Incorrect:

```kotlin
@DeleteByIds(TodoEntity::class)
suspend fun deleteByIds(
    ids: List<Long?>
): Int
```

Correct:

```kotlin
@DeleteByIds(TodoEntity::class)
suspend fun deleteByIds(
    ids: List<Long>
): Int
```

Both the collection and its elements must be non-null.

### Using DeleteByIds for composite primary keys

Incorrect:

```kotlin
@DeleteByIds(MembershipEntity::class)
suspend fun deleteMemberships(
    keys: List<Pair<Long, String>>
): Int
```

`@DeleteByIds` supports single-column primary keys only.

Use `@DeleteById` for individual composite-key records:

```kotlin
@DeleteById(MembershipEntity::class)
suspend fun deleteMembership(
    userId: Long,
    groupId: String
): Int
```

For bulk composite-key deletion, use an appropriate native Room query or multiple deletion operations within a transaction.

### Using an empty filtering property

Incorrect:

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = ""
)
suspend fun deleteItems(): Int
```

Correct for unfiltered deletion:

```kotlin
@DeleteAll(TodoEntity::class)
suspend fun deleteItems(): Int
```

Correct for filtered deletion:

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "completed",
    value = "true"
)
suspend fun deleteCompleted(): Int
```

`@DeleteWhere` requires a nonblank primary filtering property.

### Omitting a dynamic method parameter

Incorrect:

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "completed"
)
suspend fun deleteByStatus(): Int
```

Correct:

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "completed"
)
suspend fun deleteByStatus(
    completed: Boolean
): Int
```

Dynamic predicates require corresponding method parameters.

### Providing a parameter for a constant predicate

Incorrect:

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "completed",
    value = "true"
)
suspend fun deleteCompleted(
    completed: Boolean
): Int
```

Correct:

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "completed",
    value = "true"
)
suspend fun deleteCompleted(): Int
```

Constant predicates do not consume method parameters.

### Providing a parameter for a null-check operator

Incorrect:

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "completedAt",
    operator = WhereOperator.IS_NULL
)
suspend fun deleteWithoutDate(
    completedAt: Long?
): Int
```

Correct:

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "completedAt",
    operator = WhereOperator.IS_NULL
)
suspend fun deleteWithoutDate(): Int
```

Null-check operators do not consume method parameters.

### Using a database column name instead of a Kotlin property name

Consider the following entity property:

```kotlin
@ColumnInfo(name = "completed_at")
val completedAt: Long?
```

Incorrect:

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "completed_at",
    operator = WhereOperator.IS_NULL
)
suspend fun deleteWithoutDate(): Int
```

Correct:

```kotlin
@DeleteWhere(
    entity = TodoEntity::class,
    property = "completedAt",
    operator = WhereOperator.IS_NULL
)
suspend fun deleteWithoutDate(): Int
```

RoomKit resolves the database column name from the Kotlin property.

---

## 17. Choosing the right deletion annotation

| Requirement | Recommended annotation |
|---|---|
| Delete every record from a table | `@DeleteAll` |
| Delete a record by its primary key | `@DeleteById` |
| Delete a record using a composite primary key | `@DeleteById` |
| Delete multiple records by primary keys | `@DeleteByIds` |
| Delete selected records by identifiers | `@DeleteByIds` |
| Delete records matching a property | `@DeleteWhere` |
| Delete records matching a constant value | `@DeleteWhere` with `value` |
| Delete records matching multiple conditions | `@DeleteWhere` with `and` or `or` |
| Delete records within a range | `@DeleteWhere` with comparison operators |
| Delete records matching a search pattern | `@DeleteWhere` with `LIKE` |
| Delete records matching a collection | `@DeleteWhere` with `IN` |
| Delete records except retained values | `@DeleteWhere` with `NOT_IN` |
| Delete records containing NULL values | `@DeleteWhere` with `IS_NULL` |
| Delete an existing entity object | Native Room `@Delete` |
| Delete multiple entity objects | Native Room `@Delete` |
| Delete records using complex SQL expressions | Native Room `@Query` |
| Implement soft deletion | Native Room update operations or `@Query` |

## 18. General rules

- Declare deletion methods inside an interface annotated with `@RoomKitDao`.
- Methods must be abstract, non-generic, and non-extension methods.
- All deletion methods must be suspend methods.
- Always specify a valid Room entity using the `entity` parameter.
- Use `Int` when the affected-row count is required.
- Use `Unit` when the affected-row count is not required.
- Do not use nullable return types or Flow return types.
- Use `@DeleteAll` for intentional unfiltered deletion.
- Use `@DeleteById` for single-column or composite primary-key deletion.
- Use `@DeleteByIds` for collection-based deletion of single-column primary keys.
- Use `@DeleteWhere` for property-based and conditional deletion.
- Reference persisted Kotlin property names rather than SQL column names.
- Keep dynamic method parameters non-null and compatible with the corresponding property types.
- Bind dynamic parameters in primary, AND, then OR order.
- Do not declare parameters for constant predicates or null-check operators.
- Review empty `NOT_IN` collections carefully.
- Review broad patterns and OR conditions before executing destructive operations.
- Use appropriate transactions when multiple operations must succeed or fail together.
- Remember that affected-row counts do not necessarily include cascaded changes.
- Continue using native Room annotations for entity-based deletion and unsupported SQL operations.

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
| [Sorting and Pagination](sorting-and-pagination.md) | Sort records and retrieve pages of data. |
| [Limitations](limitations.md) | Understand supported and unsupported capabilities. |
| [API Reference](api-reference.md) | Explore public annotation declarations. |
| [AI Integration](ai-integration.md) | Use RoomKit with AI coding assistants. |

RoomKit simplifies common database operations without replacing Room or restricting access to its capabilities.

**Write the intent. Let RoomKit generate the SQL.**