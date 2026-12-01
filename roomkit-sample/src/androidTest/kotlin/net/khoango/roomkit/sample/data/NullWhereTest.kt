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
class NullWhereTest {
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
        for (id in 1L..8L) dao.insert(JournalEntryEntity(id = id, caption = "Entry", note = if (id % 2L == 0L) "Note" else null))
    }

    @Test
    fun selectNull() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(setOf(1L, 3L, 5L, 7L), dao.findWithoutNote().map { it.id }.toSet())
    } }

    @Test
    fun selectNotNull() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(setOf(2L, 4L, 6L, 8L), dao.observeWithNote().first().map { it.id }.toSet())
    } }

    @Test
    fun mixed() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(setOf(5L, 7L), dao.findWithoutNoteAfter(3L, listOf("Entry")).map { it.id }.toSet())
        assertEquals(emptyList<JournalEntryEntity>(), dao.findWithoutNoteAfter(3L, emptyList()))
    } }

    @Test
    fun selectOne() = runBlocking { withTimeout(10_000L) {
        assertEquals(null, dao.latestWithNote())
        seed()
        assertEquals(8L, dao.latestWithNote()?.id)
    } }

    @Test
    fun countAndExists() = runBlocking { withTimeout(10_000L) {
        assertEquals(false, dao.hasNotes())
        seed()
        assertEquals(4L, dao.countWithoutNote())
        assertEquals(true, dao.hasNotes())
    } }

    @Test
    fun deleteNotNull() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(4, dao.deleteWithNote())
        assertEquals(setOf(1L, 3L, 5L, 7L), dao.observeAll().first().map { it.id }.toSet())
        assertEquals(0, dao.deleteWithNote())
    } }
}
