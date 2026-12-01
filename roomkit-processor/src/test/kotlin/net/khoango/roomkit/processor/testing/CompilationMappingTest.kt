package net.khoango.roomkit.processor.testing

import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CompilationMappingTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun fixture(methods: String, entity: String = """
        @Entity(tableName = "order history", primaryKeys = ["entry_id"], ignoredColumns = ["scratch"])
        data class Entry(
            @ColumnInfo(name = "entry_id") val id: Long,
            @ColumnInfo(name = "display name") val caption: String,
            val scratch: String = "",
        ) {
            @Ignore var temporary: String = ""
        }
    """): String = """
        package fixture
        import androidx.room3.*
        import net.khoango.roomkit.*
        $entity
        @RoomKitDao
        interface EntryDao {
            $methods
        }
    """.trimIndent()

    private fun rejects(method: String, code: String, source: String = fixture(method)) {
        val support = CompilationTestSupport(temporaryFolder.newFolder())
        val result = support.compile(source, expectFailure = true)
        assertEquals(TaskOutcome.FAILED, result.task(":kspKotlin")?.outcome)
        assertTrue(result.output, result.output.contains("[RoomKit $code]"))
    }

    @Test
    fun mappedQueriesUseSqlNames() {
        val support = CompilationTestSupport(temporaryFolder.newFolder())
        val result = support.compile(fixture("""
            @SelectAll(orderBy = "caption")
            suspend fun all(): List<Entry>
            @SelectById
            suspend fun find(key: Long): Entry?
            @SelectWhere("caption", and = [WhereCondition("id", WhereOperator.GREATER_THAN)], orderBy = "id", descending = true)
            suspend fun filtered(text: String, minimum: Long): List<Entry>
            @Count(entity = Entry::class, property = "caption")
            suspend fun count(text: String): Long
            @Exists(entity = Entry::class, property = "id")
            suspend fun exists(key: Long): Boolean
            @DeleteAll(entity = Entry::class)
            suspend fun clear(): Int
            @DeleteById(entity = Entry::class)
            suspend fun remove(key: Long): Int
        """))
        assertEquals(TaskOutcome.SUCCESS, result.task(":compileKotlin")?.outcome)
        val generated = support.generatedDao("EntryDao")
        listOf(
            "SELECT * FROM `order history` ORDER BY `display name` ASC",
            "SELECT * FROM `order history` WHERE `entry_id` = :key",
            "SELECT * FROM `order history` WHERE `display name` = :text AND `entry_id` > :minimum ORDER BY `entry_id` DESC",
            "SELECT COUNT(*) FROM `order history` WHERE `display name` = :text",
            "SELECT EXISTS(SELECT 1 FROM `order history` WHERE `entry_id` = :key)",
            "DELETE FROM `order history`",
            "DELETE FROM `order history` WHERE `entry_id` = :key",
        ).forEach { sql ->
            assertTrue(generated, generated.contains("@androidx.room3.Query(\"$sql\")"))
        }
    }

    @Test
    fun rejectsIgnoredColumnForSorting() = rejects("""
        @SelectAll(orderBy = "scratch")
        suspend fun bad(): List<Entry>
    """, "RK1106")

    @Test
    fun rejectsIgnoredPropertyForFiltering() = rejects("""
        @SelectWhere("temporary")
        suspend fun bad(value: String): List<Entry>
    """, "RK1406")

    @Test
    fun rejectsSqlColumnNameAsProperty() = rejects("""
        @SelectWhere("display name")
        suspend fun bad(value: String): List<Entry>
    """, "RK1406")

    @Test
    fun rejectsBacktickInFilterColumn() = rejects("", "RK1413", fixture("""
        @SelectWhere("caption")
        suspend fun bad(value: String): List<Entry>
    """, """
        @Entity data class Entry(@PrimaryKey val id: Long, @ColumnInfo(name = "bad`name") val caption: String)
    """))

    @Test
    fun rejectsBacktickInDeleteTable() = rejects("", "RK1708", fixture("""
        @DeleteAll(entity = Entry::class)
        suspend fun bad(): Int
    """, """
        @Entity(tableName = "bad`table") data class Entry(@PrimaryKey val id: Long)
    """))
}
