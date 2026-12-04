# Integration

[README](../README.md)

## Minimal database

```kotlin
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.Insert
import androidx.room3.RoomDatabase
import kotlinx.coroutines.flow.Flow
import net.khoango.roomkit.*

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val caption: String,
    val note: String? = null,
)

@RoomKitDao
interface JournalEntryDao {
    @Insert
    suspend fun insert(entry: JournalEntryEntity): Long

    @SelectAll
    fun observeAll(): Flow<List<JournalEntryEntity>>

    @SelectById
    suspend fun findById(id: Long): JournalEntryEntity?
}

@RoomKitDatabase(entities = [JournalEntryEntity::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun journalEntryDao(): JournalEntryDao
}
```

Build the project, then use the generated factory from the database package:

```kotlin
val database = buildAppDatabase(AppDatabase::class, context, "app.db")
val dao = database.journalEntryDao()
```

Reuse the database instance. Call suspend DAO methods from a coroutine and collect Flow with lifecycle awareness.

## Entity mapping

Use Room entities and persisted Kotlin property names in RoomKit conditions and sorting. For `@ColumnInfo(name = "body_text") val content: String`, use `content`, not `body_text`. Composite keys declared in `Entity.primaryKeys` follow the declared column order.

## Database factories

`@RoomKitDatabase(entities, version, exportSchema = true)` marks an abstract RoomDatabase subclass. Expose original DAO interfaces via abstract parameterless accessors. Do not combine it with native `@Database` on the same class. Use `@RoomKitDao` on interfaces rather than native `@Dao` for RoomKit methods.

```kotlin
val testDatabase = buildInMemoryAppDatabase(AppDatabase::class, context)
```

Both factories accept an optional trailing Room builder configuration lambda. Configure migrations or a custom driver there if your app needs them. RoomKit leaves default driver selection to Room. Close test databases after use. Do not reference generated implementation types.

## Native Room interoperability

Keep native `@Insert`, `@Update`, `@Upsert`, `@Delete`, `@Query` and `@Transaction` from `androidx.room3` where appropriate. Do not combine a RoomKit query annotation with another query annotation on the same method. Use native queries for joins, projections and custom SQL. Validate migrations on real existing schemas before switching a shipped database to RoomKit.

## Koin dependency injection

With Koin Android installed in the consumer app, register the original database and DAO types. Import the generated `buildAppDatabase` function from the database package.

```kotlin
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val databaseModule = module {
    single<AppDatabase> {
        buildAppDatabase(AppDatabase::class, androidContext(), "app.db")
    }
    single<JournalEntryDao> { get<AppDatabase>().journalEntryDao() }
}
```

Include `databaseModule` in your application's `startKoin` configuration. Koin is optional and is not a RoomKit dependency.
