# Continuous integration

RoomKit uses the same Docker Compose validation pipeline locally and on GitHub Actions. This document is for maintainers, not library consumers.

## Infrastructure

| File | Responsibility |
|---|---|
| `compose.yaml` | Unified CI and individual validation services |
| `docker/Dockerfile.ci` | Ubuntu 24.04, Java 17, PowerShell, Android SDK 37.0 and build tools 37.0.0 (plus compatibility build tools) |
| `docker/prepare-workspace.sh` | Isolated workspace, artifact collection and exit status |
| `.dockerignore` | Build context exclusions |
| `.github/workflows/ci.yml` | Remote CI orchestration |
| `scripts/verify-local-maven.ps1` | Local publication verification |

## Local validation

Install Docker and Compose v2. From the repository root, run:

```bash
docker compose run --rm --build ci
```

For subsequent source changes:

```bash
docker compose run --rm ci
```

Individual services: `compiler`, `android`, `publication`, `shell`, `sdk-inspector` (use `docker compose run --rm SERVICE`).

The unified service verifies local Maven publication, runtime and compiler builds, compilation tests and coverage gates, Room 3 generation, instrumentation APK compilation, minified release compilation and APK metadata (min SDK 23, target SDK 37). Coverage thresholds are defined in the compiler Gradle configuration. The release smoke APK is not production-signed. Failed stages return a nonzero exit status.

## Artifacts and isolation

| Path | Contents |
|---|---|
| `artifacts/compiler/` | Test and coverage reports, test results |
| `artifacts/android/` | APKs, build outputs and `apk-badging.txt` |
| `artifacts/publication/roomkit-repository/` | Verified local Maven repository |

The source mount is read-only; builds use a separate writable workspace. Local build state and sensitive signing files are excluded. A named Gradle cache volume persists locally. Artifacts may be incomplete on failure; never commit them.

## Clean regression

```bash
docker compose down --rmi all -v --remove-orphans
docker compose build --no-cache --pull ci
docker compose run --rm ci
```

This removes Compose-managed resources and the local Gradle cache, then bypasses Docker layer caching. Global pruning is unnecessary.

## GitHub Actions

RoomKit CI runs on pushes to main, pull requests targeting main and manual dispatch. The Ubuntu runner builds the same Docker image and executes the unified service. Artifact ownership and permissions are normalized before upload. The Node.js 24-compatible actions upload `compiler-reports`, `android-build-outputs` and `local-maven-repository` with 14-day retention. No persistent cross-run cache is configured.

The intended default-branch ruleset requires pull requests, successful Docker CI and up-to-date branches, blocks force pushes and deletion, and permits zero reviewer approvals for solo maintenance. Verify that the ruleset is active in repository settings.

Start from synchronized main, create a development branch, validate locally, commit and push, open a pull request, wait for CI, merge, synchronize main and delete the merged branch.

## Device validation

Docker CI compiles instrumentation APKs but does not execute them. Use an online emulator or device:

```powershell
adb devices -l
.\gradlew.bat :roomkit-sample:connectedDebugAndroidTest --no-build-cache --console=plain
```

## Troubleshooting

- Missing SDK packages: `docker compose run --rm --build sdk-inspector`.
- Outdated image: `docker compose run --rm --build ci`.
- Artifact permission errors: verify the runner ownership normalization step; do not use `chmod -R 777`.
- Offline emulator: restart adb (`adb kill-server`, `adb start-server`), then cold boot if needed.
- Failed CI: inspect the failing stage and available artifacts before merging.

Standard CI needs no Maven Central credentials or production signing keys. Publication to Central is a separate protected process.

See [release regression](release-regression.md), [local Maven validation](local-maven-validation.md) and [compiler coverage](compiler-coverage.md).
