package net.khoango.roomkit.sample.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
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
class DeleteWhereTest {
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
        assertEquals(0, dao.deleteByCaption("Even"))
    } }

    @Test
    fun deletesMatchingRows() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(4, dao.deleteByCaption("Even"))
        assertEquals(4L, dao.countAll())
        assertNull(dao.findById(2L))
        assertNotNull(dao.findById(1L))
    } }

    @Test
    fun comparison() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(3, dao.deleteBefore(4L))
        assertEquals(5L, dao.countAll())
        assertNotNull(dao.findById(4L))
    } }

    @Test
    fun range() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(3, dao.deleteRange(3L, 5L))
        assertNull(dao.findById(3L))
        assertNull(dao.findById(5L))
        assertNotNull(dao.findById(2L))
        assertNotNull(dao.findById(6L))
        assertEquals(5L, dao.countAll())
    } }

    @Test
    fun likeWithUnit() = runBlocking { withTimeout(10_000L) {
        seed()
        dao.deleteMatching("O%")
        assertEquals(4L, dao.countAll())
        assertEquals(0L, dao.countByCaption("Odd"))
    } }

    @Test
    fun noMatches() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(0, dao.deleteByCaption("Missing"))
        assertEquals(8L, dao.countAll())
    } }

}
