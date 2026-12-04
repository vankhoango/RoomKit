# Count and Exists

[README](../README.md)

Both require an explicit Room entity because scalar results cannot identify the table. Use `TodoEntity::class`, never `TodoDao::class`. Count returns Long (zero for no matches); Exists returns Boolean (false for no matches). Use suspend for one-shot results or non-suspend Flow for observation.

## Count all

```kotlin
@Count(TodoEntity::class)
suspend fun countAll(): Long
```
Call: `dao.countAll()`.

## Observe count

```kotlin
@Count(TodoEntity::class)
fun observeCount(): Flow<Long>
```
Call: `dao.observeCount()`.

## Count by status

```kotlin
@Count(entity = TodoEntity::class, property = "completed")
suspend fun countByStatus(completed: Boolean): Long
```
Call: `dao.countByStatus(true)`.

## Count completed (RC02 / SNAPSHOT)

```kotlin
@Count(entity = TodoEntity::class, property = "completed", value = "true")
suspend fun countCompleted(): Long
```
Call: `dao.countCompleted()`.

## Any rows

```kotlin
@Exists(TodoEntity::class)
suspend fun hasItems(): Boolean
```
Call: `dao.hasItems()`.

## Check key

```kotlin
@Exists(entity = TodoEntity::class, property = "id")
suspend fun existsById(id: Long): Boolean
```
Call: `dao.existsById(42L)`.

## Observe existence

```kotlin
@Exists(TodoEntity::class)
fun observeHasItems(): Flow<Boolean>
```
Call: `dao.observeHasItems()`.

## Fixed status (RC02 / SNAPSHOT)

```kotlin
@Exists(entity = TodoEntity::class, property = "completed", value = "false")
fun observeHasPending(): Flow<Boolean>
```
Call: `dao.observeHasPending()`.

Both support [conditions](conditions.md). Without a property, omit conditions and parameters.
