package net.khoango.roomkit.processor.testing

import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CompilationRoom3GenerationTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun generatesRoom3DaoWithMappedKeyAndReactiveQuery() {
        val support = CompilationTestSupport(temporaryFolder.newFolder())
        val result = support.compile("""
            package fixture

            import androidx.room3.*
            import kotlinx.coroutines.flow.Flow
            import net.khoango.roomkit.*

            @Entity(tableName = "entries")
            data class Entry(@PrimaryKey @ColumnInfo(name = "entry_id") val id: Long)

            @RoomKitDao
            interface EntryDao {
                @SelectAll
                fun observeAll(): Flow<List<Entry>>

                @SelectById
                suspend fun find(id: Long): Entry?
            }
        """.trimIndent())
        assertEquals(TaskOutcome.SUCCESS, result.task(":compileKotlin")?.outcome)
        val generated = support.generatedDao("EntryDao")
        assertTrue(generated, generated.contains("@androidx.room3.Dao"))
        assertTrue(generated, generated.contains("@androidx.room3.Query(\"SELECT * FROM `entries`\")"))
        assertTrue(generated, generated.contains("@androidx.room3.Query(\"SELECT * FROM `entries` WHERE `entry_id` = :id\")"))
        assertTrue(generated, generated.contains("override suspend fun find(id: kotlin.Long): fixture.Entry?"))
        assertTrue(generated, generated.contains("override fun observeAll():"))
        assertFalse(generated, Regex("androidx\\.room[.:]").containsMatchIn(generated))
    }
}
