package net.khoango.roomkit.processor.testing

import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CompilationBatch12CoverageTest {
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
    @Test fun countNullableFlow() = rejects("""@Count(entity = Entry::class) fun bad(): Flow<Long>?""", "RK1504")
    @Test fun countNullableElement() = rejects("""@Count(entity = Entry::class) fun bad(): Flow<Long?>""", "RK1504")
    @Test fun countWrongScalar() = rejects("""@Count(entity = Entry::class) suspend fun bad(): Int""", "RK1504")
    @Test fun existsNullableFlow() = rejects("""@Exists(entity = Entry::class) fun bad(): Flow<Boolean>?""", "RK1604")
    @Test fun existsNullableElement() = rejects("""@Exists(entity = Entry::class) fun bad(): Flow<Boolean?>""", "RK1604")
    @Test fun existsWrongScalar() = rejects("""@Exists(entity = Entry::class) suspend fun bad(): Int""", "RK1604")
    @Test fun oneNonSuspend() = rejects("""@SelectOne fun bad(): Entry?""", "RK2405")
    @Test fun oneSuspendFlow() = rejects("""@SelectOne suspend fun bad(): Flow<Entry?>""", "RK2405")
}
