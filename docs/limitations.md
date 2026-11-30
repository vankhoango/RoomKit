# Limitations and roadmap

[Back to README](../README.md)

## Current scope (Phase 3.7)

Seven query annotations: SelectAll, SelectById, SelectWhere, Count, Exists, DeleteAll, DeleteById. Native Room remains the escape hatch for advanced queries. No separate runtime engine, no claimed performance improvement, no published artifact coordinates assumed.

Unsupported convenience features include composite/embedded primary keys, arbitrary projections and joins, OR/IN/IS NULL predicates, dynamic sorting or limits, DeleteWhere and bulk deletion by IDs. Use native Room APIs for these. Property names are strings, so renaming a property may require updating annotation arguments. Entity metadata resolution reduces SQL naming duplication but does not eliminate migration work.

## Known engineering debt

- Compile-time negative tests and consistent diagnostics are pending; SelectAll validation is less strict than newer handlers.
- Incremental KSP entity dependencies require review; clean rebuild after entity metadata changes if necessary.
- Database factory builder uses an unchecked cast internally.
- Persistent database migration compatibility, advanced database features, R8 minification and broader custom mapping tests are not established by the current sample suite.
- Avoid backticks in identifiers; identifier handling is not yet uniform across handlers.

## Next milestone: Phase 3.8

Establish compilation tests, standardize diagnostics, extract shared validation, expand mapping coverage, improve incremental dependencies and rerun regressions. These are planned tasks, not delivered features. Treat this version as a development preview and validate against your own schema and workload before production use.
