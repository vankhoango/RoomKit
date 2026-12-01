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
class PaginationTest {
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

    @Test fun staticPage() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(listOf(3L, 4L), dao.staticPage().map { it.id })
    } }
    @Test fun dynamicPage() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(listOf(4L, 5L, 6L), dao.observePage(3, 3).first().map { it.id })
        assertEquals(emptyList<Long>(), dao.observePage(0, 0).first().map { it.id })
        assertEquals(emptyList<Long>(), dao.observePage(2, 20).first().map { it.id })
    } }
    @Test fun filteredPage() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(listOf(6L, 7L), dao.captionPage("B", 2, 1).map { it.id })
    } }
}
