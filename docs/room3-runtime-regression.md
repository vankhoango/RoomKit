# Room 3 runtime regression

Four instrumentation tests cover concurrent inserts and reads, reactive replacement and deletion, and identical combined query assertions with Room default and explicitly configured Android SQLite drivers. Each test owns an isolated in-memory database. Flow assertions wait for expected states rather than requiring every intermediate emission. Timeouts bound coroutine waits; they are not a hard guarantee against native database hangs.

Run `:roomkit-sample:connectedDebugAndroidTest` with the Gradle wrapper. Expected totals: 102 compiler tests and 103 instrumentation tests. No production changes. Driver identity is not independently measured. Persistent migration and minification are separate milestones.
