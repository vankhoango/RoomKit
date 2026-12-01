package net.khoango.roomkit.sample.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SelectAllTest {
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

    private suspend fun seedEntries() {
        for (id in listOf(5L, 2L, 8L, 1L, 7L, 3L, 6L, 4L)) {
            dao.insert(JournalEntryEntity(id = id, caption = "Entry $id"))
        }
    }

    @Test
    fun originalQueryReturnsAllEntries() = runBlocking {
        withTimeout(10_000L) {
            seedEntries()
            val entries = dao.observeAll().first()
            assertEquals(8, entries.size)
            assertEquals((1L..8L).toSet(), entries.map { it.id }.toSet())
        }
    }

    @Test
    fun ascendingQuerySortsById() = runBlocking {
        withTimeout(10_000L) {
            seedEntries()
            assertEquals((1L..8L).toList(), dao.observeAllAscending().first().map { it.id })
        }
    }

    @Test
    fun descendingQuerySortsById() = runBlocking {
        withTimeout(10_000L) {
            seedEntries()
            assertEquals((8L downTo 1L).toList(), dao.observeAllDescending().first().map { it.id })
        }
    }

    @Test
    fun sortedLimitReturnsHighestFiveIds() = runBlocking {
        withTimeout(10_000L) {
            seedEntries()
            assertEquals(listOf(8L, 7L, 6L, 5L, 4L), dao.observeLatestFive().first().map { it.id })
        }
    }

    @Test
    fun unorderedLimitReturnsThreeEntries() = runBlocking {
        withTimeout(10_000L) {
            seedEntries()
            val entries = dao.observeLimited().first()
            assertEquals(3, entries.size)
            assertEquals(3, entries.map { it.id }.toSet().size)
            assertTrue(entries.all { it.id in 1L..8L })
        }
    }

    @Test
    fun zeroLimitReturnsNoEntries() = runBlocking {
        withTimeout(10_000L) {
            seedEntries()
            assertTrue(dao.observeEmpty().first().isEmpty())
        }
    }

    @Test
    fun emptyDatabaseReturnsEmptyResults() = runBlocking {
        withTimeout(10_000L) {
            assertTrue(dao.observeAll().first().isEmpty())
            assertTrue(dao.observeAllAscending().first().isEmpty())
            assertTrue(dao.observeAllDescending().first().isEmpty())
            assertTrue(dao.observeLatestFive().first().isEmpty())
            assertTrue(dao.observeLimited().first().isEmpty())
            assertTrue(dao.observeEmpty().first().isEmpty())
        }
    }
}
