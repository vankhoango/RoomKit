# Limitations

[README](../README.md)

RoomKit is a compile-time extension for AndroidX Room 3, designed to simplify common database operations through declarative annotations.

RoomKit intentionally focuses on frequently used query patterns rather than attempting to represent every possible SQL operation through annotations.

Native Room remains available for operations that require greater flexibility or more complex SQL.

## 1. Room compatibility

- RoomKit targets AndroidX Room 3.
- Room 2 is not supported.
- Both Room and RoomKit require their respective KSP processors.
- Compatibility outside the documented version baseline is not guaranteed.
- RoomKit does not introduce a separate database engine or require a separate SQLite driver.

See [Installation](installation.md) for dependency and compatibility requirements.

## 2. Query capabilities

RoomKit supports common full-entity selection, scalar count and existence queries, and deletion operations.

Use native Room for operations such as:

- JOIN queries.
- Partial entity projections.
- Custom result mappings.
- Relationship queries.
- Subqueries and common table expressions.
- GROUP BY and HAVING.
- DISTINCT queries.
- Aggregate functions other than the supported row count.
- Calculated columns and arbitrary SQL expressions.
- UNION and other compound queries.
- Window functions.
- Custom INSERT and UPDATE queries.

Native Room annotations can coexist with RoomKit annotations within the same DAO.

## 3. Entity properties

RoomKit annotations reference persisted Kotlin entity property names rather than SQL column names.

The following are not general-purpose RoomKit filtering or sorting targets:

- Embedded properties.
- Relationship properties.
- Ignored properties.
- Transient properties.
- Properties without backing fields.
- Non-persisted properties.

Avoid database identifiers containing backticks.

Property names supplied through annotations are strings. Renaming an entity property may require updating the corresponding annotation declarations.

RoomKit validates supported property references at compile time, but developers should not assume that IDE refactoring automatically updates annotation string values.

## 4. Filtering conditions

RoomKit supports a predefined set of comparison operators through `WhereOperator`.

Additional conditions can be expressed using the `and` and `or` parameters.

Conditions follow this logical structure:

```sql
(
    (primary AND condition1 AND condition2)
    OR alternative1
    OR alternative2
)
```

Arbitrary nested logical expressions are not supported.

RoomKit does not provide a general-purpose SQL expression language or a runtime query-building DSL.

Use native Room queries when more complex filtering expressions are required.

See [Conditions](conditions.md).

## 5. Constant predicates

Constant predicates allow filtering values to be declared directly in annotations.

Supported constant types include:

- String.
- Boolean.
- Byte.
- Short.
- Int.
- Long.
- Float.
- Double.

The following restrictions apply:

- Boolean constants must use lowercase `true` or `false`.
- Boolean constants support equality and inequality comparisons only.
- Numeric constants must be valid for the corresponding property type.
- Non-finite floating-point constants are not supported.
- String constants containing control characters are not supported.
- Custom property types are not supported as constant literals.
- Raw SQL expressions are not supported as constant values.
- `IN` and `NOT_IN` do not support constant predicates.
- `IS_NULL` and `IS_NOT_NULL` do not accept constant values.

Constant predicates are defined at compile time. Use dynamic predicates when filtering values must be supplied at runtime.

See [Conditions](conditions.md).

## 6. Primary keys

RoomKit supports single-column and composite primary keys for:

- `@SelectById`
- `@DeleteById`

Composite primary-key parameters must follow the declared primary-key order and match the corresponding property types.

When multiple key components have the same type, RoomKit cannot determine whether their values have been supplied in the intended order.

The following annotations support single-column primary keys only:

- `@SelectByIds`
- `@DeleteByIds`

Bulk operations involving composite primary keys require native Room queries or individual key operations.

## 7. Collection parameters

Collection-based queries support:

- `List<T>`
- `Set<T>`
- `Collection<T>`

Collections and their elements must be non-null and use the appropriate property or primary-key type.

RoomKit does not automatically split large collections into multiple queries.

SQLite and Room parameter binding limits still apply.

Applications are responsible for batching large inputs when necessary.

## 8. Sorting

RoomKit supports sorting by one or more persisted entity properties.

The following sorting operations are not supported directly:

- Runtime-selected sorting properties.
- Runtime-selected sorting directions.
- Sorting by arbitrary SQL expressions.
- Sorting by calculated values.
- Custom collation expressions.
- Explicit NULL ordering expressions.
- Sorting by aggregated results.

Sorting properties and directions are defined at compile time.

Applications requiring runtime sorting can declare multiple DAO methods or use appropriate native Room queries.

Without explicit sorting, result ordering is unspecified.

See [Sorting and Pagination](sorting-and-pagination.md).

## 9. Pagination

RoomKit supports static and dynamic pagination through SQL LIMIT and OFFSET.

The following restrictions apply:

- Dynamic pagination requires explicit sorting.
- Positive static offsets require explicit sorting and a static limit.
- Dynamic pagination cannot be combined with non-default static limits or offsets.
- Dynamic pagination requires two final non-null `Int` parameters representing the limit and offset.
- Applications must validate runtime pagination values.

