package net.khoango.roomkit.processor.testing

import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CompilationSelectEdgeCoverageTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun rejects(vararg cases: Pair<String, String>) {
        val support = CompilationTestSupport(temporaryFolder.newFolder())
        val source = """
            package fixture
            import androidx.room3.*
            import kotlinx.coroutines.flow.Flow
            import net.khoango.roomkit.*
            @Entity data class Entry(@PrimaryKey val id: Long)
            data class Plain(val id: Long)
            @Entity data class NoKey(val id: Long)
            @Entity(tableName = "bad`table") data class BadTable(@PrimaryKey val id: Long)
            @Entity data class BadKey(@PrimaryKey @ColumnInfo(name = "bad`id") val id: Long)
        """.trimIndent() + cases.mapIndexed { index, (method, _) ->
            "\n@RoomKitDao interface InvalidDao$index { $method }\n"
        }.joinToString("")
        val result = support.compile(source, expectFailure = true)
        assertEquals(TaskOutcome.FAILED, result.task(":kspKotlin")?.outcome)
        cases.forEach { (method, code) ->
            assertTrue("Expected $code for $method\n${result.output}", result.output.contains("[RoomKit $code]"))
        }
    }

    @Test
    fun allGeneric() = rejects(
        """@SelectAll suspend fun <T> bad(): List<Entry>""" to "RK1102",
    )

    @Test
    fun allScalar() = rejects(
        """@SelectAll suspend fun bad(): Long""" to "RK1104",
    )

    @Test
    fun allNonEntity() = rejects(
        """@SelectAll suspend fun bad(): List<Plain>""" to "RK1105",
    )

    @Test
    fun allBacktickTable() = rejects(
        """@SelectAll suspend fun bad(): List<BadTable>""" to "RK2704",
    )

    @Test
    fun allBlankSort() = rejects(
        """@SelectAll(orderBy = " ") suspend fun bad(): List<Entry>""" to "RK1108",
    )

    @Test
    fun idExtension() = rejects(
        """@SelectById suspend fun String.bad(id: Long): Entry?""" to "RK1201",
    )

    @Test
    fun idNoKey() = rejects(
        """@SelectById suspend fun bad(id: Long): NoKey?""" to "RK1206",
    )

    @Test
    fun idVararg() = rejects(
        """@SelectById suspend fun bad(vararg id: Long): Entry?""" to "RK1209",
    )

    @Test
    fun idBacktickColumn() = rejects(
        """@SelectById suspend fun bad(id: Long): BadKey?""" to "RK1212",
    )

    @Test
    fun idSuspendFlow() = rejects(
        """@SelectById suspend fun bad(id: Long): Flow<Entry?>""" to "RK1205",
    )

    @Test
    fun idsGeneric() = rejects(
        """@SelectByIds suspend fun <T> bad(ids: List<Long>): List<Entry>""" to "RK2501",
    )

    @Test
    fun idsScalarResult() = rejects(
        """@SelectByIds suspend fun bad(ids: List<Long>): Entry""" to "RK2503",
    )

    @Test
    fun idsNonEntity() = rejects(
        """@SelectByIds suspend fun bad(ids: List<Long>): List<Plain>""" to "RK2504",
    )

    @Test
    fun idsNoParameter() = rejects(
        """@SelectByIds suspend fun bad(): List<Entry>""" to "RK2507",
    )

    @Test
    fun idsVararg() = rejects(
        """@SelectByIds suspend fun bad(vararg ids: Long): List<Entry>""" to "RK2509",
    )

    @Test
    fun idsBacktickColumn() = rejects(
        """@SelectByIds suspend fun bad(ids: List<Long>): List<BadKey>""" to "RK2512",
    )

    @Test
    fun whereExtension() = rejects(
        """@SelectWhere("id") suspend fun String.bad(id: Long): List<Entry>""" to "RK1301",
    )

    @Test
    fun whereStarFlow() = rejects(
        """@SelectWhere("id") fun bad(id: Long): Flow<*>""" to "RK1303",
    )

    @Test
    fun whereScalar() = rejects(
        """@SelectWhere("id") suspend fun bad(id: Long): Entry""" to "RK1304",
    )

    @Test
    fun whereNullableElement() = rejects(
        """@SelectWhere("id") suspend fun bad(id: Long): List<Entry?>""" to "RK1305",
    )

    @Test
    fun whereNonEntity() = rejects(
        """@SelectWhere("id") suspend fun bad(id: Long): List<Plain>""" to "RK1307",
    )

    @Test
    fun whereInvalidLimit() = rejects(
        """@SelectWhere("id", limit = -2) suspend fun bad(id: Long): List<Entry>""" to "RK1309",
    )

    @Test
    fun whereBacktickTable() = rejects(
        """@SelectWhere("id") suspend fun bad(id: Long): List<BadTable>""" to "RK1311",
    )

    @Test
    fun oneGeneric() = rejects(
        """@SelectOne suspend fun <T> bad(): Entry?""" to "RK2401",
    )

    @Test
    fun oneNullableFlow() = rejects(
        """@SelectOne fun bad(): Flow<Entry?>?""" to "RK2403",
    )

    @Test
    fun oneBacktickTable() = rejects(
        """@SelectOne suspend fun bad(): BadTable?""" to "RK2409",
    )

    @Test
    fun countStarFlow() = rejects(
        """@Count(entity = Entry::class) fun bad(): Flow<*>""" to "RK1503",
    )

    @Test
    fun countNullableScalar() = rejects(
        """@Count(entity = Entry::class) suspend fun bad(): Long?""" to "RK1504",
    )

    @Test
    fun countNonEntity() = rejects(
        """@Count(entity = Plain::class) suspend fun bad(): Long""" to "RK1507",
    )

    @Test
    fun countBacktickTable() = rejects(
        """@Count(entity = BadTable::class) suspend fun bad(): Long""" to "RK1508",
    )

    @Test
    fun existsGeneric() = rejects(
        """@Exists(entity = Entry::class) suspend fun <T> bad(): Boolean""" to "RK1601",
    )

    @Test
    fun existsStarFlow() = rejects(
        """@Exists(entity = Entry::class) fun bad(): Flow<*>""" to "RK1603",
    )

    @Test
    fun existsNullableScalar() = rejects(
        """@Exists(entity = Entry::class) fun bad(): Flow<Boolean?>""" to "RK1604",
    )

    @Test
    fun existsNonEntity() = rejects(
        """@Exists(entity = Plain::class) suspend fun bad(): Boolean""" to "RK1607",
    )

    @Test
    fun existsBacktickTable() = rejects(
        """@Exists(entity = BadTable::class) suspend fun bad(): Boolean""" to "RK1608",
    )
}
