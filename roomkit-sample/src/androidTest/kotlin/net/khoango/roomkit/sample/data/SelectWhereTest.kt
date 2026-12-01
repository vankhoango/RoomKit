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
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.CompletableDeferred
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SelectWhereTest {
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
    fun equality() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(setOf(2L, 4L, 6L, 8L), dao.observeByCaption("Even").first().map { it.id }.toSet())
    } }

    @Test
    fun comparison() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(listOf(6L, 7L, 8L), dao.findAfter(5L).map { it.id })
    } }

    @Test
    fun likeSortingAndLimit() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(listOf(8L, 7L, 6L, 5L, 4L), dao.searchRecent("%").first().map { it.id })
        assertEquals(listOf(8L, 6L, 4L, 2L), dao.searchRecent("Ev%").first().map { it.id })
    } }

    @Test
    fun multipleConditions() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(listOf(3L, 4L, 5L), dao.findRange(3L, 5L).map { it.id })
    } }

    @Test
    fun noMatches() = runBlocking { withTimeout(10_000L) {
        seed()
        assertEquals(emptyList<JournalEntryEntity>(), dao.observeByCaption("Missing").first())
    } }
}
