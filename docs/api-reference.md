# API reference

[README](../README.md)

The following public declarations describe the RoomKit 1.0.0-rc03 API. All types belong to `net.khoango.roomkit`. See [queries](query.md), [scalar queries](count-and-exists.md), [deletion](delete.md), [conditions](conditions.md), [sorting](sorting-and-pagination.md) and [integration](integration.md) for usage and restrictions.

## Count

```kotlin
package net.khoango.roomkit

import kotlin.reflect.KClass

/** Counts rows in a Room entity table, optionally filtered by AND/OR conditions.
 * Supports suspend Long and non-suspend Flow<Long> results.
 * An empty property means no filtering and requires zero parameters.
 */
// OR alternatives follow the primary AND group; parameters bind primary, AND, then OR.
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class Count(
    val entity: KClass<*>,
    val property: String = "",
    val operator: WhereOperator = WhereOperator.EQUAL,
    val and: Array<WhereCondition> = [],
    val or: Array<WhereCondition> = [],
    /** Constant predicate literal; omitted values bind a method parameter. */
    val value: String = "\u0000",
)
```

## DeleteAll

```kotlin
package net.khoango.roomkit

import kotlin.reflect.KClass

/** Deletes every row in the specified entity table.
 * Supports parameterless suspend methods returning Int or Unit.
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class DeleteAll(val entity: KClass<*>)
```

## DeleteById

```kotlin
package net.khoango.roomkit

import kotlin.reflect.KClass

/** Deletes a row by its single-column or composite primary key.
 * Supports suspend methods with one non-null parameter per key component, in key order, returning Int or Unit.
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class DeleteById(val entity: KClass<*>)
```

## DeleteByIds

```kotlin
package net.khoango.roomkit

import kotlin.reflect.KClass

/** Deletes rows matching a collection of single-column primary keys. Empty collections delete nothing. */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class DeleteByIds(val entity: KClass<*>)
```

## DeleteWhere

```kotlin
package net.khoango.roomkit

import kotlin.reflect.KClass

/** Deletes matching rows. Dynamic conditions bind parameters in primary, AND, OR order, skipping constants and null checks.
 * Requires a non-empty property and a suspend method returning Int or Unit.
 */
// OR alternatives follow the primary AND group; parameters bind primary, AND, then OR.
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class DeleteWhere(
    val entity: KClass<*>,
    val property: String,
    val operator: WhereOperator = WhereOperator.EQUAL,
    val and: Array<WhereCondition> = [],
    val or: Array<WhereCondition> = [],
    /** Constant predicate literal; omitted values bind a method parameter. */
    val value: String = "\u0000",
)
```

## Exists

```kotlin
package net.khoango.roomkit

import kotlin.reflect.KClass

/** Checks whether at least one row matches, optionally filtered by AND/OR conditions.
 * Supports suspend Boolean and non-suspend Flow<Boolean> results.
 * An empty property means no filtering and requires zero parameters.
 */
// OR alternatives follow the primary AND group; parameters bind primary, AND, then OR.
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class Exists(
    val entity: KClass<*>,
    val property: String = "",
    val operator: WhereOperator = WhereOperator.EQUAL,
    val and: Array<WhereCondition> = [],
    val or: Array<WhereCondition> = [],
    /** Constant predicate literal; omitted values bind a method parameter. */
    val value: String = "\u0000",
)
```

## RoomKitDao

```kotlin
package net.khoango.roomkit

/**
 * Marks an interface whose RoomKit methods should be converted into a Room DAO.
 *
 * KSP generates a sibling interface named `<OriginalName>_RoomKit` annotated with
 * Room's `@Dao`. The generated interface overrides each RoomKit method with the
 * corresponding Room annotation.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.BINARY)
public annotation class RoomKitDao
```

## RoomKitDatabase

```kotlin
package net.khoango.roomkit

import kotlin.reflect.KClass

/**
 * Marks a database declaration for RoomKit code generation.
 *
 * RoomKit generates a Room-compatible database subclass
 * that connects developer-defined DAOs to generated DAOs.
 *
 * @property entities The entities included in the database.
 * @property version The database schema version.
 * @property exportSchema Whether Room should export the database schema.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class RoomKitDatabase(
    val entities: Array<KClass<*>>,
    val version: Int,
    val exportSchema: Boolean = true
)
```

## SelectAll

```kotlin
package net.khoango.roomkit

/** Selects full entity rows with optional sorting and pagination. */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class SelectAll(
    val orderBy: String = "",
    val descending: Boolean = false,
    val limit: Int = -1,
    val sort: Array<SortCondition> = [],
    val offset: Int = 0,
    val paginated: Boolean = false,
)
```

## SelectById

```kotlin
package net.khoango.roomkit

/** Selects a nullable entity by its single-column or composite primary key, in declared key order. */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class SelectById
```

## SelectByIds

```kotlin
package net.khoango.roomkit

/** Selects rows by a collection of single-column primary keys. Empty collections match nothing. */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class SelectByIds
```

## SelectOne

```kotlin
package net.khoango.roomkit

/** Selects at most one row. Without sorting, row selection is unspecified. */
// OR alternatives follow the primary AND group; parameters bind primary, AND, then OR.
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class SelectOne(
    val property: String = "",
    val operator: WhereOperator = WhereOperator.EQUAL,
    val and: Array<WhereCondition> = [],
    val orderBy: String = "",
    val descending: Boolean = false,
    val or: Array<WhereCondition> = [],
    val sort: Array<SortCondition> = [],
    /** Constant predicate literal; omitted values bind a method parameter. */
    val value: String = "\u0000",
)
```

## SelectWhere

```kotlin
package net.khoango.roomkit

/** Filters persisted properties. Dynamic conditions bind parameters in primary, AND, OR order, skipping constants and null checks. */
// OR alternatives follow the primary AND group; parameters bind primary, AND, then OR.
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class SelectWhere(
    val property: String,
    val operator: WhereOperator = WhereOperator.EQUAL,
    val and: Array<WhereCondition> = [],
    val orderBy: String = "",
    val descending: Boolean = false,
    val limit: Int = -1,
    val or: Array<WhereCondition> = [],
    val sort: Array<SortCondition> = [],
    val offset: Int = 0,
    val paginated: Boolean = false,
    /** Constant predicate literal; omitted values bind a method parameter. */
    val value: String = "\u0000",
)
```

## SortCondition

```kotlin
package net.khoango.roomkit

/** Sort by a persisted Kotlin property, in declaration order. */
@Target(AnnotationTarget.ANNOTATION_CLASS)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class SortCondition(val property: String, val descending: Boolean = false)
```

## WhereCondition

```kotlin
package net.khoango.roomkit

/** An additional AND or OR condition. Dynamic predicates bind the next parameter; constants and null checks consume none. */
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.ANNOTATION_CLASS)
public annotation class WhereCondition(
    val property: String,
    val operator: WhereOperator = WhereOperator.EQUAL,
    /** Constant predicate literal; omitted values bind a method parameter. */
    val value: String = "\u0000",
)
```

## WhereOperator

```kotlin
package net.khoango.roomkit

public enum class WhereOperator {
    EQUAL, NOT_EQUAL, GREATER_THAN, GREATER_THAN_OR_EQUAL,
    LESS_THAN, LESS_THAN_OR_EQUAL, LIKE,
    IN,
    /** Empty collections match every row for this predicate; other conditions still apply. Use care with deletion queries. */
    NOT_IN,
    IS_NULL,
    IS_NOT_NULL,
}
```
