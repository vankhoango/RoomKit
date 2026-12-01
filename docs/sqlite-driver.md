# SQLite driver preparation (Room 2.8.5)

Generated persistent and in-memory factories install BundledSQLiteDriver before the caller's configure lambda. Consumers of generated factories must add androidx.sqlite:sqlite-bundled (sample uses 2.6.2). The caller can override with setDriver(AndroidSQLiteDriver()). No schema change is intended. Existing persistent files and legacy SupportSQLite configuration are not validated by this step. Room 3 migration is separate.
