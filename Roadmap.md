# RoomKit Roadmap

> Utility annotations for Android Room
>
> Less boilerplate. Less handwritten SQL. More Kotlin.

Last updated: December 1, 2026

## Project vision

RoomKit simplifies common AndroidX Room queries and deletion operations through compile-time Kotlin annotations. It complements Room rather than replacing it: Room remains responsible for SQL verification, database execution, transactions and reactive invalidation.

### Design principles

- Express common database operations through concise annotations.
- Generate SQL and DAO bridges at compile time using KSP.
- Reuse standard Room annotations such as `@Entity`, `@Insert`, `@Update`, `@Upsert` and `@Delete`.
- Keep generated `_RoomKit` types out of application-facing APIs.
- Avoid unnecessary runtime abstraction and dependencies.
- Prefer clear diagnostics and predictable behavior over excessive API complexity.

## Development status

| Phase | Milestone | Status |
| --- | --- | --- |
| 1 | Core annotation processing | Completed |
| 2 | Database integration | Completed |
| 3 | Query and Delete | In progress: hardening remains |
| 4 | Advanced query capabilities | Proposed |
| 5 | Production readiness | Planned |
| 6 | Public release | Planned |

## Phase 1 — Core annotation processing (completed)

- [x] Establish annotation, processor and sample modules.
- [x] Implement KSP-based DAO processing with `@RoomKitDao`.
- [x] Implement the initial `@SelectAll` annotation.
- [x] Generate Room-compatible DAO interfaces and `@Query` methods.
- [x] Validate generated DAO behavior in the Android sample.

## Phase 2 — Database integration (completed)

- [x] Implement `@RoomKitDatabase`.
- [x] Generate database bridges exposing generated DAOs to Room.
- [x] Generate persistent and in-memory database factories.
- [x] Return original database and DAO types to application code.
- [x] Validate debug and release builds and instrumentation tests.

For a database named `AppDatabase`, RoomKit generates `buildAppDatabase(...)` and `buildInMemoryAppDatabase(...)`. The actual sample module uses `SampleDatabase` and the corresponding factory names.

## Phase 3 — Query and Delete (in progress)

| Step | Feature | Status |
| --- | --- | --- |
| 3.0 | Refactor processor into dedicated components | Completed |
| 3.1 | Enhance `@SelectAll` with sorting and limits | Completed |
| 3.2 | Implement `@SelectById` | Completed |
| 3.3 | Implement `@SelectWhere` | Completed |
| 3.4 | Implement `@Count` | Completed |
| 3.5 | Implement `@Exists` | Completed |
| 3.6 | Implement `@DeleteAll` | Completed |
| 3.7 | Implement `@DeleteById` | Completed |
| 3.8 | Diagnostics, testing and processor hardening | Pending |

### Implemented API

| Annotation | Purpose |
| --- | --- |
| `@SelectAll` | Retrieve all rows, optionally ordered and limited |
| `@SelectById` | Retrieve a nullable entity by its single primary key |
| `@SelectWhere` | Retrieve rows matching parameterized conditions |
| `@Count` | Return total or filtered row counts as `Long` |
| `@Exists` | Return whether matching rows exist as `Boolean` |
| `@DeleteAll` | Delete all rows, returning `Int` or `Unit` |
| `@DeleteById` | Delete a row by its single primary key, returning `Int` or `Unit` |

Selection APIs support the applicable suspend and reactive `Flow` forms; deletion APIs currently require suspend functions. Filtering supports equality, inequality, comparisons, `LIKE`, and additional AND conditions. Entity metadata resolves table and supported column names and single primary keys.

### Validation and documentation

- [x] Debug and release builds reported passing through Phase 3.7.
- [x] Instrumentation regression suite reported passing (41 tests expected from the phase plan).
- [x] README with Room versus RoomKit examples, emphasizing Query and Delete.
- [x] Installation, query, deletion, integration, architecture, testing and limitations guides.
- [x] Public examples use `AppDatabase` and explain generated factories.

