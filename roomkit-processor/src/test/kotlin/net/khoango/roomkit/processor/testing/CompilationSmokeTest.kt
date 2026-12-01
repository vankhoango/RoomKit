package net.khoango.roomkit.processor.testing

import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CompilationSmokeTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun fixture(method: String): String = """
        package fixture

        import androidx.room3.ColumnInfo
        import androidx.room3.Entity
        import androidx.room3.PrimaryKey
        import net.khoango.roomkit.RoomKitDao
        import net.khoango.roomkit.DeleteAll
        import net.khoango.roomkit.DeleteById

        @Entity(tableName = "journal_entries")
        data class Entry(
            @PrimaryKey @ColumnInfo(name = "entry_id") val id: Long,
        )

        @RoomKitDao
        interface EntryDao {
            $method
        }
    """.trimIndent()

    @Test
    fun deleteAllGeneratesQuery() {
        val support = CompilationTestSupport(temporaryFolder.newFolder())
        val result = support.compile(fixture("""
            @DeleteAll(entity = Entry::class)
            suspend fun clear(): Int
        """.trimIndent()))
        assertEquals(TaskOutcome.SUCCESS, result.task(":compileKotlin")?.outcome)
        val generated = support.generatedDao("EntryDao")
        assertTrue(generated, generated.contains("@androidx.room3.Query(\"DELETE FROM `journal_entries`\")"))
        assertTrue(generated, generated.contains("override suspend fun clear(): kotlin.Int"))
    }

    @Test
    fun deleteByIdUsesMappedColumn() {
        val support = CompilationTestSupport(temporaryFolder.newFolder())
        val result = support.compile(fixture("""
            @DeleteById(entity = Entry::class)
            suspend fun remove(entryId: Long): Int
        """.trimIndent()))
        assertEquals(TaskOutcome.SUCCESS, result.task(":compileKotlin")?.outcome)
        val generated = support.generatedDao("EntryDao")
        assertTrue(generated, generated.contains("DELETE FROM `journal_entries` WHERE `entry_id` = :entryId"))
        assertTrue(generated, generated.contains("override suspend fun remove(entryId: kotlin.Long): kotlin.Int"))
    }

    @Test
    fun deleteAllRejectsParameters() {
        val support = CompilationTestSupport(temporaryFolder.newFolder())
        val result = support.compile(fixture("""
            @DeleteAll(entity = Entry::class)
            suspend fun clear(id: Long): Int
        """.trimIndent()), expectFailure = true)
        assertEquals(TaskOutcome.FAILED, result.task(":kspKotlin")?.outcome)
        assertTrue(result.output, result.output.contains("[RoomKit RK1001] @DeleteAll requires a parameterless suspend method."))
    }
}
