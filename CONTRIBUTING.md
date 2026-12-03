# Contributing

Use the repository Gradle wrapper and JDK 17. Follow the version catalog and existing Docker configuration. Keep changes focused, add regression tests for compiler behavior and update public documentation when API contracts change.

Run the existing quality gate from the repository root:

```sh
docker compose run --rm ci
```

Use the sample instrumentation suite on an Android device/emulator for runtime changes. Docker CI builds Android tests but does not execute device instrumentation. Submit a pull request to main and wait for required checks. Never commit signing credentials or local build artifacts.

Maintainers: [release procedure](docs/maven-publishing.md).
