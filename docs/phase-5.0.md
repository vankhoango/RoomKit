# Phase 5.0: consistent database factories

Import the generated factory from the database declaration package. Pass the original database class token, not a generated class. Both factories return the original database type and accept the existing typed builder configuration lambda.

```kotlin
val db = buildAppDatabase(SampleDatabase::class, context, "sample.db")
val dao = db.journalEntryDao()
val testDb = buildInMemoryAppDatabase(SampleDatabase::class, context)
```

The class token distinguishes multiple databases in the same package without reflective lookup or a global registry. Existing class-derived factories remain available for compatibility. The sample accessors are renamed to journalEntryDao and membershipDao. No schema version change. Existing unchecked builder cast remains scheduled for factory hardening. Persistent migrations and minification are separate milestones.
