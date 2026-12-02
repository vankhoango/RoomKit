# Room 3 migration (5.7.3)

Target Room 3.0.3 only. Keep RoomKit 1.0.0-SNAPSHOT, Kotlin/KSP/AGP and explicit bundled SQLite dependency unchanged initially. Gradle must resolve compatible SQLite versions. Remove Room KTX; migrate Room imports, generated annotation strings and fixture dependencies. Existing Android class-token Room builders are retained pending validation.

Run processor tests, sample debug and test APK builds, dependency inspection and full instrumentation regression. Expected baseline: 101 compilation and 96 instrumentation tests. No database version bump or schema migration is included. Persistent schema compatibility, release shrinking and public documentation remain later milestones.

## Phase 6.6.2 update

The initial bundled driver requirement was removed. RoomKit now delegates driver selection to Room and declares no SQLite dependency.
