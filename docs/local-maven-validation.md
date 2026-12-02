# Phase 6.3: Local Maven validation

From the project root run:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\verify-local-maven.ps1
```

The script deletes only the generated `build/roomkit-repository` directory before publishing both modules. It checks snapshot POM and Gradle module identity, runtime dependency mapping, binary/source/Javadoc artifact presence, license and public classes, and compiler KSP service registration. It rejects selected obsolete and test dependencies, and any direct AndroidX SQLite dependency in either RoomKit publication. It does not execute tests or resolve an external consumer; run the Phase 5.10 regression separately. The next phase validates consumption in an independent Android project.

Inspect the repository with `tree build\roomkit-repository /F`. No remote publication or credentials are involved. Default expected version is `1.0.0-SNAPSHOT`; the optional Version parameter changes the expected version, not Gradle publication configuration.
