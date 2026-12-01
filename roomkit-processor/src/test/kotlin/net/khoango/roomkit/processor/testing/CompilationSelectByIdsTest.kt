package net.khoango.roomkit.processor.testing

import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CompilationSelectByIdsTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun fixture(methods: String, extra: String = "", dao: String = "interface"): String = """
        package fixture
        import androidx.room3.*
        import kotlinx.coroutines.flow.Flow
        import net.khoango.roomkit.*

        @Entity(tableName = "entries")
        data class Entry(@PrimaryKey @ColumnInfo(name = "entry_id") val id: Long, val caption: String)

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
    fun generatesSql() {
        val support = CompilationTestSupport(temporaryFolder.newFolder())
        val result = support.compile(fixture("""
            @SelectByIds suspend fun find(ids: List<Long>): List<Entry>
            @SelectByIds fun observe(keys: Set<Long>): Flow<List<Entry>>
            @SelectByIds suspend fun collect(values: Collection<Long>): List<Entry>
        """))
        assertEquals(TaskOutcome.SUCCESS, result.task(":compileKotlin")?.outcome)
        val generated = support.generatedDao("EntryDao")
        listOf("ids", "keys", "values").forEach { name ->
            assertTrue(generated, generated.contains("SELECT * FROM `entries` WHERE `entry_id` IN (:$name)"))
        }
    }

    @Test
    fun wrongElement() = rejects("@SelectByIds suspend fun bad(ids: List<String>): List<Entry>", "RK2511")

    @Test
    fun nullableElement() = rejects("@SelectByIds suspend fun bad(ids: List<Long?>): List<Entry>", "RK2513")

    @Test
    fun nullableCollection() = rejects("@SelectByIds suspend fun bad(ids: List<Long>?): List<Entry>", "RK2513")

    @Test
    fun scalar() = rejects("@SelectByIds suspend fun bad(ids: Long): List<Entry>", "RK2513")

    @Test
    fun composite() = rejects("@SelectByIds suspend fun bad(ids: List<Long>): List<Composite>", "RK2506")

    @Test
    fun wrongMode() = rejects("@SelectByIds fun bad(ids: List<Long>): List<Entry>", "RK2505")

    @Test
    fun nullableResult() = rejects("@SelectByIds suspend fun bad(ids: List<Long>): List<Entry>?", "RK2503")
}
