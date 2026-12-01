package net.khoango.roomkit.processor.testing

import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CompilationCoverageTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun fixture(methods: String, extra: String = "", dao: String = "interface"): String = """
        package fixture
        import androidx.room3.*
        import net.khoango.roomkit.*

        @Entity(tableName = "entries")
        data class Entry(@PrimaryKey val id: Long, val caption: String)

        @Entity(primaryKeys = ["first", "second"])
        data class Composite(val first: Long, val second: Long)

        @RoomKitDao
        $dao EntryDao {
            $methods
        }
        $extra
    """.trimIndent()

    private fun rejects(method: String, code: String, extra: String = "", dao: String = "interface") {
        val support = CompilationTestSupport(temporaryFolder.newFolder())
        val result = support.compile(fixture(method, extra, dao), expectFailure = true)
        assertEquals(TaskOutcome.FAILED, result.task(":kspKotlin")?.outcome)
        assertTrue(result.output, result.output.contains("[RoomKit $code]"))
    }

    @Test
    fun allAnnotationsGenerateSql() {
        val support = CompilationTestSupport(temporaryFolder.newFolder())
        val result = support.compile(fixture("""
            @SelectAll(orderBy = "id", descending = true, limit = 3)
            suspend fun all(): List<Entry>
            @SelectById
            suspend fun find(id: Long): Entry?
            @SelectWhere("caption")
            suspend fun filtered(caption: String): List<Entry>
            @Count(entity = Entry::class)
            suspend fun count(): Long
            @Exists(entity = Entry::class)
            suspend fun exists(): Boolean
            @DeleteAll(entity = Entry::class)
            suspend fun clear(): Int
            @DeleteById(entity = Entry::class)
            suspend fun remove(id: Long): Int
        """))
        assertEquals(TaskOutcome.SUCCESS, result.task(":compileKotlin")?.outcome)
        val generated = support.generatedDao("EntryDao")
        listOf(
            "SELECT * FROM `entries` ORDER BY `id` DESC LIMIT 3",
            "SELECT * FROM `entries` WHERE `id` = :id",
            "SELECT * FROM `entries` WHERE `caption` = :caption",
            "SELECT COUNT(*) FROM `entries`",
            "SELECT EXISTS(SELECT 1 FROM `entries`)",
            "DELETE FROM `entries`",
            "DELETE FROM `entries` WHERE `id` = :id",
        ).forEach { sql ->
            assertTrue(generated, generated.contains("@androidx.room3.Query(\"$sql\")"))
        }
    }

    @Test
    fun selectAllRejectsParameters() = rejects("""
        @SelectAll
        suspend fun bad(id: Long): List<Entry>
    """, "RK1101")

    @Test
    fun selectAllRejectsLimit() = rejects("""
        @SelectAll(limit = -2)
        suspend fun bad(): List<Entry>
    """, "RK1107")

    @Test
    fun selectByIdRejectsNonNullableResult() = rejects("""
        @SelectById
        suspend fun bad(id: Long): Entry
    """, "RK1203")

    @Test
    fun selectByIdRejectsWrongKeyType() = rejects("""
        @SelectById
        suspend fun bad(id: String): Entry?
    """, "RK1211")

    @Test
    fun selectByIdRejectsIncompleteCompositeKey() = rejects("""
        @SelectById
        suspend fun bad(id: Long): Composite?
    """, "RK1207")

    @Test
    fun selectWhereRejectsUnknownProperty() = rejects("""
        @SelectWhere("missing")
        suspend fun bad(id: Long): List<Entry>
    """, "RK1406")

    @Test
    fun selectWhereRejectsWrongParameterType() = rejects("""
        @SelectWhere("id")
        suspend fun bad(id: String): List<Entry>
    """, "RK1411")

    @Test
    fun selectWhereRejectsMissingParameter() = rejects("""
        @SelectWhere("id")
        suspend fun bad(): List<Entry>
    """, "RK1404")

    @Test
    fun countRejectsWrongReturnType() = rejects("""
        @Count(entity = Entry::class)
        suspend fun bad(): Int
    """, "RK1504")

    @Test
    fun existsRejectsWrongReturnType() = rejects("""
        @Exists(entity = Entry::class)
        suspend fun bad(): Long
    """, "RK1604")

    @Test
    fun deleteAllRejectsWrongReturnType() = rejects("""
        @DeleteAll(entity = Entry::class)
        suspend fun bad(): Boolean
    """, "RK1704")

    @Test
    fun deleteByIdRejectsNullableKey() = rejects("""
        @DeleteById(entity = Entry::class)
        suspend fun bad(id: Long?): Int
    """, "RK1813")

    @Test
    fun deleteByIdRejectsIncompleteCompositeKey() = rejects("""
        @DeleteById(entity = Composite::class)
        suspend fun bad(id: Long): Int
    """, "RK1809")

    @Test
    fun rejectsConflictingAnnotations() = rejects("""
        @SelectAll
        @SelectWhere("id")
        suspend fun bad(): List<Entry>
    """, "RK1904")

    @Test
    fun countRejectsGenericMethod() = rejects("""
        @Count(entity = Entry::class)
        suspend fun <T> bad(): Long
    """, "RK1501")

    @Test
    fun rejectsClassDao() = rejects("", "RK1902", dao = "class")

    @Test
    fun rejectsConcreteDatabase() = rejects(
        "@SelectAll suspend fun all(): List<Entry>",
        "RK2101",
        extra = """
            @RoomKitDatabase(entities = [Entry::class], version = 1)
            class BadDatabase
        """,
    )
}
