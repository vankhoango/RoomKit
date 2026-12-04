# Selection

[README](../README.md)

Examples use the TodoEntity defined in the Integration section. Paste methods inside the `@RoomKitDao` interface; import `net.khoango.roomkit.*` and `kotlinx.coroutines.flow.Flow`. All RoomKit annotations are in `net.khoango.roomkit`.

| Annotation | One-shot result (suspend) | Observable result (non-suspend) |
|---|---|---|
| SelectAll, SelectWhere, SelectByIds | List<Entity> | Flow<List<Entity>> |
| SelectOne, SelectById | Entity? | Flow<Entity?> |
| Count | Long | Flow<Long> |
| Exists | Boolean | Flow<Boolean> |

Use abstract, non-generic, non-extension DAO methods and non-null parameters. Entity reads infer the entity from the result; scalar queries require `entity`. Missing single rows return null; empty lists are empty, counts zero and existence false.

```kotlin
@SelectAll
fun observeAll(): Flow<List<TodoEntity>>

@SelectOne(orderBy = "id", descending = true)
suspend fun latest(): TodoEntity?

@SelectById
suspend fun find(id: Long): TodoEntity?

@SelectByIds
suspend fun findMany(ids: List<Long>): List<TodoEntity>

@SelectWhere("title")
fun observeCaption(title: String): Flow<List<TodoEntity>>

@Count(entity = TodoEntity::class)
suspend fun count(): Long

@Exists(entity = TodoEntity::class, property = "id")
suspend fun exists(id: Long): Boolean
```

## Primary keys

SelectById takes one non-null parameter per primary-key component, in declared key order, with matching types. SelectByIds takes one non-null List, Set or Collection of non-null keys; only single-column keys are supported for bulk operations. Empty input matches nothing. Bulk reads do not guarantee input order.


## Selection recipes

### All rows, once

```kotlin
@SelectAll
suspend fun getAll(): List<TodoEntity>
```
Call: `dao.getAll()`.

### Observe all rows

```kotlin
@SelectAll
fun observeTodos(): Flow<List<TodoEntity>>
```
Call: `dao.observeTodos().collect { items -> /* render items */ }`.

### Find one by key

```kotlin
@SelectById
suspend fun findById(id: Long): TodoEntity?
```
Call: `dao.findById(42L)`.

### Find several keys

```kotlin
@SelectByIds
suspend fun findByIds(ids: Set<Long>): List<TodoEntity>
```
Call: `dao.findByIds(setOf(1L, 2L))`.

### Latest matching row

```kotlin
@SelectOne(property = "completed", orderBy = "id", descending = true)
suspend fun latestByStatus(completed: Boolean): TodoEntity?
```
Call: `dao.latestByStatus(true)`.

### Filter by status

```kotlin
@SelectWhere(property = "completed")
suspend fun byStatus(completed: Boolean): List<TodoEntity>
```
Call: `dao.byStatus(true)`.

### Observe matching rows

```kotlin
@SelectWhere(property = "completed")
fun observeByStatus(completed: Boolean): Flow<List<TodoEntity>>
```
Call: `dao.observeByStatus(false)`.

### Fixed status

```kotlin
@SelectWhere(property = "completed", value = "true")
suspend fun completedTodos(): List<TodoEntity>
```
Call: `dao.completedTodos()`.

For composite keys, an entity with `@Entity(primaryKeys = ["userId", "groupId"])` and non-null `Long` and `String` key properties uses `@SelectById suspend fun find(userId: Long, groupId: String): MembershipEntity?`.

## Conditions and operators
See [conditions](conditions.md) for all operators and binding rules.

## Sorting and pagination
See [sorting and pagination](sorting-and-pagination.md).

## Constant predicates
See [Conditions and operators](conditions.md) for constant predicate restrictions.

For scalar results see [Count and Exists](count-and-exists.md).
