package net.khoango.roomkit.processor.testing

import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CompilationMultiSortTest {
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
            @SelectAll(sort = [SortCondition("caption"), SortCondition("id", true)]) fun all(): Flow<List<Entry>>
            @SelectWhere("note", operator = WhereOperator.IS_NOT_NULL, sort = [SortCondition("caption"), SortCondition("id", true)], limit = 2) suspend fun filtered(): List<Entry>
            @SelectOne(sort = [SortCondition("caption"), SortCondition("id", true)]) suspend fun one(): Entry?
        """))
        assertEquals(TaskOutcome.SUCCESS, result.task(":compileKotlin")?.outcome)
        val generated = support.generatedDao("EntryDao")
        val sort = " ORDER BY `caption` ASC, `entry_id` DESC"
        listOf("SELECT * FROM `entries`$sort", "SELECT * FROM `entries` WHERE `entry_note` IS NOT NULL$sort LIMIT 2", "SELECT * FROM `entries`$sort LIMIT 1").forEach { sql -> assertTrue(generated, generated.contains("@androidx.room3.Query(\"$sql\")")) }
    }
    @Test fun conflict() = rejects("""@SelectAll(orderBy = "id", sort = [SortCondition("caption")]) suspend fun bad(): List<Entry>""", "RK2701")
    @Test fun unknown() = rejects("""@SelectOne(sort = [SortCondition("missing")]) suspend fun bad(): Entry?""", "RK2702")
    @Test fun duplicate() = rejects("""@SelectAll(sort = [SortCondition("id"), SortCondition("id", true)]) suspend fun bad(): List<Entry>""", "RK2703")
    @Test fun blank() = rejects("""@SelectAll(sort = [SortCondition(" ")]) suspend fun bad(): List<Entry>""", "RK2702")
}
