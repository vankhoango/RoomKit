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
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeleteByIdTest {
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
        assertEquals(0, dao.deleteById(1L))
    } }

    @Test
    fun deletesOnlyMatchingRow() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(1, dao.deleteById(3L))
        assertNull(dao.findById(3L))
        assertNotNull(dao.findById(4L))
        assertEquals(7L, dao.countAll())
    } }

    @Test
    fun missingId() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(0, dao.deleteById(99L))
        assertEquals(8L, dao.countAll())
    } }

    @Test
    fun repeatedDeletion() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(1, dao.deleteById(1L))
        assertEquals(0, dao.deleteById(1L))
    } }

    @Test
    fun removesWithUnit() = runBlocking { withTimeout(10_000L) {
        seed()
        dao.removeEntry(2L)
        assertNull(dao.findById(2L))
        assertEquals(7L, dao.countAll())
    } }

    @Test
    fun observesDeletion() = runBlocking { withTimeout(10_000L) {
        seed()
        val initial = CompletableDeferred<JournalEntryEntity?>()
        val deleted = CompletableDeferred<Unit>()
        val job = launch {
            dao.observeById(3L).collect { entry ->
                initial.complete(entry)
                if (entry == null) deleted.complete(Unit)
            }
        }
        try {
            assertEquals(3L, initial.await()?.id)
            assertEquals(1, dao.deleteById(3L))
            deleted.await()
        } finally {
            job.cancel()
        }
    } }
}
