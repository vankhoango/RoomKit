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
class CollectionWhereTest {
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
    fun selectIn() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(setOf(2L, 4L, 6L, 8L), dao.findByCaptions(listOf("Even", "Even", "Missing")).map { it.id }.toSet())
        assertEquals(emptyList<JournalEntryEntity>(), dao.findByCaptions(emptyList()))
    } }

    @Test
    fun selectNotIn() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals((1L..8L).toSet() - 2L, dao.observeExcept(setOf(2L, 99L)).first().map { it.id }.toSet())
        assertEquals((1L..8L).toSet(), dao.observeExcept(emptySet()).first().map { it.id }.toSet())
    } }

    @Test
    fun mixed() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(setOf(6L, 8L), dao.findMatching(listOf("Even"), 4L).map { it.id }.toSet())
    } }

    @Test
    fun selectOne() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(5L, dao.latestAmong(listOf(2L, 5L, 99L))?.id)
        assertEquals(null, dao.latestAmong(emptyList()))
    } }

    @Test
    fun countAndExists() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(7L, dao.countExcept(listOf(2L)))
        assertEquals(8L, dao.countExcept(emptyList()))
        assertEquals(true, dao.existsAmong(listOf(2L)))
        assertEquals(false, dao.existsAmong(emptyList()))
    } }

    @Test
    fun deleteIn() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(0, dao.deleteByCaptions(emptyList()))
        assertEquals((1L..8L).toSet(), remaining())
        assertEquals(4, dao.deleteByCaptions(listOf("Even")))
        assertEquals(setOf(1L, 3L, 5L, 7L), remaining())
    } }

    @Test
    fun deleteNotIn() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(6, dao.deleteExcept(listOf(2L, 5L)))
        assertEquals(setOf(2L, 5L), remaining())
    } }

    @Test
    fun deleteNotInEmpty() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(8, dao.deleteExcept(emptyList()))
        assertEquals(emptySet<Long>(), remaining())
    } }

}
