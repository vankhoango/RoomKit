package net.khoango.roomkit.sample.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CountTest {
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
        for (id in 1L..8L) dao.insert(JournalEntryEntity(id = id, caption = if (id % 2L == 0L) "Even" else "Odd"))
    }

    @Test
    fun emptyCount() = runBlocking { withTimeout(10_000L) {
        assertEquals(0L, dao.countAll())
    } }

    @Test
    fun countAll() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(8L, dao.countAll())
    } }

    @Test
    fun countFiltered() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(4L, dao.countByCaption("Even"))
        assertEquals(0L, dao.countByCaption("Missing"))
    } }

    @Test
    fun countRange() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(3L, dao.countRange(3L, 5L))
    } }

    @Test
    fun observesChanges() = runBlocking { withTimeout(10_000L) {
        val initial = CompletableDeferred<Long>()
        val updated = CompletableDeferred<Long>()
        val job = launch {
            dao.observeCount().collect { count ->
                initial.complete(count)
                if (count == 1L) updated.complete(count)
            }
        }
        try {
            assertEquals(0L, initial.await())
            dao.insert(JournalEntryEntity(id = 1L, caption = "Odd"))
            assertEquals(1L, updated.await())
        } finally {
            job.cancel()
        }
    } }
}
