package net.khoango.roomkit.processor.testing

import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CompilationBatch10CoverageTest {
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
    @Test fun invalidLimit() = rejects("""@SelectAll(limit = -2) suspend fun bad(): List<Entry>""", "RK1107")
    @Test fun descendingWithoutSort() = rejects("""@SelectAll(descending = true) suspend fun bad(): List<Entry>""", "RK1109")
    @Test fun unknownSort() = rejects("""@SelectAll(orderBy = "missing") suspend fun bad(): List<Entry>""", "RK1106")
    @Test fun wrongPaginationCount() = rejects("""@SelectAll(paginated = true) suspend fun bad(limit: Int): List<Entry>""", "RK1101")
}
