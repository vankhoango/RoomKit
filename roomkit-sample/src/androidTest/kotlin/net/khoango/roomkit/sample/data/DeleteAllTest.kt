package net.khoango.roomkit.sample.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.launch
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeleteAllTest {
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
    fun emptyTable() = runBlocking { withTimeout(10_000L) {
        assertEquals(0, dao.deleteAll())
    } }

    @Test
    fun deletesAllRows() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(8, dao.deleteAll())
        assertEquals(0L, dao.countAll())
        assertFalse(dao.hasEntries())
    } }

    @Test
    fun clearsWithUnit() = runBlocking { withTimeout(10_000L) {
        seed()
        dao.clear()
        assertEquals(0L, dao.countAll())
    } }

    @Test
    fun canInsertAfterDeletion() = runBlocking { withTimeout(10_000L) {
        seed()
        dao.deleteAll()
        dao.insert(JournalEntryEntity(id = 1L, caption = "New"))
        assertEquals(1L, dao.countAll())
    } }

    @Test
    fun observesDeletion() = runBlocking { withTimeout(10_000L) {
        seed()
        val initial = CompletableDeferred<Long>()
        val updated = CompletableDeferred<Long>()
        val job = launch {
            dao.observeCount().collect { count ->
                initial.complete(count)
                if (count == 0L) updated.complete(count)
            }
        }
        try {
            assertEquals(8L, initial.await())
            assertEquals(8, dao.deleteAll())
            assertEquals(0L, updated.await())
        } finally {
            job.cancel()
        }
    } }
}
