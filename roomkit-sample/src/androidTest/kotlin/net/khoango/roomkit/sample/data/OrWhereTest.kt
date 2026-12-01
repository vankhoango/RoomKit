package net.khoango.roomkit.sample.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OrWhereTest {
    private lateinit var database: SampleDatabase
    private lateinit var dao: JournalEntryDao

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = buildInMemoryAppDatabase(SampleDatabase::class, context)
        dao = database.journalEntryDao()
    }

    @After
    fun closeDatabase() {
        if (::database.isInitialized) database.close()
    }

    private suspend fun seed() {
        for (id in 1L..8L) dao.insert(JournalEntryEntity(id = id, caption = if (id <= 4L) "A" else "B", note = if (id % 2L == 0L) "Note" else null))
    }

    @Test fun simple() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(setOf(1L, 2L, 3L, 4L, 5L, 7L), dao.findCaptionOrNoNote("A").map { it.id }.toSet())
    } }
    @Test fun mixed() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(setOf(1L, 3L, 4L, 5L, 7L, 8L), dao.observeAlternatives("A", 2L, listOf(8L)).first().map { it.id }.toSet())
        assertEquals(setOf(1L, 3L, 4L, 5L, 7L), dao.observeAlternatives("A", 2L, emptyList()).first().map { it.id }.toSet())
    } }
    @Test fun single() = runBlocking { withTimeout(10_000L) {
        assertEquals(null, dao.latestAlternative("A"))
        seed()
        assertEquals(7L, dao.latestAlternative("A")?.id)
    } }
    @Test fun aggregates() = runBlocking { withTimeout(10_000L) {
        assertEquals(false, dao.hasAlternative("A"))
        seed()
        assertEquals(6L, dao.countAlternatives("A"))
        assertEquals(true, dao.hasAlternative("missing"))
    } }
    @Test fun deletion() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(5, dao.deleteAlternatives("A", 2L))
        assertEquals(setOf(2L, 6L, 8L), dao.observeAll().first().map { it.id }.toSet())
        assertEquals(0, dao.deleteAlternatives("A", 2L))
    } }
}
