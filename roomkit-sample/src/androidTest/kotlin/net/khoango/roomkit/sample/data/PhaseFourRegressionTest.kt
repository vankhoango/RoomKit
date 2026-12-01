package net.khoango.roomkit.sample.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collect
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PhaseFourRegressionTest {
    private lateinit var database: SampleDatabase
    @Before fun open() {
        database = buildInMemoryAppDatabase(SampleDatabase::class, ApplicationProvider.getApplicationContext<Context>())
    }
    @After fun close() { if (::database.isInitialized) database.close() }

    @Test fun continuousCompositeFlow() = runBlocking { withTimeout(10_000L) {
        val dao = database.membershipDao()
        val events = Channel<MembershipEntity?>(Channel.UNLIMITED)
        val job = launch { dao.observe(1L, "A").collect { events.send(it) } }
        try {
            assertNull(events.receive())
            dao.insert(MembershipEntity(1L, "A", "owner"))
            assertEquals("owner", events.receive()?.role)
            assertEquals(1, dao.remove(1L, "A"))
            assertNull(events.receive())
        } finally { job.cancelAndJoin(); events.cancel() }
    } }

    @Test fun continuousPageFlow() = runBlocking { withTimeout(10_000L) {
        val dao = database.journalEntryDao()
        dao.insert(JournalEntryEntity(id = 2L, caption = "B"))
        dao.insert(JournalEntryEntity(id = 3L, caption = "C"))
        val events = Channel<List<Long>>(Channel.UNLIMITED)
        val job = launch { dao.observePage(1, 1).collect { rows -> events.send(rows.map { it.id }) } }
        try {
            assertEquals(listOf(3L), events.receive())
            dao.insert(JournalEntryEntity(id = 1L, caption = "A"))
            assertEquals(listOf(2L), events.receive())
            assertEquals(1, dao.deleteByIds(listOf(1L)))
            assertEquals(listOf(3L), events.receive())
        } finally { job.cancelAndJoin(); events.cancel() }
    } }

    @Test fun combinedPageAndDeletion() = runBlocking { withTimeout(10_000L) {
        val dao = database.journalEntryDao()
        for (id in 1L..6L) dao.insert(JournalEntryEntity(id = id, caption = if (id % 2L == 0L) "Even" else "Odd", note = if (id == 2L) "keep" else null))
        assertEquals(listOf(4L, 5L), dao.regressionPage(listOf("Even"), 4L, 2, 1).map { it.id })
        assertEquals(0, dao.deleteByIds(emptyList()))
        assertEquals(5, dao.deleteAlternatives("Missing", 100L))
        assertEquals(listOf(2L), dao.findByIds(listOf(1L, 2L, 3L, 4L, 5L, 6L)).map { it.id })
    } }
}
