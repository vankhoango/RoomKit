package net.khoango.roomkit.sample.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.sqlite.driver.AndroidSQLiteDriver
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collect
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class Room3RuntimeRegressionTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()

    @Test fun concurrentWritesAndReads() = runBlocking {
        val db = buildInMemoryAppDatabase(SampleDatabase::class, context)
        try {
            withTimeout(30_000L) {
                val dao = db.journalEntryDao()
                val ids = coroutineScope {
                    (1..32).map { n -> async(Dispatchers.Default) {
                        val id = dao.insert(JournalEntryEntity(caption = "entry-$n"))
                        assertEquals("entry-$n", dao.findById(id)?.caption)
                        id
                    } }.awaitAll()
                }
                assertEquals(32, ids.toSet().size)
                assertEquals(32L, dao.countAll())
                assertEquals(ids.toSet(), dao.findByIds(ids).map { it.id }.toSet())
                assertEquals(32, dao.deleteByIds(ids))
                assertEquals(0L, dao.countAll())
            }
        } finally { db.close() }
    }

    @Test fun reactiveReplacementAndDeletion() = runBlocking {
        val db = buildInMemoryAppDatabase(SampleDatabase::class, context)
        try {
            withTimeout(15_000L) {
                val dao = db.journalEntryDao()
                val events = Channel<JournalEntryEntity?>(Channel.CONFLATED)
                val job = launch { dao.observeById(7L).collect { events.send(it) } }
                suspend fun awaitCaption(expected: String?) {
                    while (true) {
                        if (events.receive()?.caption == expected) return
                    }
                }
                try {
                    awaitCaption(null)
                    dao.insert(JournalEntryEntity(id = 7L, caption = "first"))
                    awaitCaption("first")
                    dao.insert(JournalEntryEntity(id = 7L, caption = "replacement"))
                    awaitCaption("replacement")
                    assertEquals(1L, dao.countAll())
                    assertEquals(1, dao.deleteById(7L))
                    awaitCaption(null)
                } finally { job.cancelAndJoin(); events.cancel() }
            }
        } finally { db.close() }
    }

    @Test fun defaultDriverCombinedQueries() = runBlocking {
        verifyCombinedQueries(false)
    }

    @Test fun androidDriverCombinedQueries() = runBlocking {
        verifyCombinedQueries(true)
    }

    private suspend fun verifyCombinedQueries(androidDriver: Boolean) {
        val db = buildInMemoryAppDatabase(SampleDatabase::class, context) {
            if (androidDriver) setDriver(AndroidSQLiteDriver())
        }
        try {
            withTimeout(15_000L) {
                val dao = db.journalEntryDao()
                dao.insert(JournalEntryEntity(1L, "A"))
                dao.insert(JournalEntryEntity(2L, "A", "keep"))
                dao.insert(JournalEntryEntity(3L, "B"))
                dao.insert(JournalEntryEntity(4L, "B", "keep"))
                assertEquals(listOf(1L, 4L), dao.regressionPage(listOf("A"), 3L, 10, 0).map { it.id })
                assertEquals(listOf(4L), dao.regressionPage(listOf("A"), 3L, 1, 1).map { it.id })
                assertEquals(0, dao.deleteByIds(emptyList()))
                assertEquals(2, dao.deleteAlternatives("missing", 100L))
                assertEquals(setOf(2L, 4L), dao.findByIds(listOf(1L, 2L, 3L, 4L)).map { it.id }.toSet())
                assertEquals(2L, dao.countAll())
            }
        } finally { db.close() }
    }
}
