package net.khoango.roomkit.processor.testing

import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CompilationDeleteByIdsTest {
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
            @DeleteByIds(entity = Entry::class) suspend fun remove(ids: List<Long>): Int
            @DeleteByIds(entity = Entry::class) suspend fun clear(keys: Set<Long>)
            @DeleteByIds(entity = Entry::class) suspend fun collect(values: Collection<Long>): Int
        """))
        assertEquals(TaskOutcome.SUCCESS, result.task(":compileKotlin")?.outcome)
        val generated = support.generatedDao("EntryDao")
        listOf("ids", "keys", "values").forEach { name ->
            assertTrue(generated, generated.contains("DELETE FROM `entries` WHERE `entry_id` IN (:$name)"))
        }
    }

    @Test
    fun wrongElement() = rejects("@DeleteByIds(entity = Entry::class) suspend fun bad(ids: List<String>): Int", "RK2613")

    @Test
    fun nullableElement() = rejects("@DeleteByIds(entity = Entry::class) suspend fun bad(ids: List<Long?>): Int", "RK2615")

    @Test
    fun nullableCollection() = rejects("@DeleteByIds(entity = Entry::class) suspend fun bad(ids: List<Long>?): Int", "RK2615")

    @Test
    fun scalar() = rejects("@DeleteByIds(entity = Entry::class) suspend fun bad(ids: Long): Int", "RK2615")

    @Test
    fun wrongMode() = rejects("@DeleteByIds(entity = Entry::class) fun bad(ids: List<Long>): Int", "RK2602")

    @Test
    fun wrongReturn() = rejects("@DeleteByIds(entity = Entry::class) suspend fun bad(ids: List<Long>): Long", "RK2604")

    @Test
    fun noParameter() = rejects("@DeleteByIds(entity = Entry::class) suspend fun bad(): Int", "RK2602")

    @Test
    fun starProjection() = rejects("@DeleteByIds(entity = Entry::class) suspend fun bad(ids: List<*>): Int", "RK2615")

    @Test
    fun composite() = rejects("@DeleteByIds(entity = Composite::class) suspend fun bad(ids: List<Long>): Int", "RK2608")
}
