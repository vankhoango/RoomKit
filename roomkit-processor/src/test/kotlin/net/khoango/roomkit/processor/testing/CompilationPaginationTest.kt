package net.khoango.roomkit.processor.testing

import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CompilationPaginationTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun fixture(methods: String, extra: String = "", dao: String = "interface"): String = """
        package fixture
        import androidx.room3.*
        import kotlinx.coroutines.flow.Flow
        import net.khoango.roomkit.*

        @Entity(tableName = "entries")
        data class Entry(@PrimaryKey @ColumnInfo(name = "entry_id") val id: Long, val caption: String, @ColumnInfo(name = "entry_note") val note: String?)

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

    @Test fun generatesSql() {
        val support = CompilationTestSupport(temporaryFolder.newFolder())
        val result = support.compile(fixture("""
            @SelectAll(orderBy = "id", limit = 2, offset = 4) suspend fun staticPage(): List<Entry>
            @SelectAll(orderBy = "id", paginated = true) fun page(size: Int, skip: Int): Flow<List<Entry>>
            @SelectWhere("note", operator = WhereOperator.IS_NULL, or = [WhereCondition("caption")], orderBy = "id", paginated = true) suspend fun filtered(caption: String, size: Int, skip: Int): List<Entry>
        """))
        assertEquals(TaskOutcome.SUCCESS, result.task(":compileKotlin")?.outcome)
        val generated = support.generatedDao("EntryDao")
        listOf("SELECT * FROM `entries` ORDER BY `entry_id` ASC LIMIT 2 OFFSET 4", "SELECT * FROM `entries` ORDER BY `entry_id` ASC LIMIT :size OFFSET :skip", "SELECT * FROM `entries` WHERE (`entry_note` IS NULL OR `caption` = :caption) ORDER BY `entry_id` ASC LIMIT :size OFFSET :skip").forEach { sql -> assertTrue(generated, generated.contains("@androidx.room3.Query(\"$sql\")")) }
    }
    @Test fun negativeOffset() = rejects("""@SelectAll(orderBy = "id", limit = 2, offset = -1) suspend fun bad(): List<Entry>""", "RK2801")
    @Test fun conflict() = rejects("""@SelectAll(orderBy = "id", limit = 2, paginated = true) suspend fun bad(size: Int, skip: Int): List<Entry>""", "RK2802")
    @Test fun offsetWithoutLimit() = rejects("""@SelectAll(orderBy = "id", offset = 2) suspend fun bad(): List<Entry>""", "RK2802")
    @Test fun noSort() = rejects("""@SelectAll(paginated = true) suspend fun bad(size: Int, skip: Int): List<Entry>""", "RK2803")
    @Test fun wrongType() = rejects("""@SelectAll(orderBy = "id", paginated = true) suspend fun bad(size: Long, skip: Int): List<Entry>""", "RK2805")
    @Test fun missingFilter() = rejects("""@SelectWhere("caption", orderBy = "id", paginated = true) suspend fun bad(size: Int, skip: Int): List<Entry>""", "RK1404")
}
