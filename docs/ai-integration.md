# AI integration guide

[README](../README.md) · [Complete reference](../llms-full.txt)

When generating or editing an Android app, first inspect its Room version, Gradle configuration, entities and existing database. Use RoomKit only when the project targets Room 3 and the requested artifact version is available. Do not silently migrate Room 2 projects or introduce a SQLite driver.

Give the assistant the complete reference, then specify entity definitions, DAO operations, expected return types, ordering, pagination and deletion safety requirements. Ask it to retain native Room operations when RoomKit cannot express the intent.

Suggested instruction:

> Use Room 3 and RoomKit according to the supplied llms-full.txt. Preserve the existing schema and Room configuration. Generate only supported annotations and original DAO/database types. Use Kotlin property names in conditions, bind parameters in primary/AND/OR order and guard destructive exclusion lists. Use native Room Query for unsupported SQL. Build with both KSP processors and fix actual compiler diagnostics. Do not claim a successful build unless it ran.

Review generated changes for correct imports (`androidx.room3`, `net.khoango.roomkit`), matching artifact versions, nullable single-row results, suspend versus Flow signatures, key order, and stable pagination. Check that generated factory imports come from the database package. Do not edit generated code or invent annotation arguments.

For evaluation, see [comparison protocol](evaluation.md).


Use [API reference](api-reference.md) for exact signatures, [conditions](conditions.md) for literals and operators, and [troubleshooting](troubleshooting.md) for diagnostics. RC01 lacks constant predicates. Never pass a DAO class to Count, Exists or deletion annotations.
