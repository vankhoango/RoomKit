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
class SelectByIdsTest {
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
    fun matching() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(setOf(2L, 5L), dao.findByIds(listOf(5L, 2L, 99L)).map { it.id }.toSet())
    } }
    @Test
    fun empty() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(emptyList<JournalEntryEntity>(), dao.findByIds(emptyList()))
    } }
    @Test
    fun duplicates() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(listOf(2L), dao.findByIds(listOf(2L, 2L)).map { it.id })
    } }
    @Test
    fun reactive() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(setOf(2L, 3L), dao.observeByIds(setOf(2L, 3L)).first().map { it.id }.toSet())
        dao.deleteById(2L)
        assertEquals(listOf(3L), dao.observeByIds(setOf(2L, 3L)).first().map { it.id })
    } }
    @Test
    fun collection() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(listOf(4L), dao.findByCollection(listOf(4L)).map { it.id })
    } }
}
