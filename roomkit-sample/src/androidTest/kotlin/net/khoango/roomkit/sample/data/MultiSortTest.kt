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
class MultiSortTest {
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

    @Test fun all() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(listOf(4L, 3L, 2L, 1L, 8L, 7L, 6L, 5L), dao.observeMultiSorted().first().map { it.id })
    } }
    @Test fun filtered() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(listOf(4L, 2L, 8L, 6L), dao.findMultiSorted().map { it.id })
    } }
    @Test fun single() = runBlocking { withTimeout(10_000L) {
        assertEquals(null, dao.firstMultiSorted())
        seed()
        assertEquals(4L, dao.firstMultiSorted()?.id)
    } }
}