RoomKit does not automatically provide:

- PagingSource generation.
- Paging 3 integration.
- Page loading and refresh management.
- Automatic page-size selection.
- Automatic total-count calculation.
- General-purpose cursor-based pagination.

Simple keyset pagination can be expressed using comparison conditions and limits.

Deterministic ordering requires sufficient sorting properties to uniquely order records, such as a primary-key tie-breaker.

Even with deterministic ordering, database changes between page requests can cause records to move between pages.

See [Sorting and Pagination](sorting-and-pagination.md).

## 10. Method signatures and return types

RoomKit query methods must follow the supported method signature requirements.

| Operation | One-shot result | Observable result |
|---|---|---|
| Select multiple records | `List<Entity>` | `Flow<List<Entity>>` |
| Select one record | `Entity?` | `Flow<Entity?>` |
| Count records | `Long` | `Flow<Long>` |
| Check existence | `Boolean` | `Flow<Boolean>` |
| Delete records | `Int` or `Unit` | Not supported |

One-shot methods must be suspend methods.

Observable methods must be non-suspend methods.

RoomKit does not automatically generate arbitrary DTO mappings, custom result wrappers, or unsupported reactive return types.

Use native Room when a different supported query signature is required.

See [API Reference](api-reference.md).

## 11. Observable queries

RoomKit uses Room's existing observable query mechanism.

RoomKit does not introduce an independent observation or database invalidation system.

Flow emissions represent query results and should not be interpreted as a per-write database event log.

Multiple independent observable queries are not guaranteed to emit results representing the same database snapshot.

Applications are responsible for lifecycle management, coroutine scopes, state management, and consistency requirements.

## 12. Deletion safety

RoomKit validates deletion declarations at compile time, but it cannot determine whether a valid deletion query represents the application's intended business rule.

Developers must pay particular attention to:

- Unfiltered `@DeleteAll` operations.
- Empty collections used with `NOT_IN`.
- Broad `LIKE` patterns.
- Constant deletion predicates.
- OR conditions that broaden the matching result.

An empty `NOT_IN` collection matches every record for that predicate. If no other condition restricts the deletion, every record in the table is deleted.

RoomKit does not automatically provide deletion confirmation, soft deletion, undo, backups, or data recovery.

Affected-row counts do not necessarily include additional changes caused by foreign-key cascades or database triggers.

See [Delete Reference](delete.md).

## 13. Database management

RoomKit does not replace Room's database management capabilities.

Applications remain responsible for:

- Database schema design.
- Schema versioning.
- Schema export.
- Database migrations.
- Type converters.
- Foreign-key constraints.
- Database indexes.
- Transaction boundaries.
- Database configuration.
- Database lifecycle management.
- Data validation and application authorization.

Existing database migrations should be tested before adopting RoomKit in an established application.

RoomKit does not automatically migrate an existing database from Room 2 to Room 3.

See [Integration](integration.md).

## 14. Performance

RoomKit generates standard SQL queries that are executed by Room and SQLite.

RoomKit does not introduce:

- A separate query execution engine.
- A separate caching layer.
- Automatic index generation.
- Automatic query optimization.
- Automatic collection batching.

Query performance depends on database structure, indexes, query conditions, sorting, result size, and SQLite's query planner.

RoomKit does not guarantee improved runtime performance compared with equivalent native Room queries.

Its primary benefits are reduced repetitive SQL, declarative query definitions, compile-time validation, and improved code readability.

## 15. Compile-time validation

RoomKit validates supported annotation configurations, property references, parameter types, return types, and query requirements during compilation.

Room performs its own validation of the generated Room queries.

Successful compilation does not guarantee that a query implements the application's intended business logic.

Developers remain responsible for testing query behavior, boundary conditions, destructive operations, database migrations, and application-specific requirements.

## When to use native Room

Use RoomKit for common database operations that can be clearly expressed through its supported annotations.

Use native Room when the required operation exceeds those capabilities.

RoomKit and Room are designed to work together. Developers do not need to choose one exclusively.

RoomKit simplifies common operations without restricting access to the full capabilities of Room.

## Related documentation

| Documentation | Description |
|---|---|
| [Tutorial](tutorial.md) | Getting Started with RoomKit. |
| [Installation](installation.md) | Room and RoomKit Installation. |
| [Integration](integration.md) | Integrate RoomKit into real-world applications. |
| [Queries](query.md) | Explore all selection annotations. |
| [Conditions](conditions.md) | Use comparison operators, constants, AND, and OR conditions. |
| [Count and Exists](count-and-exists.md) | Explore scalar and observable queries. |
| [Deletions](delete.md) | Explore supported deletion operations. |
| [Sorting and Pagination](sorting-and-pagination.md) | Sort records and retrieve pages of data. |
| [API Reference](api-reference.md) | Explore public annotation declarations. |
| [AI Integration](ai-integration.md) | Use RoomKit with AI coding assistants. |

RoomKit simplifies common database operations without replacing Room or restricting access to its capabilities.

**Write the intent. Let RoomKit generate the SQL.**