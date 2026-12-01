# Phase 5.7.5 — Room 3 generation regression

Run `:roomkit-processor:test` (one new JVM TestKit test), then
`:roomkit-sample:verifyRoomKitRoom3Generation`. The latter depends on the real
Android debug build and checks four RoomKit-generated Kotlin files. It is an
explicit verification task, not an additional JUnit or instrumentation test.
The JVM fixture uses Room 3 common annotations, not the Room compiler; the
Android task exercises both processors through the normal sample build.
The assertions intentionally track the current sample schema version and DAO
accessors; update them if the sample contract changes. No production code or
version changes. Expected baseline: 102 processor tests and 98 instrumentation
tests, plus the explicit generation verification task.
