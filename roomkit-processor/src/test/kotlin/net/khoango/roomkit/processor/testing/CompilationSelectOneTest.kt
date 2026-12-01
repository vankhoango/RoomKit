package net.khoango.roomkit.processor.testing

import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CompilationSelectOneTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun fixture(methods: String, extra: String = "", dao: String = "interface"): String = """
        package fixture
        import androidx.room3.*
        import kotlinx.coroutines.flow.Flow
        import net.khoango.roomkit.*

        @Entity(tableName = "entries")
        data class Entry(@PrimaryKey val id: Long, val caption: String)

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
            @SelectOne(orderBy = "id", descending = true)
            suspend fun latest(): Entry?
            @SelectOne(property = "caption", orderBy = "id")
            fun matching(text: String): Flow<Entry?>
            @SelectOne(property = "id", operator = WhereOperator.GREATER_THAN_OR_EQUAL,
                and = [WhereCondition("id", WhereOperator.LESS_THAN_OR_EQUAL)])
            suspend fun range(min: Long, max: Long): Entry?
        """))
        assertEquals(TaskOutcome.SUCCESS, result.task(":compileKotlin")?.outcome)
        val generated = support.generatedDao("EntryDao")
        listOf(
            "SELECT * FROM `entries` ORDER BY `id` DESC LIMIT 1",
            "SELECT * FROM `entries` WHERE `caption` = :text ORDER BY `id` ASC LIMIT 1",
            "SELECT * FROM `entries` WHERE `id` >= :min AND `id` <= :max LIMIT 1",
        ).forEach { sql -> assertTrue(generated, generated.contains("@androidx.room3.Query(\"$sql\")")) }
    }

    @Test
    fun nonNullable() = rejects("""
        @SelectOne
 suspend fun bad(): Entry
    """, "RK2403")

    @Test
    fun wrongMode() = rejects("""
        @SelectOne
 fun bad(): Entry?
    """, "RK2405")

    @Test
    fun unknownSort() = rejects("""
        @SelectOne(orderBy = "missing")
 suspend fun bad(): Entry?
    """, "RK2408")

    @Test
    fun descendingWithoutSort() = rejects("""
        @SelectOne(descending = true)
 suspend fun bad(): Entry?
    """, "RK2407")

    @Test
    fun unexpectedParameter() = rejects("""
        @SelectOne
 suspend fun bad(id: Long): Entry?
    """, "RK1402")

    @Test
    fun wrongType() = rejects("""
        @SelectOne(property = "id")
 suspend fun bad(id: String): Entry?
    """, "RK1411")
}
