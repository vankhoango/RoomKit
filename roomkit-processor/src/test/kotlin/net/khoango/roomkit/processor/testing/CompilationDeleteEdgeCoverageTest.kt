package net.khoango.roomkit.processor.testing

import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CompilationDeleteEdgeCoverageTest {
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
    fun idGeneric() = rejects(
        """@DeleteById(entity = Entry::class) suspend fun <T> bad(id: Long): Int""" to "RK1801",
    )

    @Test
    fun idNoParameter() = rejects(
        """@DeleteById(entity = Entry::class) suspend fun bad(): Int""" to "RK1802",
    )

    @Test
    fun idNullableReturn() = rejects(
        """@DeleteById(entity = Entry::class) suspend fun bad(id: Long): Int?""" to "RK1804",
    )

    @Test
    fun idNonEntity() = rejects(
        """@DeleteById(entity = Plain::class) suspend fun bad(id: Long): Int""" to "RK1807",
    )

    @Test
    fun idNoKey() = rejects(
        """@DeleteById(entity = NoKey::class) suspend fun bad(id: Long): Int""" to "RK1808",
    )

    @Test
    fun idVararg() = rejects(
        """@DeleteById(entity = Entry::class) suspend fun bad(vararg id: Long): Int""" to "RK1811",
    )

    @Test
    fun idBadTable() = rejects(
        """@DeleteById(entity = BadTable::class) suspend fun bad(id: Long): Int""" to "RK1814",
    )

    @Test
    fun idBadColumn() = rejects(
        """@DeleteById(entity = BadKey::class) suspend fun bad(id: Long): Int""" to "RK1814",
    )

    @Test
    fun idsGeneric() = rejects(
        """@DeleteByIds(entity = Entry::class) suspend fun <T> bad(ids: List<Long>): Int""" to "RK2601",
    )

    @Test
    fun idsNullableReturn() = rejects(
        """@DeleteByIds(entity = Entry::class) suspend fun bad(ids: List<Long>): Int?""" to "RK2604",
    )

    @Test
    fun idsNonEntity() = rejects(
        """@DeleteByIds(entity = Plain::class) suspend fun bad(ids: List<Long>): Int""" to "RK2607",
    )

    @Test
    fun idsVararg() = rejects(
        """@DeleteByIds(entity = Entry::class) suspend fun bad(vararg ids: Long): Int""" to "RK2611",
    )

    @Test
    fun idsBadTable() = rejects(
        """@DeleteByIds(entity = BadTable::class) suspend fun bad(ids: List<Long>): Int""" to "RK2614",
    )

    @Test
    fun idsBadColumn() = rejects(
        """@DeleteByIds(entity = BadKey::class) suspend fun bad(ids: List<Long>): Int""" to "RK2614",
    )

    @Test
    fun whereGeneric() = rejects(
        """@DeleteWhere(entity = Entry::class, property = "id") suspend fun <T> bad(id: Long): Int""" to "RK2301",
    )

    @Test
    fun whereNullableReturn() = rejects(
        """@DeleteWhere(entity = Entry::class, property = "id") suspend fun bad(id: Long): Int?""" to "RK2304",
    )

    @Test
    fun whereNonEntity() = rejects(
        """@DeleteWhere(entity = Plain::class, property = "id") suspend fun bad(id: Long): Int""" to "RK2307",
    )

    @Test
    fun whereBadTable() = rejects(
        """@DeleteWhere(entity = BadTable::class, property = "id") suspend fun bad(id: Long): Int""" to "RK2308",
    )

}
