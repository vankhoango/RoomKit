# Compiler coverage (Phase 5.8.1)

Run from the project root in PowerShell:

```powershell
.\gradlew.bat :roomkit-processor:test :roomkit-processor:jacocoTestReport --no-build-cache --console=plain
Start-Process "roomkit-processor\build\reports\jacoco\test\html\index.html"
```

The JUnit agent alone cannot see KSP execution in TestKit fixture builds. The fixture Gradle daemon receives a JaCoCo 0.8.14 agent restricted to RoomKit processor classes. A build-finished callback dumps and resets probes through the agent JMX interface, including expected failing builds. Shutdown dumping is disabled so idle daemons cannot append stale data after cleanup. All fixture builds append to the same execution file; JaCoCo merges probe data with the JUnit execution data. Original production classes are used for reporting. The test task always reruns and clears fixture execution data before running. Incremental behavior within each fixture is preserved.

Reports: `build/reports/jacoco/test/html/index.html` and `build/reports/jacoco/test/jacocoTestReport.xml` under roomkit-processor. Fixture data: `build/jacoco/fixtures/processor.exec`.

This assumes KSP2 executes the processor in the fixture Gradle JVM. The report fails if fixture data is absent or production instruction coverage is zero. No coverage thresholds are enforced yet. No Android instrumentation coverage is included. The agent is a separate build-only configuration and is not a published dependency. Do not run concurrent Gradle invocations against the same checkout. Paths containing commas are unsupported by this configuration. Local Gradle and KSP execution still needs validation.
