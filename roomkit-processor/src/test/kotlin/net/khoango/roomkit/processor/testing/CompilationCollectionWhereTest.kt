package net.khoango.roomkit.processor.testing

import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CompilationCollectionWhereTest {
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
            @SelectWhere("id", operator = WhereOperator.IN) suspend fun find(ids: List<Long>): List<Entry>
            @SelectWhere("id", operator = WhereOperator.NOT_IN) fun observe(keys: Set<Long>): Flow<List<Entry>>
            @SelectOne(property = "id", operator = WhereOperator.IN) suspend fun one(values: Collection<Long>): Entry?
            @Count(entity = Entry::class, property = "id", operator = WhereOperator.NOT_IN) suspend fun count(ids: List<Long>): Long
            @Exists(entity = Entry::class, property = "id", operator = WhereOperator.IN) suspend fun exists(ids: List<Long>): Boolean
            @DeleteWhere(entity = Entry::class, property = "id", operator = WhereOperator.NOT_IN) suspend fun delete(ids: List<Long>): Int
            @SelectWhere("caption", and = [WhereCondition("id", WhereOperator.IN)]) suspend fun mixed(caption: String, ids: List<Long>): List<Entry>
        """))
        assertEquals(TaskOutcome.SUCCESS, result.task(":compileKotlin")?.outcome)
        val generated = support.generatedDao("EntryDao")
        listOf(
            "SELECT * FROM `entries` WHERE `entry_id` IN (:ids)",
            "SELECT * FROM `entries` WHERE `entry_id` NOT IN (:keys)",
            "SELECT * FROM `entries` WHERE `entry_id` IN (:values) LIMIT 1",
            "SELECT COUNT(*) FROM `entries` WHERE `entry_id` NOT IN (:ids)",
            "SELECT EXISTS(SELECT 1 FROM `entries` WHERE `entry_id` IN (:ids))",
            "DELETE FROM `entries` WHERE `entry_id` NOT IN (:ids)",
            "SELECT * FROM `entries` WHERE `caption` = :caption AND `entry_id` IN (:ids)"
        ).forEach { sql -> assertTrue(generated, generated.contains(sql)) }
    }

    @Test
    fun wrongElement() = rejects("@SelectWhere(\"id\", operator = WhereOperator.IN) suspend fun bad(ids: List<String>): List<Entry>", "RK1411")

    @Test
    fun nullableElement() = rejects("@SelectWhere(\"id\", operator = WhereOperator.IN) suspend fun bad(ids: List<Long?>): List<Entry>", "RK1414")

    @Test
    fun nullableCollection() = rejects("@SelectWhere(\"id\", operator = WhereOperator.NOT_IN) suspend fun bad(ids: List<Long>?): List<Entry>", "RK1414")

    @Test
    fun scalar() = rejects("@SelectWhere(\"id\", operator = WhereOperator.IN) suspend fun bad(ids: Long): List<Entry>", "RK1414")

    @Test
    fun starProjection() = rejects("@SelectWhere(\"id\", operator = WhereOperator.NOT_IN) suspend fun bad(ids: List<*>): List<Entry>", "RK1414")

    @Test
    fun array() = rejects("@SelectWhere(\"id\", operator = WhereOperator.IN) suspend fun bad(ids: LongArray): List<Entry>", "RK1414")

    @Test
    fun scalarOperator() = rejects("@SelectWhere(\"id\", operator = WhereOperator.EQUAL) suspend fun bad(ids: List<Long>): List<Entry>", "RK1411")

}
