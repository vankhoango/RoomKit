package net.khoango.roomkit.processor.testing

import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CompilationWhereEdgeCoverageTest {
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

    @Test fun nullableScalar() = rejects("""@SelectWhere("caption") suspend fun bad(value: String?): List<Entry>""", "RK1411")
    @Test fun invalidName() = rejects("""@SelectWhere("id") suspend fun bad(`bad-name`: Long): List<Entry>""", "RK1409")
    @Test fun keywordName() = rejects("""@SelectWhere("id") suspend fun bad(`when`: Long): List<Entry>""", "RK1409")
    @Test fun varargCondition() = rejects("""@SelectWhere("id") suspend fun bad(vararg value: Long): List<Entry>""", "RK1409")
    @Test fun backtickColumn() = rejects("""@SelectWhere("id", operator = WhereOperator.IS_NULL) suspend fun bad(): List<BadColumn>""", "RK1413")
    @Test fun unfilteredAnd() = rejects("""@Count(entity = Entry::class, and = [WhereCondition("id")]) suspend fun bad(): Long""", "RK1402")
    @Test fun unfilteredParameter() = rejects("""@Exists(entity = Entry::class) suspend fun bad(id: Long): Boolean""", "RK1402")

    @Test fun generatesAdditionalSql() {
        val support = CompilationTestSupport(temporaryFolder.newFolder())
        val result = support.compile(fixture("""
            @SelectWhere("id", operator = WhereOperator.NOT_EQUAL) suspend fun neq(value: Long): List<Entry>
            @SelectWhere("id", operator = WhereOperator.LESS_THAN_OR_EQUAL) suspend fun le(value: Long): List<Entry>
            @SelectWhere("id", operator = WhereOperator.GREATER_THAN_OR_EQUAL) suspend fun ge(value: Long): List<Entry>
        """))
        assertEquals(TaskOutcome.SUCCESS, result.task(":compileKotlin")?.outcome)
        val generated = support.generatedDao("EntryDao")
        assertTrue(generated, generated.contains("@androidx.room3.Query(\"SELECT * FROM `entries` WHERE `entry_id` != :value\")"))
        assertTrue(generated, generated.contains("@androidx.room3.Query(\"SELECT * FROM `entries` WHERE `entry_id` <= :value\")"))
        assertTrue(generated, generated.contains("@androidx.room3.Query(\"SELECT * FROM `entries` WHERE `entry_id` >= :value\")"))
    }
}
