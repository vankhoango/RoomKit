package net.khoango.roomkit.processor.testing

import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CompilationSharedValidatorEdgeCoverageTest {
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

    @Test fun concreteMethod() = rejects("""@SelectByIds suspend fun bad(ids: List<Long>): List<Entry> = emptyList()""", "RK2501")
    @Test fun extensionMethod() = rejects("""@SelectByIds suspend fun String.bad(ids: List<Long>): List<Entry>""", "RK2501")
    @Test fun keywordParameter() = rejects("""@SelectByIds suspend fun bad(`class`: List<Long>): List<Entry>""", "RK2509")
    @Test fun nonSuspendList() = rejects("""@SelectByIds fun bad(ids: List<Long>): List<Entry>""", "RK2505")
    @Test fun suspendFlow() = rejects("""@SelectByIds suspend fun bad(ids: List<Long>): Flow<List<Entry>>""", "RK2505")
    @Test fun nullableFlow() = rejects("""@SelectByIds fun bad(ids: List<Long>): Flow<List<Entry>>?""", "RK2503")
    @Test fun nullableListInFlow() = rejects("""@SelectByIds fun bad(ids: List<Long>): Flow<List<Entry>?>""", "RK2503")

    @Test fun generatesAdditionalSql() {
        val support = CompilationTestSupport(temporaryFolder.newFolder())
        val result = support.compile(fixture("""
            @SelectByIds suspend fun find(_ids2: Collection<Long>): List<Entry>
        """))
        assertEquals(TaskOutcome.SUCCESS, result.task(":compileKotlin")?.outcome)
        val generated = support.generatedDao("EntryDao")
        assertTrue(generated, generated.contains("@androidx.room3.Query(\"SELECT * FROM `entries` WHERE `entry_id` IN (:_ids2)\")"))
    }
}
