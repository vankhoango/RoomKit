# Limitations

[README](../README.md)

RoomKit targets Room 3 and common full-entity SELECT, scalar count/existence and DELETE queries. Use native Room for joins, projections, arbitrary expressions, dynamic sort columns, PagingSource and other unsupported convenience operations.

- Use supported persisted properties; embedded, relation, ignored, transient and non-backed properties are not general RoomKit filter targets. Avoid identifiers containing backticks.
- Property names in annotations are strings and may need updating after refactoring.
- Composite keys work for single-row key operations, not bulk key collections. Same-type key parameters must be supplied in declared order.
- Collection queries do not automatically batch large inputs. Respect SQLite binding limits.
- Pagination is LIMIT/OFFSET, not Paging 3 integration. Stable ordering requires a tie-breaker.
- RoomKit does not replace schema migrations, transaction design or application authorization. Test existing database migrations before adoption.
- No independent runtime engine or performance improvement is promised. Compatibility beyond the documented project baseline requires testing.
