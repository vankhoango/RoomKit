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
class SelectByIdTest {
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

    @Test
    fun findsMatchingEntry() = runBlocking {
        withTimeout(10_000L) {
            dao.insert(JournalEntryEntity(id = 1L, caption = "First"))
            dao.insert(JournalEntryEntity(id = 2L, caption = "Second"))
            assertEquals("Second", dao.findById(2L)?.caption)
        }
    }

    @Test
    fun missingEntryReturnsNull() = runBlocking {
        withTimeout(10_000L) { assertNull(dao.findById(99L)) }
    }

    @Test
    fun customParameterNameWorks() = runBlocking {
        withTimeout(10_000L) {
            dao.insert(JournalEntryEntity(id = 7L, caption = "Seven"))
            assertEquals(7L, dao.findEntry(7L)?.id)
        }
    }

    @Test
    fun flowReturnsMatchingEntry() = runBlocking {
        withTimeout(10_000L) {
            dao.insert(JournalEntryEntity(id = 3L, caption = "Three"))
            assertEquals(3L, dao.observeById(3L).first()?.id)
        }
    }

    @Test
    fun missingFlowReturnsNull() = runBlocking {
        withTimeout(10_000L) { assertNull(dao.observeById(99L).first()) }
    }

    @Test
    fun flowObservesReplacement() = runBlocking {
        withTimeout(10_000L) {
            dao.insert(JournalEntryEntity(id = 4L, caption = "Before"))
            val initial = CompletableDeferred<Unit>()
            val values = mutableListOf<String>()
            val job = launch {
                dao.observeById(4L).filterNotNull().take(2).collect {
                    values.add(it.caption)
                    initial.complete(Unit)
                }
            }
            initial.await()
            dao.insert(JournalEntryEntity(id = 4L, caption = "After"))
            job.join()
            assertEquals(listOf("Before", "After"), values)
        }
    }
}
