# Contributing

Use the repository Gradle wrapper and JDK 17. Follow the version catalog and existing Docker configuration. Keep changes focused, add regression tests for compiler behavior and update public documentation when API contracts change.

Run the existing quality gate from the repository root:

```sh
docker compose run --rm ci
```

Use the sample instrumentation suite on an Android device/emulator for runtime changes. Docker CI builds Android tests but does not execute device instrumentation. Submit a pull request to main and wait for required checks. Never commit signing credentials or local build artifacts.

## Maintainer release procedure

The runtime and compiler are published together under `net.khoango.roomkit`. The sample is not published. Release versions are supplied by the tag workflow.

Before tagging, confirm the release commit is on main, documentation matches the release version, signing key recovery backups exist, and the existing protected signing dry run succeeds. Keep signing secrets in `release-signing` and Central credentials in `maven-central`. Never put credentials in the repository.

Use an explicit release tag such as `v1.0.0` only when ready to upload. The existing RoomKit Release workflow validates eligibility, runs quality gates, signs and validates the bundle, and uploads to Central Portal in USER_MANAGED mode. Approve protected jobs as configured. Inspect the deployment in Central Portal and manually publish only after validation. Do not retry an ambiguous upload before checking the portal. Do not reuse or move a released tag.

After publication, verify both artifacts from an independent consumer using Maven Central, record the release in CHANGELOG. No publication is performed by documentation changes alone.
