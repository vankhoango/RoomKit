# Room 3 persistent migrations

RoomKit forwards builder configuration to Room 3. Use `addMigrations` with `androidx.room3.migration.Migration`, whose migrate callback is suspend and takes `SQLiteConnection`. Do not enable destructive fallback when preserving data matters.

The instrumentation fixture constructs a synthetic version 2 database with journal_entries and upgrades to the existing version 3 SampleDatabase through the public factory. It checks data preservation, creation of memberships, reopening and missing-migration recovery. The fixture uses Android SQLite only to seed the old file; RoomKit delegates driver selection to Room when opening it.

This is not a test of an actual Room 2-generated file or historical identity hash. Keep real exported schemas under version control and verify actual historical files separately before claiming cross-major on-disk compatibility. Do not change the sample schema version for this test.

Reference: https://developer.android.com/training/data-storage/room/migration-2-to-3
