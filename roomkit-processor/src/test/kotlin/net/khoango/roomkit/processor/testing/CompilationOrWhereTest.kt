package net.khoango.roomkit.processor.testing

import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CompilationOrWhereTest {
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

    @Test
    fun generatesSql() {
        val support = CompilationTestSupport(temporaryFolder.newFolder())
        val result = support.compile(fixture("""
            @SelectWhere("caption", or = [WhereCondition("note", WhereOperator.IS_NULL)]) suspend fun find(caption: String): List<Entry>
            @SelectWhere("caption", and = [WhereCondition("id", WhereOperator.GREATER_THAN)], or = [WhereCondition("note", WhereOperator.IS_NULL), WhereCondition("id", WhereOperator.IN)]) fun mixed(caption: String, minId: Long, ids: List<Long>): Flow<List<Entry>>
            @SelectOne(property = "caption", or = [WhereCondition("note", WhereOperator.IS_NULL)]) suspend fun one(caption: String): Entry?
            @Count(entity = Entry::class, property = "caption", or = [WhereCondition("note", WhereOperator.IS_NULL)]) suspend fun count(caption: String): Long
            @Exists(entity = Entry::class, property = "caption", or = [WhereCondition("note", WhereOperator.IS_NULL)]) suspend fun exists(caption: String): Boolean
            @DeleteWhere(entity = Entry::class, property = "caption", or = [WhereCondition("note", WhereOperator.IS_NULL)]) suspend fun delete(caption: String): Int
            @SelectWhere("note", operator = WhereOperator.IS_NULL, or = [WhereCondition("id")]) suspend fun leading(id: Long): List<Entry>
            @SelectWhere("note", operator = WhereOperator.IS_NULL, or = [WhereCondition("id", WhereOperator.IS_NOT_NULL)]) suspend fun both(): List<Entry>
        """))
        assertEquals(TaskOutcome.SUCCESS, result.task(":compileKotlin")?.outcome)
        val generated = support.generatedDao("EntryDao")
        val simple = "(`caption` = :caption OR `entry_note` IS NULL)"
        listOf(
            "SELECT * FROM `entries` WHERE $simple",
            "SELECT * FROM `entries` WHERE ((`caption` = :caption AND `entry_id` > :minId) OR `entry_note` IS NULL OR `entry_id` IN (:ids))",
            "SELECT * FROM `entries` WHERE $simple LIMIT 1",
            "SELECT COUNT(*) FROM `entries` WHERE $simple",
            "SELECT EXISTS(SELECT 1 FROM `entries` WHERE $simple)",
            "DELETE FROM `entries` WHERE $simple",
            "SELECT * FROM `entries` WHERE (`entry_note` IS NULL OR `entry_id` = :id)",
            "SELECT * FROM `entries` WHERE (`entry_note` IS NULL OR `entry_id` IS NOT NULL)"
        ).forEach { sql -> assertTrue(generated, generated.contains(sql)) }
    }

    @Test fun missingParameter() = rejects("""@SelectWhere("caption", or = [WhereCondition("id")]) suspend fun bad(caption: String): List<Entry>""", "RK1404")
    @Test fun extraParameter() = rejects("""@SelectWhere("caption", or = [WhereCondition("note", WhereOperator.IS_NULL)]) suspend fun bad(caption: String, note: String): List<Entry>""", "RK1404")
    @Test fun unknownProperty() = rejects("""@SelectWhere("caption", or = [WhereCondition("missing")]) suspend fun bad(caption: String, value: String): List<Entry>""", "RK1406")
    @Test fun wrongType() = rejects("""@SelectWhere("caption", or = [WhereCondition("id")]) suspend fun bad(caption: String, id: String): List<Entry>""", "RK1411")
    @Test fun invalidCollection() = rejects("""@SelectWhere("caption", or = [WhereCondition("id", WhereOperator.IN)]) suspend fun bad(caption: String, id: Long): List<Entry>""", "RK1414")
    @Test fun unfilteredOr() = rejects("""@Count(entity = Entry::class, or = [WhereCondition("note", WhereOperator.IS_NULL)]) suspend fun bad(): Long""", "RK1402")
}
