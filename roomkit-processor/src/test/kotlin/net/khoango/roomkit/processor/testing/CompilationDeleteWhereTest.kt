package net.khoango.roomkit.processor.testing

import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CompilationDeleteWhereTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun fixture(methods: String, extra: String = "", dao: String = "interface"): String = """
        package fixture
        import androidx.room3.*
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
    fun generatesFilteredSql() {
        val support = CompilationTestSupport(temporaryFolder.newFolder())
        val result = support.compile(fixture("""
            @DeleteWhere(entity = Entry::class, property = "caption")
            suspend fun remove(text: String): Int
            @DeleteWhere(entity = Entry::class, property = "id", operator = WhereOperator.GREATER_THAN_OR_EQUAL,
                and = [WhereCondition("id", WhereOperator.LESS_THAN_OR_EQUAL)])
            suspend fun range(min: Long, max: Long): Int
            @DeleteWhere(entity = Entry::class, property = "caption", operator = WhereOperator.LIKE)
            suspend fun matching(pattern: String)
        """))
        assertEquals(TaskOutcome.SUCCESS, result.task(":compileKotlin")?.outcome)
        val generated = support.generatedDao("EntryDao")
        listOf(
            "DELETE FROM `entries` WHERE `caption` = :text",
            "DELETE FROM `entries` WHERE `id` >= :min AND `id` <= :max",
            "DELETE FROM `entries` WHERE `caption` LIKE :pattern",
        ).forEach { sql -> assertTrue(generated, generated.contains("@androidx.room3.Query(\"$sql\")")) }
    }

    @Test
    fun blankProperty() = rejects("""
        @DeleteWhere(entity = Entry::class, property = "")
        suspend fun bad(): Int
    """, "RK2309")

    @Test
    fun unknownProperty() = rejects("""
        @DeleteWhere(entity = Entry::class, property = "missing")
        suspend fun bad(id: Long): Int
    """, "RK1406")

    @Test
    fun missingParameter() = rejects("""
        @DeleteWhere(entity = Entry::class, property = "id")
        suspend fun bad(): Int
    """, "RK1404")

    @Test
    fun wrongType() = rejects("""
        @DeleteWhere(entity = Entry::class, property = "id")
        suspend fun bad(id: String): Int
    """, "RK1411")

    @Test
    fun wrongReturn() = rejects("""
        @DeleteWhere(entity = Entry::class, property = "id")
        suspend fun bad(id: Long): Boolean
    """, "RK2304")

    @Test
    fun nonSuspend() = rejects("""
        @DeleteWhere(entity = Entry::class, property = "id")
        fun bad(id: Long): Int
    """, "RK2302")
}
