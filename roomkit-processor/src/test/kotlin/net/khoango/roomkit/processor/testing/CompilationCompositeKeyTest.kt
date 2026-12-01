package net.khoango.roomkit.processor.testing

import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CompilationCompositeKeyTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun fixture(methods: String, extra: String = "", dao: String = "interface"): String = """
        package fixture
        import androidx.room3.*
        import kotlinx.coroutines.flow.Flow
        import net.khoango.roomkit.*

        @Entity(tableName = "entries")
        data class Entry(@PrimaryKey @ColumnInfo(name = "entry_id") val id: Long, val caption: String)

        @Entity(tableName = "memberships", primaryKeys = ["user_id", "group_id"])
        data class Composite(@ColumnInfo(name = "user_id") val user: Long, @ColumnInfo(name = "group_id") val group: String)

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
            @SelectById suspend fun find(u: Long, g: String): Composite?
            @SelectById fun observe(u: Long, g: String): Flow<Composite?>
            @DeleteById(entity = Composite::class) suspend fun remove(u: Long, g: String): Int
            @DeleteById(entity = Composite::class) suspend fun clear(u: Long, g: String)
        """))
        assertEquals(TaskOutcome.SUCCESS, result.task(":compileKotlin")?.outcome)
        val generated = support.generatedDao("EntryDao")
        for (verb in listOf("SELECT *", "DELETE")) {
            assertTrue(generated, generated.contains("$verb FROM `memberships` WHERE `user_id` = :u AND `group_id` = :g"))
        }
    }
    @Test fun wrongOrder() = rejects("@SelectById suspend fun bad(g: String, u: Long): Composite?", "RK1211")
    @Test fun nullableKey() = rejects("@DeleteById(entity = Composite::class) suspend fun bad(u: Long, g: String?): Int", "RK1813")
    @Test fun extraKey() = rejects("@SelectById suspend fun bad(u: Long, g: String, extra: Long): Composite?", "RK1207")
    @Test fun missingKey() = rejects("@DeleteById(entity = Composite::class) suspend fun bad(u: Long): Int", "RK1809")
}
