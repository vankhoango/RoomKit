# Testing and troubleshooting

[Back to README](../README.md)

## Build and test (Windows PowerShell)

```powershell
.\gradlew.bat :roomkit-annotations:build :roomkit-processor:build --no-build-cache --console=plain
.\gradlew.bat clean :roomkit-sample:assembleDebug :roomkit-sample:assembleDebugAndroidTest --no-build-cache --console=plain
.\gradlew.bat :roomkit-sample:connectedDebugAndroidTest --no-build-cache --console=plain
.\gradlew.bat :roomkit-sample:assembleRelease --no-build-cache --console=plain
```

On Unix use `./gradlew`. Connect an API 23+ device or emulator. Expected Phase 3.7 suite: GeneratedDaoTest (1), SelectAllTest (7), SelectByIdTest (6), SelectWhereTest (5), CountTest (5), ExistsTest (6), DeleteAllTest (5), DeleteByIdTest (6): 41 total. The maintainer reported all builds and tests passing; this documentation package does not rerun them.

Run a single class:

```powershell
.\gradlew.bat :roomkit-sample:connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=net.khoango.roomkit.sample.data.DeleteByIdTest" --console=plain
```

## Troubleshooting

| Symptom | Check |
|---|---|
| Unresolved generated factory | First KSP error; both processors configured; correct database package |
| Unknown property | Kotlin property name, case, persisted mapping |
| Parameter mismatch | Exact non-null type, condition order, no vararg |
| Invalid return type | API reference; suspend versus Flow; nullable single entity |
| Invalid primary key | Exactly one supported non-embedded key |
| Unsupported operator | Use WhereOperator enum; LIKE requires String |
| ClassNotFoundException in tests | Actual package and class declaration, androidTest source set, rebuilt test APK |
| Stale generated SQL after entity edit | Clean rebuild; incremental dependency tracking is pending hardening |
| Room schema error | Inspect generated SQL and exported schemas; do not blindly increase version |

Read the first processor diagnostic before fixing cascading unresolved references. Verify test source declarations and rebuild both APKs when a test class cannot load. Inspect generated code and compare schema changes with `git diff -- roomkit-sample/schemas`.

## Testing practices

In the actual sample module, use `buildInMemorySampleDatabase` for isolated tests (or `buildInMemoryAppDatabase` for the application example), close it in teardown, seed deterministic records, and assert affected counts plus remaining data. For reactive tests synchronize on the initial emission before writing; use timeouts rather than arbitrary sleeps. Persistent migration, minified release and compile-failure testing need additional coverage.
