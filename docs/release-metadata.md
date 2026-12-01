# Release metadata

Status: development snapshot; not published.

| Field | Value |
|---|---|
| Project | RoomKit |
| Proposed group | `net.khoango.roomkit` |
| Development version | `1.0.0-SNAPSHOT` |
| First release target | `1.0.0` |
| License | Apache-2.0 |
| Annotations artifact | `roomkit-annotations` |
| Processor artifact | `roomkit-processor` |

The sample application is not a publication artifact. Namespace ownership, repository URL, developer metadata, signing and Central credentials must be verified before publication. Do not store credentials in tracked files.

## Validation

Run `./gradlew :roomkit-annotations:properties :roomkit-processor:properties` and verify group and version for both modules. Run the full processor and sample regression. No publication is configured by this step.

## Release gate

Before removing the SNAPSHOT suffix, complete persistent database, migration, schema compatibility, minified release, consumer and regression checks.
