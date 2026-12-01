# Phase 4 query regression baseline

All 11 query annotations remain supported. WHERE binding order is primary, AND, OR, skipping NULL checks. Dynamic pagination consumes the last two Int parameters. Sorting uses declaration order. Composite key binding follows Entity.primaryKeys order; bulk key operations require a single key.

## Safety and limitations

- Empty IN matches nothing; empty NOT IN may match all rows, including deletion.
- Negative dynamic limit means unlimited in SQLite; validate inputs at the caller.
- Use a unique sorting tie-breaker for pagination.
- Embedded keys, composite bulk keys, arbitrary nested groups and automatic batching are unsupported.
- Sample database version 3 requires migrations for existing persistent databases; Phase 5 addresses this.

## Validation

Run processor tests, clean debug and Android test assembly, connected instrumentation tests and release assembly. Expected totals: 101 processor tests and 93 instrumentation tests. The new tests exercise combined query generation, incremental composite key order changes, continuous Flow collection and deletion safety.
