# Maven publishing (Phase 6.2)

Both JVM modules publish the Java component with group `net.khoango.roomkit` and version `1.0.0-SNAPSHOT` from Phase 6.1. The sample is not published.

| Internal Gradle module | Published artifact ID |
|---|---|
| `roomkit-annotations` | `roomkit-runtime` |
| `roomkit-processor` | `roomkit-compiler` |

Internal project paths remain unchanged. Gradle maps the project dependency to the target publication coordinates. Verify both the compiler POM and Gradle module metadata reference `net.khoango.roomkit:roomkit-runtime:1.0.0-SNAPSHOT`, not `roomkit-annotations`.

Future consumer dependencies (not yet publicly available):

```kotlin
implementation("net.khoango.roomkit:roomkit-runtime:1.0.0")
ksp("net.khoango.roomkit:roomkit-compiler:1.0.0")
```

If the original Phase 6.2 was already published locally, run `clean` before republishing to remove stale artifact directories from the isolated build repository.

From the project root on Windows:

```powershell
.\gradlew.bat :roomkit-annotations:publishMavenJavaPublicationToRoomkitLocalRepository :roomkit-processor:publishMavenJavaPublicationToRoomkitLocalRepository --console=plain
```

The repository is `build/roomkit-repository`. Snapshot filenames may include timestamps. Inspect each artifact directory and POM. The processor POM should contain the `roomkit-runtime` dependency at the same version and the KSP API dependency. Test dependencies must not appear in published metadata. The binary JAR must retain the KSP provider service registration.

For Maven Local, run `:roomkit-annotations:publishToMavenLocal :roomkit-processor:publishToMavenLocal`. No remote repository is configured.

The standard Javadoc JAR task is enabled; Kotlin-only modules may have no generated Javadoc content. Kotlin API documentation, verified project URL, SCM, developer identity, signing and Central deployment are deferred. This is not a Central-ready publication yet.
