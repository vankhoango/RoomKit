package net.khoango.roomkit.processor.testing

import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CompilationSortPaginationEdgeCoverageTest {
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

        @Entity data class BadColumn(@PrimaryKey @ColumnInfo(name = "bad`id") val id: Long)
        @Entity data class Aliased(@PrimaryKey @ColumnInfo(name = "key") val id: Long, @ColumnInfo(name = "KEY") val other: Long)

        @RoomKitDao
        $dao EntryDao {
            $methods
        }
        $extra
    """.trimIndent()

    private fun rejects(method: String, code: String, extra: String = "", dao: String = "interface") {
        val support = CompilationTestSupport(temporaryFolder.newFolder())
        val result = support.compile(fixture(method, extra, dao), expectFailure = true)
        assertEquals(result.output, TaskOutcome.FAILED, result.task(":kspKotlin")?.outcome)
        assertTrue(result.output, result.output.contains("[RoomKit $code]"))
    }

    @Test fun descendingConflict() = rejects("""@SelectWhere("id", descending = true, sort = [SortCondition("id")]) suspend fun bad(id: Long): List<Entry>""", "RK2701")
    @Test fun descendingWithoutOrder() = rejects("""@SelectWhere("id", descending = true) suspend fun bad(id: Long): List<Entry>""", "RK1309")
    @Test fun unknownLegacySort() = rejects("""@SelectWhere("id", orderBy = "missing") suspend fun bad(id: Long): List<Entry>""", "RK1310")
    @Test fun backtickSort() = rejects("""@SelectAll(sort = [SortCondition("id")]) suspend fun bad(): List<BadColumn>""", "RK2704")
    @Test fun caseInsensitiveDuplicate() = rejects("""@SelectAll(sort = [SortCondition("id"), SortCondition("other")]) suspend fun bad(): List<Aliased>""", "RK2703")
    @Test fun dynamicOffsetConflict() = rejects("""@SelectWhere("id", orderBy = "id", offset = 1, paginated = true) suspend fun bad(id: Long, size: Int, skip: Int): List<Entry>""", "RK2802")
    @Test fun staticOffsetWithoutSort() = rejects("""@SelectAll(limit = 2, offset = 1) suspend fun bad(): List<Entry>""", "RK2803")
    @Test fun missingPaginationParameters() = rejects("""@SelectWhere("id", orderBy = "id", paginated = true) suspend fun bad(id: Long): List<Entry>""", "RK2804")
    @Test fun nullablePagination() = rejects("""@SelectAll(orderBy = "id", paginated = true) suspend fun bad(size: Int?, skip: Int): List<Entry>""", "RK2805")
    @Test fun keywordPagination() = rejects("""@SelectAll(orderBy = "id", paginated = true) suspend fun bad(`when`: Int, skip: Int): List<Entry>""", "RK2805")
    @Test fun varargPagination() = rejects("""@SelectAll(orderBy = "id", paginated = true) suspend fun bad(size: Int, vararg skip: Int): List<Entry>""", "RK2805")

    @Test fun generatesAdditionalSql() {
        val support = CompilationTestSupport(temporaryFolder.newFolder())
        val result = support.compile(fixture("""
            @SelectAll(limit = 0) suspend fun empty(): List<Entry>
            @SelectWhere("id", orderBy = "caption", descending = true, limit = 0) suspend fun sorted(id: Long): List<Entry>
        """))
        assertEquals(TaskOutcome.SUCCESS, result.task(":compileKotlin")?.outcome)
        val generated = support.generatedDao("EntryDao")
        assertTrue(generated, generated.contains("@androidx.room3.Query(\"SELECT * FROM `entries` LIMIT 0\")"))
        assertTrue(generated, generated.contains("@androidx.room3.Query(\"SELECT * FROM `entries` WHERE `entry_id` = :id ORDER BY `caption` DESC LIMIT 0\")"))
    }
}
