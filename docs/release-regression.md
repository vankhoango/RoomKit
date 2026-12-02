# Phase 5.10 release regression

[README](../README.md)

Run each command from the project root. Stop on failures. Close open coverage reports before clean. Use a disposable emulator for runtime smoke tests.

```powershell
 git status --short
.\gradlew.bat clean :roomkit-runtime:build :roomkit-compiler:build --no-build-cache --console=plain
.\gradlew.bat :roomkit-compiler:verifyRoomKitCoverage --no-build-cache --console=plain
.\gradlew.bat :roomkit-sample:verifyRoomKitRoom3Generation --console=plain
.\gradlew.bat :roomkit-sample:connectedDebugAndroidTest --console=plain
.\gradlew.bat :roomkit-sample:assembleRelease "-Proomkit.localReleaseSmoke=true" --no-build-cache --console=plain
```

Check R8 mapping and install the locally signed release APK on a disposable device. Add entries, rotate, force stop and reopen; verify persistence and reactive updates. Check logcat for generated implementation errors. Never distribute the debug-signed release APK. Review schema diffs and preserve historical schemas. Check KSP service registration and generated Room 3 imports. Confirm no obsolete module/package references in active code. Review the final Git diff before committing.

Acceptance: all commands pass; default coverage gates pass; sample generation and instrumentation pass; minified smoke test passes; no unexpected schema or API changes; documentation matches the current baseline. Local Maven publication and independent consumer validation must also pass as described below. Do not tag 1.0.0 or claim Maven Central availability yet.

## Phase 6.5 — CI and release infrastructure regression

Run from the repository root; stop on failure.

```powershell
.\gradlew.bat help --console=plain
Select-String -Path .\gradle.properties -Pattern 'android\.builtInKotlin|android\.newDsl'
docker compose down --rmi all -v --remove-orphans
docker compose build --no-cache --pull ci
docker compose run --rm ci
Get-Content .\artifacts\android\apk-badging.txt | Select-String 'sdkVersion|targetSdkVersion'
```

- [ ] No legacy AGP opt-outs; built-in Kotlin and modern DSL are used.
- [ ] Clean SDK 37 Docker image and unified CI pass, including publication, compiler tests, coverage, generation, instrumentation APK and R8 release compilation.
- [ ] APK metadata confirms SDK 23 minimum and SDK 37 target.
- [ ] Compiler reports, Android outputs and both Maven artifacts are exported and ignored by Git.

### Device regression

```powershell
adb devices -l
.\gradlew.bat :roomkit-sample:connectedDebugAndroidTest --no-build-cache --console=plain
```

- [ ] All instrumentation tests pass, including migrations, drivers, factories and reactive queries.
- [ ] Install the CI release APK from `artifacts/android/outputs/apk/release/` on a disposable emulator; launch and verify database initialization, DAO operations and persistence after R8. Do not uninstall an existing app without considering data loss.

### Independent consumer

```powershell
.\scripts\verify-local-maven.ps1
Push-Location ..\RoomKitConsumer
try {
    .\gradlew.bat :app:verifyPublishedGeneration --refresh-dependencies --no-build-cache --console=plain
    if ($LASTEXITCODE -ne 0) { throw 'Generation verification failed' }
    .\gradlew.bat :app:connectedDebugAndroidTest --no-build-cache --console=plain
    if ($LASTEXITCODE -ne 0) { throw 'Consumer instrumentation failed' }
} finally { Pop-Location }
```

- [ ] Consumer resolves published runtime and compiler without project dependencies; generation and instrumentation pass.

### Remote validation

- [ ] Pull request and latest main CI pass; all three artifact uploads succeed without unresolved infrastructure warnings.
- [ ] Default branch protection is active and Docker CI is required.
- [ ] Record validated commit and workflow run before release preparation.

Compilation does not replace device testing. Local publication does not establish Maven Central availability. See [CI infrastructure](ci.md).
