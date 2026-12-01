package net.khoango.roomkit.processor.testing

import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CompilationIncrementalTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val dao = """
        package fixture
        import net.khoango.roomkit.*
        @RoomKitDao
        interface EntryDao {
            @SelectAll(orderBy = "id")
            suspend fun all(): List<Entry>
            @DeleteById(entity = Entry::class)
            suspend fun remove(id: Long): Int
            @Count(entity = Entry::class)
            suspend fun count(): Long
        }
    """.trimIndent()

    private fun entity(table: String, column: String, type: String = "Long") = """
        package fixture
        import androidx.room3.*
        @Entity(tableName = "$table")
        data class Entry(@PrimaryKey @ColumnInfo(name = "$column") val id: $type)
    """.trimIndent()

    @Test
    fun entityOnlyChangesRegenerateSql() {
        val support = CompilationTestSupport(temporaryFolder.newFolder())
        fun build(table: String, column: String) = support.compileFiles(
            mapOf("Dao.kt" to dao, "Entry.kt" to entity(table, column))
        )
        assertEquals(TaskOutcome.SUCCESS, build("entries", "entry_id").task(":compileKotlin")?.outcome)
        val original = support.generatedDao("EntryDao")
        assertTrue(original, original.contains("DELETE FROM `entries` WHERE `entry_id` = :id"))
        assertEquals(TaskOutcome.UP_TO_DATE, build("entries", "entry_id").task(":kspKotlin")?.outcome)
        assertEquals(TaskOutcome.SUCCESS, build("records", "record_id").task(":kspKotlin")?.outcome)
        val updated = support.generatedDao("EntryDao")
        listOf(
            "SELECT * FROM `records` ORDER BY `record_id` ASC",
            "DELETE FROM `records` WHERE `record_id` = :id",
            "SELECT COUNT(*) FROM `records`",
        ).forEach { assertTrue(updated, updated.contains(it)) }
        assertFalse(updated, updated.contains("`entries`"))
        assertFalse(updated, updated.contains("`entry_id`"))
    }

    @Test
    fun entityKeyTypeChangeTriggersValidation() {
        val support = CompilationTestSupport(temporaryFolder.newFolder())
        support.compileFiles(mapOf("Dao.kt" to dao, "Entry.kt" to entity("entries", "entry_id")))
        val result = support.compileFiles(
            mapOf("Dao.kt" to dao, "Entry.kt" to entity("entries", "entry_id", "String")),
            expectFailure = true,
        )
        assertEquals(TaskOutcome.FAILED, result.task(":kspKotlin")?.outcome)
        assertTrue(result.output, result.output.contains("[RoomKit RK1813]"))
    }
}
