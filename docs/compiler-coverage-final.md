# Compiler coverage — batches 10–14

Run from the project root in PowerShell:

```powershell
.\gradlew.bat :roomkit-processor:clean :roomkit-processor:verifyRoomKitCoverage --no-build-cache --console=plain
.\gradlew.bat :roomkit-processor:verifyRoomKitCoverage "-Proomkit.strictCoverage=true" --no-build-cache --console=plain
```

The default gate uses 90% instructions, 76% branches, 90% lines, 95% methods and 100% classes. Strict mode raises branches to 85%. Both use the merged XML report, not only the JUnit JVM data. The gate is opt-in, not wired to `check` until validated. Review `roomkit-processor/build/reports/jacoco/test/html/index.html`. No coverage exclusions or production source changes. Unit doubles exercise defensive KSP contracts; compilation tests exercise real Kotlin/KSP. Coverage gains are not guaranteed until execution. Existing publishing configuration is retained from Phase 5.8.1.
