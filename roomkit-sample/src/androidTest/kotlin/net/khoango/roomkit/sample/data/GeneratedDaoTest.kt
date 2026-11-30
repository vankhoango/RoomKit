package net.khoango.roomkit.sample.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GeneratedDaoTest {
    private lateinit var database: SampleDatabase

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, SampleDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun roomInsertAndRoomKitSelectAllWorkOnTheSameDao() = runBlocking {
        database.journalEntries().insert(JournalEntryEntity(caption = "Phase 1"))

        val entries = database.journalEntries().observeAll().first()

        assertEquals(1, entries.size)
        assertEquals("Phase 1", entries.single().caption)
    }
}
