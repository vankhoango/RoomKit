# Phase 5.7.4 — Room 3 database factory adaptation

Keep Room 3.0.3 and all public factory signatures. The generated private configuration extension accepts and returns the actual generated database builder. Both factories delegate default driver selection to Room, invoke the public configuration callback exactly once, then build using the original typed builder. The invariant public Builder<OriginalDatabase> receiver still requires one unchecked cast; this is not a proof of complete type safety. Do not expose generated database types in public signatures.

Two instrumentation tests cover persistent close/reopen and configuration invocation with a custom driver. The persistent test uses a unique database name and cleans it up. This is not a Room 2-to-3 schema migration test. Existing custom-driver query tests do not independently prove driver identity.

Expected: 101 processor tests, 98 instrumentation tests (5 factory tests), 199 total. Run the full regression and release build. No dependency or schema version changes.
