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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExistsTest {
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
        assertFalse(dao.hasEntries())
    } }

    @Test
    fun populatedTable() = runBlocking { withTimeout(10_000L) {
        seed()
        assertTrue(dao.hasEntries())
    } }

    @Test
    fun checksId() = runBlocking { withTimeout(10_000L) {
        seed()
        assertTrue(dao.existsById(3L))
        assertFalse(dao.existsById(99L))
    } }

    @Test
    fun checksRange() = runBlocking { withTimeout(10_000L) {
        seed()
        assertTrue(dao.existsInRange(3L, 5L))
        assertFalse(dao.existsInRange(9L, 12L))
    } }

    @Test
    fun filteredFlow() = runBlocking { withTimeout(10_000L) {
        seed()
        assertTrue(dao.observeExistsByCaption("Even").first())
        assertFalse(dao.observeExistsByCaption("Missing").first())
    } }

    @Test
    fun observesChanges() = runBlocking { withTimeout(10_000L) {
        val initial = CompletableDeferred<Boolean>()
        val updated = CompletableDeferred<Boolean>()
        val job = launch {
            dao.observeExistsByCaption("Even").collect { exists ->
                initial.complete(exists)
                if (exists) updated.complete(exists)
            }
        }
        try {
            dao.insert(JournalEntryEntity(id = 1L, caption = "Odd"))
            assertEquals(false, initial.await())
            dao.insert(JournalEntryEntity(id = 2L, caption = "Even"))
            assertEquals(true, updated.await())
        } finally {
            job.cancel()
        }
    } }
}
