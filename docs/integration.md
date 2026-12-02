# Entities, databases and Room interoperability

[Back to README](../README.md)

## Entity metadata

```kotlin
@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey @ColumnInfo(name = "note_id") val id: Long,
    @ColumnInfo(name = "body_text") val content: String,
)
```

`@SelectWhere("content")` resolves `body_text`; `@DeleteById(entity = NoteEntity::class)` resolves `note_id`. Use Kotlin property names in filters and sorting. A single key declared in Entity.primaryKeys is also recognized. The resolver excludes unsupported embedded, relation, ignored, transient and non-backed properties. Avoid identifiers containing backticks. Custom mapping behavior is implemented but broader dedicated tests are pending.

## Database declarations

`@RoomKitDatabase(entities: Array<KClass<*>>, version: Int, exportSchema: Boolean = true)` is used on an abstract RoomDatabase subclass. List the entities and expose original RoomKit DAO interfaces through abstract parameterless accessors. Do not annotate the same class with both database annotations.

For an application database named `AppDatabase`, RoomKit automatically generates these functions in its package:

```kotlin
buildAppDatabase(AppDatabase::class, context, "app.db")
buildInMemoryAppDatabase(AppDatabase::class, context)
```

Both return AppDatabase. Both accept an optional builder configuration lambda. Use the persistent factory for application storage and in-memory factory for isolated tests. Reuse the persistent database instance and close test instances after use. Standard Room builder options remain available, but advanced options and migrations require separate compatibility testing.

## Native Room methods

Keep imports from androidx.room3 for Insert, Update, Delete, Query and Transaction. RoomKit does not redefine these. For example:

```kotlin
@RoomKitDao
interface NoteDao {
    @Insert
    suspend fun insert(note: NoteEntity): Long

    @Update
    suspend fun update(note: NoteEntity): Int

    @Delete
    suspend fun delete(note: NoteEntity): Int

    @Query("SELECT body_text FROM notes")
    suspend fun allContent(): List<String>

    @SelectAll
    fun observeNotes(): Flow<List<NoteEntity>>
}
```

Do not combine multiple RoomKit query annotations on one method or mix a native Query with a RoomKit query annotation on the same method. For joins, projections, custom SQL and unsupported operations, use native Room. This guide describes intended interoperability; the sample directly exercises native Insert and RoomKit queries/deletes, not every native annotation combination.
