# Query reference

[README](../README.md)

Examples use the JournalEntryEntity from the README. All RoomKit annotations are in `net.khoango.roomkit`.

| Annotation | One-shot result (suspend) | Observable result (non-suspend) |
|---|---|---|
| SelectAll, SelectWhere, SelectByIds | List<Entity> | Flow<List<Entity>> |
| SelectOne, SelectById | Entity? | Flow<Entity?> |
| Count | Long | Flow<Long> |
| Exists | Boolean | Flow<Boolean> |

Use abstract, non-generic, non-extension DAO methods and non-null parameters. Entity reads infer the entity from the result; scalar queries require `entity`. Missing single rows return null; empty lists are empty, counts zero and existence false.

```kotlin
@SelectAll
fun observeAll(): Flow<List<JournalEntryEntity>>

@SelectOne(orderBy = "id", descending = true)
suspend fun latest(): JournalEntryEntity?

@SelectById
suspend fun find(id: Long): JournalEntryEntity?

@SelectByIds
suspend fun findMany(ids: List<Long>): List<JournalEntryEntity>

@SelectWhere("caption")
fun observeCaption(caption: String): Flow<List<JournalEntryEntity>>

@Count(entity = JournalEntryEntity::class)
suspend fun count(): Long

@Exists(entity = JournalEntryEntity::class, property = "id")
suspend fun exists(id: Long): Boolean
```

## Primary keys

SelectById takes one non-null parameter per primary-key component, in declared key order, with matching types. SelectByIds takes one non-null List, Set or Collection of non-null keys; only single-column keys are supported for bulk operations. Empty input matches nothing. Bulk reads do not guarantee input order.

## Conditions

SelectWhere requires `property`; SelectOne, Count and Exists allow an empty property for unfiltered queries (no conditions or filter parameters). DeleteWhere requires a property. All five accept `operator = EQUAL`, `and = []`, `or = []`.

| WhereOperator | SQL / parameter |
|---|---|
| EQUAL, NOT_EQUAL | =, != / matching property type |
| GREATER_THAN, GREATER_THAN_OR_EQUAL | >, >= / matching property type |
| LESS_THAN, LESS_THAN_OR_EQUAL | <, <= / matching property type |
| LIKE | LIKE / String pattern with caller-supplied wildcards |
| IN, NOT_IN | IN, NOT IN / List, Set or Collection of matching non-null elements |
| IS_NULL, IS_NOT_NULL | IS NULL, IS NOT NULL / no parameter |

Use persisted Kotlin property names, not SQL column names. Bind parameters in primary, AND, then OR order, skipping null-check conditions. Scalar parameters must be non-null and match the property type ignoring property nullability. OR alternatives apply to the entire primary AND group: `(primary AND extra) OR alternative`. Arbitrary nested expressions require native SQL.

```kotlin
@SelectWhere("caption", and = [WhereCondition("id", WhereOperator.GREATER_THAN)],
    or = [WhereCondition("note", WhereOperator.IS_NULL)])
suspend fun alternatives(caption: String, minId: Long): List<JournalEntryEntity>

@SelectWhere("caption", operator = WhereOperator.IN)
suspend fun matching(captions: List<String>): List<JournalEntryEntity>
```

Empty IN matches nothing; empty NOT_IN matches every row for that predicate. Other conditions still apply. SQL NULL semantics remain unchanged.

## Sorting and pagination

SelectAll, SelectWhere and SelectOne accept `orderBy = ""`, `descending = false`, `sort = []`. Use either single-property sorting or `sort = [SortCondition("caption"), SortCondition("id", true)]`, not both. Descending requires a property. Avoid duplicate sort columns. Without sorting, order and SelectOne row choice are unspecified.

SelectAll and SelectWhere also accept `limit = -1`, `offset = 0`, `paginated = false`. -1 omits LIMIT, zero returns no rows, lower values are invalid. Positive static offset requires a static limit and sorting. Dynamic pagination requires sorting and two final non-null Int parameters (limit then offset); do not combine with static limit/offset. Validate dynamic values in the app and use a unique tie-breaker for stable pages.

```kotlin
@SelectAll(orderBy = "id", limit = 20, offset = 20)
suspend fun secondPage(): List<JournalEntryEntity>

@SelectWhere("caption", orderBy = "id", paginated = true)
suspend fun page(caption: String, limit: Int, offset: Int): List<JournalEntryEntity>
```

SelectOne always selects at most one row. Room controls Flow invalidation; emissions are not a per-write event log.

## Constant predicates (planned 1.0.0-rc02)

All five WHERE-based annotations and `WhereCondition` accept `value: String`. Omit it to bind a method parameter. Constants consume no parameters; dynamic conditions bind in primary, AND, OR order, followed by pagination parameters.

```kotlin
@SelectWhere(property = "completed", value = "true")
suspend fun findCompletedTodos(): List<TodoEntity>
```

Boolean constants use lowercase `true` or `false` and equality/inequality only. Strings (including empty strings) are quoted and apostrophes escaped; control characters are rejected. Byte, Short, Int, Long, Float and Double constants are parsed and range checked; non-finite floating values are rejected. LIKE requires String. IN, NOT_IN, IS_NULL and IS_NOT_NULL do not accept constants. Custom types and raw SQL expressions are unsupported. The reserved NUL sentinel represents omission. Invalid constants produce RK1415. Use care with constant deletion predicates.
