package net.khoango.roomkit.processor.testing

import org.gradle.testkit.runner.TaskOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CompilationEntityEdgeCoverageTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun fixture(entity: String, method: String) = """
        package fixture
        import androidx.room3.*
        import kotlinx.coroutines.flow.Flow
        import net.khoango.roomkit.*
        $entity
        @RoomKitDao interface EntryDao { $method }
    """.trimIndent()

    private fun rejects(entity: String, method: String, code: String) {
        val support = CompilationTestSupport(temporaryFolder.newFolder())
        val result = support.compile(fixture(entity, method), expectFailure = true)
        assertEquals(TaskOutcome.FAILED, result.task(":kspKotlin")?.outcome)
        assertTrue(result.output, result.output.contains("[RoomKit $code]"))
    }

    private fun rejectsKey(entity: String) = rejects(entity,
        "@SelectById suspend fun find(id: Long): Entry?", "RK1206")

    private fun rejectsColumn(entity: String) = rejects(entity,
        "@SelectWhere(\"hidden\") suspend fun find(value: String): List<Entry>", "RK1406")

    @Test
    fun duplicateDeclaredKeys() = rejectsKey("""
        @Entity(primaryKeys = ["id", "id"]) data class Entry(val id: Long)
    """.trimIndent())

    @Test
    fun unknownDeclaredKey() = rejectsKey("""
        @Entity(primaryKeys = ["missing"]) data class Entry(val id: Long)
    """.trimIndent())

    @Test
    fun multipleAnnotatedKeys() = rejectsKey("""
        @Entity data class Entry(@PrimaryKey val id: Long, @PrimaryKey val other: Long)
    """.trimIndent())

    @Test
    fun ignoredAnnotatedKey() = rejectsKey("""
        @Entity(ignoredColumns = ["id"]) data class Entry(@PrimaryKey val id: Long)
    """.trimIndent())

    @Test
    fun ignoredMappedKey() = rejectsKey("""
        @Entity(primaryKeys = ["entry_id"], ignoredColumns = ["entry_id"]) data class Entry(@ColumnInfo(name = "entry_id") val id: Long)
    """.trimIndent())

    @Test
    fun ignoredMappedColumn() = rejectsColumn("""
        @Entity(ignoredColumns = ["hidden_sql"]) data class Entry(@PrimaryKey val id: Long, @ColumnInfo(name = "hidden_sql") val hidden: String)
    """.trimIndent())

    @Test
    fun embeddedColumn() = rejectsColumn("""
        data class Detail(val value: String)
        @Entity data class Entry(@PrimaryKey val id: Long, @Embedded val hidden: Detail)
    """.trimIndent())

    @Test
    fun relationColumn() = rejectsColumn("""
        @Entity data class Related(@PrimaryKey val id: Long)
        @Entity data class Entry(@PrimaryKey val id: Long) { @Relation(parentColumn = "id", entityColumn = "id") var hidden: List<Related> = emptyList() }
    """.trimIndent())

    @Test
    fun computedColumn() = rejectsColumn("""
        @Entity data class Entry(@PrimaryKey val id: Long) { val hidden: String get() = "computed" }
    """.trimIndent())

    @Test
    fun defaultColumnAndTableNames() {
        val support = CompilationTestSupport(temporaryFolder.newFolder())
        val result = support.compile(fixture(
            """@Entity data class Entry(@PrimaryKey val id: Long, @ColumnInfo val caption: String)""",
            """@SelectAll(orderBy = "caption") fun observe(): Flow<MutableList<Entry>>""",
        ))
        assertEquals(TaskOutcome.SUCCESS, result.task(":compileKotlin")?.outcome)
        val generated = support.generatedDao("EntryDao")
        assertTrue(generated, generated.contains("SELECT * FROM `Entry` ORDER BY `caption` ASC"))
    }
}
