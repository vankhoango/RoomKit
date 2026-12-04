package net.khoango.roomkit.compiler.testing

import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CompilationConstantWhereTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun fixture(methods: String, extra: String = "", dao: String = "interface"): String = """
        package fixture
        import androidx.room3.*
        import kotlinx.coroutines.flow.Flow
        import net.khoango.roomkit.*

        @Entity(tableName = "entries")
        data class Entry(@PrimaryKey @ColumnInfo(name = "entry_id") val id: Long, val caption: String, @ColumnInfo(name = "entry_note") val note: String?, val completed: Boolean = false)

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
            @SelectWhere("completed", value = "true") suspend fun find(): List<Entry>
            @SelectOne(property = "caption", value = "O'Reilly") suspend fun one(): Entry?
            @Count(entity = Entry::class, property = "id", value = "42") suspend fun count(): Long
            @Exists(entity = Entry::class, property = "completed", value = "false") suspend fun exists(): Boolean
            @DeleteWhere(entity = Entry::class, property = "caption", value = "") suspend fun delete(): Int
            @SelectWhere("completed", value = "true", and = [WhereCondition("id")], or = [WhereCondition("caption", value = "active")], orderBy = "id", paginated = true) suspend fun mixed(id: Long, limit: Int, offset: Int): List<Entry>
        """))
        assertEquals(TaskOutcome.SUCCESS, result.task(":compileKotlin")?.outcome)
        val generated = support.generatedDao("EntryDao")
        listOf(
            "WHERE `completed` = 1",
            "WHERE `caption` = 'O''Reilly' LIMIT 1",
            "WHERE `entry_id` = 42",
            "WHERE `completed` = 0",
            "WHERE `caption` = ''",
            "WHERE ((`completed` = 1 AND `entry_id` = :id) OR `caption` = 'active')"
        ).forEach { sql -> assertTrue(generated, generated.contains(sql)) }
    }

    @Test fun invalidBoolean() = rejects("""@SelectWhere("completed", value = "yes") suspend fun bad(): List<Entry>""", "RK1415")
    @Test fun invalidNumber() = rejects("""@SelectWhere("id", value = "1 OR 1=1") suspend fun bad(): List<Entry>""", "RK1415")
    @Test fun invalidOperator() = rejects("""@SelectWhere("caption", operator = WhereOperator.IN, value = "a") suspend fun bad(): List<Entry>""", "RK1415")
    @Test fun extraParameter() = rejects("""@SelectWhere("id", value = "1") suspend fun bad(id: Long): List<Entry>""", "RK1404")
    @Test fun unfilteredConstant() = rejects("""@Count(entity = Entry::class, value = "1") suspend fun bad(): Long""", "RK1402")
}
