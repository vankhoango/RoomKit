# Query API reference

[Back to README](../README.md)

All annotations are in `net.khoango.roomkit`. Prefer suspend functions for one-shot reads and non-suspend `Flow` functions for observable reads. Collect flows in a lifecycle-aware coroutine. Room controls invalidation; emissions may repeat and are not a per-write event log.

| Annotation | Arguments and defaults | Recommended return types |
|---|---|---|
| `SelectAll` | `orderBy=""`, `descending=false`, `limit=-1` | List<Entity>, Flow<List<Entity>> |
| `SelectById` | None | Entity?, Flow<Entity?> |
| `SelectWhere` | Required property; operator=EQUAL, and=[], orderBy="", descending=false, limit=-1 | List<Entity>, Flow<List<Entity>> |
| `Count` | Required entity; property="", operator=EQUAL, and=[] | Long, Flow<Long> |
| `Exists` | Required entity; property="", operator=EQUAL, and=[] | Boolean, Flow<Boolean> |

## SelectAll

No method parameters. The entity is inferred from the list element type. MutableList is also recognized by the resolver. Use non-null lists and entities. Sorting uses a Kotlin property name, not a SQL column name. `limit=-1` omits LIMIT; zero returns an empty list; values below -1 are invalid. Descending requires orderBy. Without ORDER BY, row order is unspecified; a limit alone does not guarantee which rows are returned.

## SelectById

Exactly one non-null parameter matching the single supported primary-key type. The name can differ from the entity property. The entity is inferred from the nullable result. A missing row returns null, including in Flow. Composite and embedded keys are unsupported.

```kotlin
@SelectById
fun observeById(id: Long): Flow<JournalEntryEntity?>
```

## SelectWhere

Filters full entities, not arbitrary projections. One parameter per condition in declaration order; the first parameter binds the primary condition and subsequent parameters bind the `and` array. Non-null parameter types must match the property type (ignoring property nullability). Ordinary non-vararg parameter names are required.

| WhereOperator | SQL |
|---|---|
| EQUAL | = |
| NOT_EQUAL | != |
| GREATER_THAN | > |
| GREATER_THAN_OR_EQUAL | >= |
| LESS_THAN | < |
| LESS_THAN_OR_EQUAL | <= |
| LIKE | LIKE |

`WhereCondition(property, operator = WhereOperator.EQUAL)` adds an AND condition. OR, IN, IS NULL and arbitrary expressions are not exposed. SQL NULL comparisons follow SQLite semantics; use native Query for explicit null checks. LIKE requires String; supply `%` or `_` wildcards yourself. Binding prevents the pattern from becoming executable SQL, but does not escape wildcard characters.

```kotlin
@SelectWhere("caption", operator = WhereOperator.LIKE,
    orderBy = "id", descending = true, limit = 5)
fun searchRecent(pattern: String): Flow<List<JournalEntryEntity>>
```

Call `searchRecent("%meeting%")` for a substring pattern. Sorting and limits follow SelectAll conventions.

## Count and Exists

Entity is explicit because the scalar result cannot identify it. Unfiltered methods take no parameters and leave property/operator/and at defaults. Filtered methods use the same condition rules as SelectWhere, without sorting or limit. Count returns 0L on no matches; Exists returns false. Prefer Exists when only presence matters.

```kotlin
@Count(entity = JournalEntryEntity::class, property = "caption")
suspend fun countByCaption(caption: String): Long

@Exists(entity = JournalEntryEntity::class, property = "caption")
fun observeExistsByCaption(caption: String): Flow<Boolean>
```

Generated SQL uses COUNT(*) and EXISTS(SELECT 1 ...), respectively. Room maps the scalar result.

## Side-by-side examples

### SelectAll

**Room**

```kotlin
@Query("SELECT * FROM journal_entries")
fun observeAll(): Flow<List<JournalEntryEntity>>
```

**RoomKit**

```kotlin
@SelectAll
fun observeAll(): Flow<List<JournalEntryEntity>>
```

### SelectAll: sorting and limit

**Room**

```kotlin
@Query("SELECT * FROM journal_entries ORDER BY id DESC LIMIT 5")
fun observeLatestFive(): Flow<List<JournalEntryEntity>>
```

**RoomKit**

```kotlin
@SelectAll(orderBy = "id", descending = true, limit = 5)
fun observeLatestFive(): Flow<List<JournalEntryEntity>>
```

### SelectById

**Room**

```kotlin
@Query("SELECT * FROM journal_entries WHERE id = :id")
suspend fun findById(id: Long): JournalEntryEntity?
```

**RoomKit**

```kotlin
@SelectById
suspend fun findById(id: Long): JournalEntryEntity?
```

### SelectWhere

**Room**

```kotlin
@Query("SELECT * FROM journal_entries WHERE caption = :caption")
fun observeByCaption(caption: String): Flow<List<JournalEntryEntity>>
```

**RoomKit**

```kotlin
@SelectWhere("caption")
fun observeByCaption(caption: String): Flow<List<JournalEntryEntity>>
```

### SelectWhere: range

**Room**

```kotlin
@Query("SELECT * FROM journal_entries WHERE id >= :min AND id <= :max ORDER BY id")
suspend fun findRange(min: Long, max: Long): List<JournalEntryEntity>
```

**RoomKit**

```kotlin
@SelectWhere("id", operator = WhereOperator.GREATER_THAN_OR_EQUAL,
    and = [WhereCondition("id", WhereOperator.LESS_THAN_OR_EQUAL)], orderBy = "id")
suspend fun findRange(min: Long, max: Long): List<JournalEntryEntity>
```

### Count

**Room**

```kotlin
@Query("SELECT COUNT(*) FROM journal_entries")
suspend fun countAll(): Long
```

**RoomKit**

```kotlin
@Count(entity = JournalEntryEntity::class)
suspend fun countAll(): Long
```

### Exists

**Room**

```kotlin
@Query("SELECT EXISTS(SELECT 1 FROM journal_entries WHERE id = :id)")
suspend fun existsById(id: Long): Boolean
```

**RoomKit**

```kotlin
@Exists(entity = JournalEntryEntity::class, property = "id")
suspend fun existsById(id: Long): Boolean
```

