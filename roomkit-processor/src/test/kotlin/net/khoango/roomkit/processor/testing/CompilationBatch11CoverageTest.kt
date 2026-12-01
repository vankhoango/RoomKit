package net.khoango.roomkit.processor.testing

import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CompilationBatch11CoverageTest {
    @get:Rule val temporaryFolder = TemporaryFolder()
    private fun rejects(method: String, code: String) {
        val result = CompilationTestSupport(temporaryFolder.newFolder()).compile("""
            package fixture
            import androidx.room3.*
            import net.khoango.roomkit.*
            import kotlinx.coroutines.flow.Flow
            @Entity data class Entry(@PrimaryKey val id: Long)
            @Entity(tableName = "bad`table") data class BadTable(@PrimaryKey val id: Long)
            @RoomKitDao interface EntryDao {
                $method
            }
        """.trimIndent(), expectFailure = true)
        assertEquals(result.output, TaskOutcome.FAILED, result.task(":kspKotlin")?.outcome)
        assertTrue(result.output, result.output.contains("[RoomKit $code]"))
    }
    @Test fun allGeneric() = rejects("""@DeleteAll(entity = Entry::class) suspend fun <T> bad(): Int""", "RK1701")
    @Test fun allWrongReturn() = rejects("""@DeleteAll(entity = Entry::class) suspend fun bad(): Long""", "RK1704")
    @Test fun allNonEntity() = rejects("""@DeleteAll(entity = String::class) suspend fun bad(): Int""", "RK1707")
    @Test fun allBadTable() = rejects("""@DeleteAll(entity = BadTable::class) suspend fun bad(): Int""", "RK1708")
    @Test fun idWrongReturn() = rejects("""@DeleteById(entity = Entry::class) suspend fun bad(id: Long): Long""", "RK1804")
    @Test fun idsWrongReturn() = rejects("""@DeleteByIds(entity = Entry::class) suspend fun bad(ids: List<Long>): Long""", "RK2604")
    @Test fun whereWrongReturn() = rejects("""@DeleteWhere(entity = Entry::class, property = "id") suspend fun bad(id: Long): Long""", "RK2304")
}
