package net.khoango.roomkit.processor.testing

import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CompilationNullWhereTest {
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
            @SelectWhere("note", operator = WhereOperator.IS_NULL) suspend fun find(): List<Entry>
            @SelectWhere("note", operator = WhereOperator.IS_NOT_NULL) fun observe(): Flow<List<Entry>>
            @SelectOne(property = "note", operator = WhereOperator.IS_NULL) suspend fun one(): Entry?
            @Count(entity = Entry::class, property = "note", operator = WhereOperator.IS_NULL) suspend fun count(): Long
            @Exists(entity = Entry::class, property = "note", operator = WhereOperator.IS_NOT_NULL) suspend fun exists(): Boolean
            @DeleteWhere(entity = Entry::class, property = "note", operator = WhereOperator.IS_NOT_NULL) suspend fun delete(): Int
            @SelectWhere("id", and = [WhereCondition("note", WhereOperator.IS_NULL), WhereCondition("caption", WhereOperator.IN)]) suspend fun mixed(id: Long, captions: List<String>): List<Entry>
            @SelectWhere("note", operator = WhereOperator.IS_NULL, and = [WhereCondition("id")]) suspend fun leading(id: Long): List<Entry>
            @SelectWhere("note", operator = WhereOperator.IS_NULL, and = [WhereCondition("id", WhereOperator.IS_NOT_NULL)]) suspend fun both(): List<Entry>
        """))
        assertEquals(TaskOutcome.SUCCESS, result.task(":compileKotlin")?.outcome)
        val generated = support.generatedDao("EntryDao")
        listOf(
            "SELECT * FROM `entries` WHERE `entry_note` IS NULL",
            "SELECT * FROM `entries` WHERE `entry_note` IS NOT NULL",
            "SELECT * FROM `entries` WHERE `entry_note` IS NULL LIMIT 1",
            "SELECT COUNT(*) FROM `entries` WHERE `entry_note` IS NULL",
            "SELECT EXISTS(SELECT 1 FROM `entries` WHERE `entry_note` IS NOT NULL)",
            "DELETE FROM `entries` WHERE `entry_note` IS NOT NULL",
            "SELECT * FROM `entries` WHERE `entry_id` = :id AND `entry_note` IS NULL AND `caption` IN (:captions)",
            "SELECT * FROM `entries` WHERE `entry_note` IS NULL AND `entry_id` = :id",
            "SELECT * FROM `entries` WHERE `entry_note` IS NULL AND `entry_id` IS NOT NULL"
        ).forEach { sql -> assertTrue(generated, generated.contains(sql)) }
    }

    @Test
    fun extraParameter() = rejects("@SelectWhere(\"note\", operator = WhereOperator.IS_NULL) suspend fun bad(note: String): List<Entry>", "RK1404")

    @Test
    fun missingParameter() = rejects("@SelectWhere(\"note\", operator = WhereOperator.IS_NULL, and = [WhereCondition(\"id\")]) suspend fun bad(): List<Entry>", "RK1404")

    @Test
    fun unknownProperty() = rejects("@SelectWhere(\"missing\", operator = WhereOperator.IS_NOT_NULL) suspend fun bad(): List<Entry>", "RK1406")

    @Test
    fun wrongMixedType() = rejects("@SelectWhere(\"note\", operator = WhereOperator.IS_NULL, and = [WhereCondition(\"id\")]) suspend fun bad(id: String): List<Entry>", "RK1411")

    @Test
    fun unfilteredNullOperator() = rejects("@Count(entity = Entry::class, operator = WhereOperator.IS_NULL) suspend fun bad(): Long", "RK1402")
}
