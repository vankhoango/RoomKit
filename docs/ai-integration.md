# AI integration guide

[README](../README.md) · [Complete reference](../llms-full.txt)

When generating or editing an Android app, first inspect its Room version, Gradle configuration, entities and existing database. Use RoomKit only when the project targets Room 3 and the requested artifact version is available. Do not silently migrate Room 2 projects or introduce a SQLite driver.

Give the assistant the complete reference, then specify entity definitions, DAO operations, expected return types, ordering, pagination and deletion safety requirements. Ask it to retain native Room operations when RoomKit cannot express the intent.

Suggested instruction:

> Use Room 3 and RoomKit according to the supplied llms-full.txt. Preserve the existing schema and Room configuration. Generate only supported annotations and original DAO/database types. Use Kotlin property names in conditions, bind parameters in primary/AND/OR order and guard destructive exclusion lists. Use native Room Query for unsupported SQL. Build with both KSP processors and fix actual compiler diagnostics. Do not claim a successful build unless it ran.

Review generated changes for correct imports (`androidx.room3`, `net.khoango.roomkit`), matching artifact versions, nullable single-row results, suspend versus Flow signatures, key order, and stable pagination. Check that generated factory imports come from the database package. Do not edit generated code or invent annotation arguments.

For evaluation, see [comparison protocol](evaluation.md).

## Constant predicates (planned 1.0.0-rc02)

All five WHERE-based annotations and `WhereCondition` accept `value: String`. Omit it to bind a method parameter. Constants consume no parameters; dynamic conditions bind in primary, AND, OR order, followed by pagination parameters.

```kotlin
@SelectWhere(property = "completed", value = "true")
suspend fun findCompletedTodos(): List<TodoEntity>
```

Boolean constants use lowercase `true` or `false` and equality/inequality only. Strings (including empty strings) are quoted and apostrophes escaped; control characters are rejected. Byte, Short, Int, Long, Float and Double constants are parsed and range checked; non-finite floating values are rejected. LIKE requires String. IN, NOT_IN, IS_NULL and IS_NOT_NULL do not accept constants. Custom types and raw SQL expressions are unsupported. The reserved NUL sentinel represents omission. Invalid constants produce RK1415. Use care with constant deletion predicates.
