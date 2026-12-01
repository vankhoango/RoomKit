package net.khoango.roomkit.sample.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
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
class SelectOneTest {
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
        assertNull(dao.findLatest())
        assertNull(dao.observeLatestByCaption("Even").first())
    } }

    @Test
    fun latest() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(8L, dao.findLatest()?.id)
    } }

    @Test
    fun matching() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(2L, dao.findByCaption("Even")?.id)
        assertNull(dao.findByCaption("Missing"))
    } }

    @Test
    fun flowMatching() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(8L, dao.observeLatestByCaption("Even").first()?.id)
        dao.deleteById(8L)
        assertEquals(6L, dao.observeLatestByCaption("Even").first()?.id)
    } }
}
