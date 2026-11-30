# Architecture

[Back to README](../README.md)

RoomKit is a KSP source generator, not a runtime ORM. Modules: roomkit-annotations (public API), roomkit-processor (KSP analysis and generation), roomkit-sample (Android integration and tests).

```text
Original DAO + entity metadata
    -> DaoProcessor
    -> annotation-specific QueryHandler
    -> EntityResolver / WhereResolver
    -> DaoMethodModel
    -> DaoGenerator
    -> generated @Dao interface
    -> Room compiler -> Room implementation
```

DaoProcessor coordinates rounds and handler registration. Select handlers live under query.select; delete handlers under query.delete. EntityResolver maps entity/table/property/key metadata. WhereResolver validates and binds conditions. DaoGenerator emits Kotlin overrides with native Room Query annotations. DatabaseProcessor, DatabaseAnalyzer, DatabaseGenerator and DatabaseFactoryGenerator handle database integration.

Illustrative generated source:

```kotlin
@androidx.room.Dao
interface JournalEntryDao_RoomKit : JournalEntryDao {
    @androidx.room.Query("DELETE FROM `journal_entries` WHERE `id` = :id")
    override suspend fun deleteById(id: Long): Int
}
```

The generated database subclass exposes generated DAO types internally. Factories return the original database type, preserving the public API. KSP does not rewrite original declarations. Room performs final SQL checking, binding, execution and invalidation.

Generated files are build outputs, not files to edit manually. Inspect sample/build generated KSP sources under roomkit-sample/build/generated/ksp/debug/kotlin/. Incremental dependency tracking and the builder cast are known hardening items; see limitations.