### Phase 3.8 — Immediate next milestone

- [ ] 3.8.1 Establish processor compilation test infrastructure; evaluate Gradle TestKit against the current toolchain.
- [ ] 3.8.2 Standardize processor error diagnostics.
- [ ] 3.8.3 Extract shared method validation.
- [ ] 3.8.4 Extract shared primary-key parameter validation.
- [ ] 3.8.5 Add positive and negative compilation tests for all seven query annotations and DAO/database declarations.
- [ ] 3.8.6 Test custom table names, column mappings and primary-key mappings.
- [ ] 3.8.7 Review and improve incremental KSP dependency tracking, including entity-only changes.
- [ ] 3.8.8 Run full regression, clean debug and release validation.

Acceptance criteria: valid declarations generate expected SQL; invalid declarations fail with actionable RoomKit diagnostics; metadata changes regenerate affected outputs; existing APIs and schemas remain compatible; all regression tests pass.

Prerequisite: obtain the latest complete Phase 3.7 project snapshot, including Gradle configuration, source, tests and exported schemas, before changing shared infrastructure.

## Phase 4 — Advanced query capabilities (proposed)

| Feature | Priority | Goal |
| --- | --- | --- |
| `@DeleteWhere` | Very high | Conditional deletion using shared filtering infrastructure |
| `@SelectOne` | High | Retrieve a single matching record |
| `@SelectByIds` | High | Retrieve records by multiple primary keys |
| `@DeleteByIds` | High | Batch deletion by primary keys |
| `IN` / `NOT_IN` | High | Collection-based filtering |
| `IS_NULL` / `IS_NOT_NULL` | High | Nullable column filtering |
| OR conditions | Medium | More flexible condition composition |
| Multiple sorting columns | Medium | More precise ordering |
| Pagination | Medium | Limit and offset support |
| Composite primary keys | Medium | Broader entity compatibility |

Start with `@DeleteWhere`. Require explicit conditions so invalid filtering cannot silently become an unrestricted deletion. Reuse existing resolvers where appropriate. Final annotation signatures, empty collection semantics and condition composition rules must be designed and tested before implementation.

## Phase 5 — Production readiness (planned)

- [ ] Validate persistent database behavior and migrations.
- [ ] Review generated database identity and schema compatibility.
- [ ] Validate R8/minified release builds.
- [ ] Test supported Kotlin, KSP, Room, AGP and Gradle combinations.
- [ ] Review generated builder casts and advanced database configuration limitations.
- [ ] Measure compilation and incremental processing performance.
- [ ] Expand integration and edge-case coverage.
- [ ] Document supported features, compatibility and known limitations.

## Phase 6 — Public release (planned)

Proposed first public release: `0.1.0` (subject to release readiness).

- [ ] Configure GitHub Actions for builds and tests.
- [ ] Configure Maven Central publication for the required library artifacts.
- [ ] Verify publication metadata, licensing, signing and consumer dependency resolution.
- [ ] Finalize installation instructions with actual published coordinates.
- [ ] Create `CHANGELOG.md` and release notes.
- [ ] Review README and API documentation against the release source.
- [ ] Tag and publish the release.
- [ ] Verify installation in an independent consumer project.

## Current limitations and technical debt

- Composite and embedded primary keys are not supported by the current ID-based annotations.
- Filtering and sorting are limited to supported entity properties and operators.
- Compile-time negative tests and incremental dependency tracking require further work.
- Persistent migration compatibility, R8 minification and advanced database configuration need additional validation.
- Publication and external consumer compatibility have not yet been established.

## Next action

Begin Phase 3.8.1 after reviewing the latest project snapshot. Complete processor hardening before expanding the public query API. Keep the roadmap updated as each milestone is implemented and validated.

---

This roadmap records reported project progress and proposed future work. Planned features and release targets are not commitments or currently available APIs. The current checkout and test reports have not been independently audited for this document.
