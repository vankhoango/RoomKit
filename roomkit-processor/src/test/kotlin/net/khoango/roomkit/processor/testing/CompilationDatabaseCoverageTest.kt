package net.khoango.roomkit.processor.testing

import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class CompilationDatabaseCoverageTest {
    @get:Rule val temporaryFolder = TemporaryFolder()

    // The JVM fixture uses real Room common annotations but not Android runtime.
    // These minimal API doubles let Kotlin type-check generated factory code.
    private fun sources(declaration: String) = mapOf(
        "Fixture.kt" to """
            package fixture
            import androidx.room3.*
            import net.khoango.roomkit.*
            @Entity data class Entry(@PrimaryKey val id: Long)
            @Entity data class Other(@PrimaryKey val id: Long)
            @RoomKitDao interface EntryDao {
                @SelectAll suspend fun all(): List<Entry>
            }
            @RoomKitDao interface OtherDao {
                @SelectAll suspend fun all(): List<Other>
            }
            $declaration
        """,
        "Context.kt" to """
            package android.content
            class Context
        """,
        "Driver.kt" to """
            package androidx.sqlite.driver.bundled
            class BundledSQLiteDriver
        """,
        "RoomRuntime.kt" to """
            package androidx.room3
            import android.content.Context
            import androidx.sqlite.driver.bundled.BundledSQLiteDriver
            abstract class RoomDatabase {
                class Builder<T : RoomDatabase> {
                    fun setDriver(driver: BundledSQLiteDriver): Builder<T> = this
                    fun build(): T = error("Compile-only fixture")
                }
            }
            object Room {
                fun <T : RoomDatabase> databaseBuilder(context: Context, klass: Class<T>, name: String): RoomDatabase.Builder<T> = RoomDatabase.Builder()
                fun <T : RoomDatabase> inMemoryDatabaseBuilder(context: Context, klass: Class<T>): RoomDatabase.Builder<T> = RoomDatabase.Builder()
            }
        """
    )

    private fun generated(dir: File, name: String) =
        dir.resolve("build/generated/ksp/main/kotlin/fixture/$name.kt").readText()

    private fun reject(declaration: String, diagnostic: String) {
        val dir = temporaryFolder.newFolder()
        val result = CompilationTestSupport(dir).compileFiles(sources(declaration), expectFailure = true)
        assertEquals(result.output, TaskOutcome.FAILED, result.task(":kspKotlin")?.outcome)
        assertTrue(result.output, result.output.contains(diagnostic))
        assertFalse(dir.resolve("build/generated/ksp/main/kotlin/fixture/Broken_RoomKit.kt").exists())
        assertFalse(dir.resolve("build/generated/ksp/main/kotlin/fixture/Broken_RoomKitFactory.kt").exists())
    }

    @Test fun generatesDatabaseAndAllFactories() {
        val dir = temporaryFolder.newFolder()
        val result = CompilationTestSupport(dir).compileFiles(sources("""
            @RoomKitDatabase(entities = [Entry::class, Other::class], version = 4, exportSchema = false)
            abstract class AppDb : RoomDatabase() {
                abstract fun entries(): EntryDao
                abstract fun others(): OtherDao
                abstract fun unrelated(): String
                fun concrete(): Int = 1
            }
        """))
        assertEquals(result.output, TaskOutcome.SUCCESS, result.task(":compileKotlin")?.outcome)
        val db = generated(dir, "AppDb_RoomKit")
        listOf("@androidx.room3.Database(", "fixture.Entry::class,", "fixture.Other::class,", "version = 4,", "exportSchema = false,", "class AppDb_RoomKit : fixture.AppDb()", "override fun entries(): fixture.EntryDao_RoomKit", "override fun others(): fixture.OtherDao_RoomKit").forEach { assertTrue(db, db.contains(it)) }
        assertFalse(db, db.contains("unrelated"))
        assertFalse(db, db.contains("concrete"))
        val factory = generated(dir, "AppDb_RoomKitFactory")
        listOf("fun buildAppDb(", "fun buildInMemoryAppDb(", "fun buildAppDatabase(", "fun buildInMemoryAppDatabase(", "Room.databaseBuilder(", "Room.inMemoryDatabaseBuilder(", "AppDb_RoomKit::class.java", "RoomDatabase.Builder<fixture.AppDb>", "KClass<fixture.AppDb>", "roomKitBuildAppDb", "roomKitBuildInMemoryAppDb", "return buildAppDb(context, name, configure)", "return buildInMemoryAppDb(context, configure)").forEach { assertTrue(factory, factory.contains(it)) }
        val driver = factory.indexOf("setDriver(BundledSQLiteDriver())")
        assertTrue(factory, driver >= 0 && factory.indexOf("configure.invoke(publicBuilder)") > driver)
        assertEquals(1, Regex("setDriver\\(BundledSQLiteDriver\\(\\)\\)").findAll(factory).count())
    }

    @Test fun generatesTwoDatabasesWithDistinctFactoryJvmNames() {
        val dir = temporaryFolder.newFolder()
        val result = CompilationTestSupport(dir).compileFiles(sources("""
            @RoomKitDatabase(entities = [Entry::class], version = 1)
            abstract class FirstDb : RoomDatabase() { abstract fun entries(): EntryDao }
            @RoomKitDatabase(entities = [Other::class], version = 2)
            abstract class SecondDb : RoomDatabase() { abstract fun others(): OtherDao }
            fun first(context: android.content.Context): FirstDb = buildAppDatabase(FirstDb::class, context, "first")
            fun second(context: android.content.Context): SecondDb = buildInMemoryAppDatabase(SecondDb::class, context)
        """))
        assertEquals(result.output, TaskOutcome.SUCCESS, result.task(":compileKotlin")?.outcome)
        for (name in listOf("FirstDb", "SecondDb")) {
            val db = generated(dir, "${name}_RoomKit")
            assertTrue(db, db.contains("exportSchema = true,"))
            val factory = generated(dir, "${name}_RoomKitFactory")
            assertTrue(factory, factory.contains("@kotlin.jvm.JvmName(\"roomKitBuild$name\")"))
            assertTrue(factory, factory.contains("@kotlin.jvm.JvmName(\"roomKitBuildInMemory$name\")"))
        }
    }

    @Test fun rejectsConcreteDatabase() = reject("""
        @RoomKitDatabase(entities = [Entry::class], version = 1)
        class Broken : RoomDatabase()
    """, "@RoomKitDatabase requires an abstract class.")

    @Test fun rejectsEmptyEntities() = reject("""
        @RoomKitDatabase(entities = [], version = 1)
        abstract class Broken : RoomDatabase() { abstract fun entries(): EntryDao }
    """, "@RoomKitDatabase requires at least one entity.")

    @Test fun rejectsZeroVersion() = reject("""
        @RoomKitDatabase(entities = [Entry::class], version = 0)
        abstract class Broken : RoomDatabase() { abstract fun entries(): EntryDao }
    """, "Database version must be greater than zero.")

    @Test fun rejectsMissingDaoAccessor() = reject("""
        @RoomKitDatabase(entities = [Entry::class], version = 1)
        abstract class Broken : RoomDatabase() { abstract fun unrelated(): String }
    """, "No RoomKit DAO accessors found.")

    private fun rejectAccessor(accessor: String) = reject("""
        @RoomKitDatabase(entities = [Entry::class], version = 1)
        abstract class Broken : RoomDatabase() { $accessor }
    """, "RoomKit DAO accessors must be non-suspend, non-generic, parameterless functions with non-null return types.")

    @Test fun rejectsParameterizedAccessor() = rejectAccessor("abstract fun entries(id: Long): EntryDao")
    @Test fun rejectsGenericAccessor() = rejectAccessor("abstract fun <T> entries(): EntryDao")
    @Test fun rejectsSuspendAccessor() = rejectAccessor("abstract suspend fun entries(): EntryDao")
    @Test fun rejectsNullableAccessor() = rejectAccessor("abstract fun entries(): EntryDao?")
}
