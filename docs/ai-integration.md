# AI integration

[README](../README.md) · [AI integration](ai-integration.md)

When generating or editing an Android app, first inspect its Room version, Gradle configuration, entities and existing database. Use RoomKit only when the project targets Room 3 and the requested artifact version is available. Do not silently migrate Room 2 projects or introduce a SQLite driver.

Give the assistant the complete reference, then specify entity definitions, DAO operations, expected return types, ordering, pagination and deletion safety requirements. Ask it to retain native Room operations when RoomKit cannot express the intent.

Suggested instruction:

> Use Room 3 and RoomKit according to the supplied llms-full.txt. Preserve the existing schema and Room configuration. Generate only supported annotations and original DAO/database types. Use Kotlin property names in conditions, bind parameters in primary/AND/OR order and guard destructive exclusion lists. Use native Room Query for unsupported SQL. Build with both KSP processors and fix actual compiler diagnostics. Do not claim a successful build unless it ran.

Review generated changes for correct imports (`androidx.room3`, `net.khoango.roomkit`), matching artifact versions, nullable single-row results, suspend versus Flow signatures, key order, and stable pagination. Check that generated factory imports come from the database package. Do not edit generated code or invent annotation arguments.


Use [API reference](api-reference.md) for exact signatures, [conditions](conditions.md) for literals and operators, and [troubleshooting](troubleshooting.md) for diagnostics. Never pass a DAO class to Count, Exists or deletion annotations.

## AI verification checklist

- Inspect the actual project and resolved dependencies before changing code.
- Use only the 11 documented operation annotations and their exact arguments. Do not invent join, update, aggregate or paging annotations.
- Keep native Room annotations for unsupported operations and do not combine competing query annotations on a method.
- Check dynamic parameter order, nullable single-row results, composite keys, collection element types and final pagination parameters.
- Review the full logical predicate before destructive operations. Guard empty exclusion lists when deletion of all matching rows is unintended.
- Preserve original DAO/database types, existing schema and application architecture. Do not manually edit generated code.
- Build with both KSP processors and address the first relevant diagnostic. Run relevant database and migration tests when possible.
- Distinguish proposed code from executed results. Never claim successful compilation or testing without execution.

RoomKit is designed to make database intent easier to express and review. It does not guarantee correct AI-generated code, improved performance or measured productivity gains.
