package net.khoango.roomkit.processor.testing

import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CompilationPhaseFourRegressionTest {
    @get:Rule val temporaryFolder = TemporaryFolder()

    @Test fun combinedQuery() {
        val support = CompilationTestSupport(temporaryFolder.newFolder())
        val result = support.compile("""
            package fixture
            import androidx.room3.*
            import net.khoango.roomkit.*
            @Entity(tableName = "entries")
            data class Entry(@PrimaryKey @ColumnInfo(name = "entry_id") val id: Long, val caption: String, val note: String?)
            @RoomKitDao interface EntryDao {
                @SelectWhere("caption", operator = WhereOperator.IN,
                    and = [WhereCondition("note", WhereOperator.IS_NULL)],
                    or = [WhereCondition("id", WhereOperator.GREATER_THAN)],
                    sort = [SortCondition("caption"), SortCondition("id", true)], paginated = true)
                suspend fun page(captions: List<String>, min: Long, size: Int, skip: Int): List<Entry>
            }
        """)
        assertEquals(TaskOutcome.SUCCESS, result.task(":compileKotlin")?.outcome)
        val generated = support.generatedDao("EntryDao")
        assertTrue(generated, generated.contains("SELECT * FROM `entries` WHERE ((`caption` IN (:captions) AND `note` IS NULL) OR `entry_id` > :min) ORDER BY `caption` ASC, `entry_id` DESC LIMIT :size OFFSET :skip"))
    }

    @Test fun compositeKeyOrderChange() {
        val support = CompilationTestSupport(temporaryFolder.newFolder())
        val dao = """
            package fixture
            import net.khoango.roomkit.*
            @RoomKitDao interface EntryDao {
                @SelectById suspend fun find(a: Long, b: Long): Entry?
                @DeleteById(entity = Entry::class) suspend fun remove(a: Long, b: Long): Int
            }
        """
        fun entity(keys: String) = """
            package fixture
            import androidx.room3.*
            @Entity(primaryKeys = [$keys])
            data class Entry(val first: Long, val second: Long)
        """
        fun build(keys: String) = support.compileFiles(mapOf("Dao.kt" to dao, "Entry.kt" to entity(keys)))
        assertEquals(TaskOutcome.SUCCESS, build("\"first\", \"second\"").task(":compileKotlin")?.outcome)
        val original = support.generatedDao("EntryDao")
        assertTrue(original, original.contains("WHERE `first` = :a AND `second` = :b"))
        assertEquals(TaskOutcome.SUCCESS, build("\"second\", \"first\"").task(":kspKotlin")?.outcome)
        val updated = support.generatedDao("EntryDao")
        assertTrue(updated, updated.contains("DELETE FROM `Entry` WHERE `second` = :a AND `first` = :b"))
        assertTrue(updated, updated.contains("SELECT * FROM `Entry` WHERE `second` = :a AND `first` = :b"))
        assertFalse(updated, updated.contains("WHERE `first` = :a AND `second` = :b"))
    }
}
