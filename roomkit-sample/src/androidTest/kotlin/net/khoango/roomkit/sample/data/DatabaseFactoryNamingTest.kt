package net.khoango.roomkit.sample.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.AndroidSQLiteDriver
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseFactoryNamingTest {
    @Test fun typedFactoryAndAccessors() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var configured = false
        val configure: RoomDatabase.Builder<SampleDatabase>.() -> Unit = { configured = true }
        val database: SampleDatabase = buildInMemoryAppDatabase(SampleDatabase::class, context, configure)
        try {
            assertTrue(configured)
            assertNotNull(database.journalEntryDao())
            assertNotNull(database.membershipDao())
        } finally {
            database.close()
        }
    }
    @Test fun bundledDriverExecutesQueries() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = buildInMemoryAppDatabase(SampleDatabase::class, context)
        try {
            val dao = database.membershipDao()
            val entry = MembershipEntity(1L, "A", "owner")
            dao.insert(entry)
            assertEquals(entry, dao.find(1L, "A"))
        } finally {
            database.close()
        }
    }

    @Test fun customDriverOverridesDefault() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = buildInMemoryAppDatabase(SampleDatabase::class, context) {
            setDriver(AndroidSQLiteDriver())
        }
        try {
            val dao = database.membershipDao()
            val entry = MembershipEntity(2L, "B", "member")
            dao.insert(entry)
            assertEquals(entry, dao.find(2L, "B"))
        } finally {
            database.close()
        }
    }
}
