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
class DeleteByIdsTest {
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

    private suspend fun remaining() = dao.observeAll().first().map { it.id }.toSet()

    @Test
    fun matching() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(2, dao.deleteByIds(listOf(2L, 5L, 99L)))
        assertEquals(setOf(1L, 3L, 4L, 6L, 7L, 8L), remaining())
    } }

    @Test
    fun empty() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(0, dao.deleteByIds(emptyList()))
        assertEquals((1L..8L).toSet(), remaining())
    } }

    @Test
    fun duplicates() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(1, dao.deleteByIds(listOf(2L, 2L)))
        assertEquals((1L..8L).toSet() - 2L, remaining())
    } }

    @Test
    fun unitAndSet() = runBlocking { withTimeout(10_000L) {
        seed()
        dao.removeEntries(setOf(1L, 8L))
        assertEquals((2L..7L).toSet(), remaining())
    } }

    @Test
    fun collection() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(2, dao.deleteByCollection(listOf(3L, 4L)))
        assertEquals((1L..8L).toSet() - setOf(3L, 4L), remaining())
    } }

    @Test
    fun noMatches() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(0, dao.deleteByIds(listOf(99L)))
        assertEquals((1L..8L).toSet(), remaining())
    } }
}
